package com.zeus.tec.ui.dpld.utils;

import java.util.Arrays;

public class WaveJumpPicker {

    public static class PickResult {
        public int onsetIndex;      // 最终起跳点
        public int coarseIndex;     // STA/LTA粗定位点
        public double confidence;   // 简单置信度
        public double maxRatio;     // 最大STA/LTA比值

        @Override
        public String toString() {
            return "onsetIndex=" + onsetIndex +
                    ", coarseIndex=" + coarseIndex +
                    ", confidence=" + confidence +
                    ", maxRatio=" + maxRatio;
        }
    }

    /**
     * 提取指定范围内的波形起跳点
     *
     * @param channels 多道波形，channels[channelIndex][sampleIndex]
     * @param searchStart 搜索起点，例如 1800
     * @param searchEnd 搜索终点，例如 2450
     */
    public static PickResult pickJump(float[][] channels, int searchStart, int searchEnd) {
        if (channels == null || channels.length == 0) {
            throw new IllegalArgumentException("channels is empty");
        }

        int n = channels[0].length;
        searchStart = Math.max(10, searchStart);
        searchEnd = Math.min(n - 10, searchEnd);

        // 1. 构造多通道叠加能量包络
        double[] score = buildStackEnvelope(channels, searchStart, searchEnd);

        // 2. STA/LTA粗定位
        int staWin = 25;
        int ltaWin = 180;
        double threshold = 3.0;
        int minContinue = 10;

        StaLtaResult staLta = pickByStaLta(
                score,
                searchStart,
                searchEnd,
                staWin,
                ltaWin,
                threshold,
                minContinue
        );

        int coarse = staLta.index;

        // 如果STA/LTA没找到，退化为找局部最大能量前的起跳
        if (coarse < 0) {
            coarse = findMaxIndex(score, searchStart, searchEnd);
        }

        // 3. 在粗定位附近用AIC精修
        int aicStart = Math.max(searchStart, coarse - 80);
        int aicEnd = Math.min(searchEnd, coarse + 150);

        int aicIndex = pickByAic(score, aicStart, aicEnd);

        // 4. 再做一个阈值反推，防止AIC偏到波包内部
        int backtrackIndex = backtrackOnset(score, searchStart, coarse, 3.0);

        int finalIndex;

        // AIC结果如果离反推结果太远，优先用反推结果
        if (Math.abs(aicIndex - backtrackIndex) <= 60) {
            finalIndex = Math.min(aicIndex, backtrackIndex);
        } else {
            finalIndex = backtrackIndex;
        }

        PickResult result = new PickResult();
        result.onsetIndex = finalIndex;
        result.coarseIndex = coarse;
        result.maxRatio = staLta.maxRatio;
        result.confidence = Math.min(1.0, staLta.maxRatio / threshold / 2.0);

        return result;
    }

    /**
     * 多通道归一化能量叠加
     */
    private static double[] buildStackEnvelope(float[][] channels, int searchStart, int searchEnd) {
        int n = channels[0].length;
        double[] stack = new double[n];

        int noiseStart = Math.max(0, searchStart - 400);
        int noiseEnd = Math.max(noiseStart + 10, searchStart - 80);

        for (float[] ch : channels) {
            if (ch == null || ch.length != n) {
                continue;
            }

            double baseline = mean(ch, noiseStart, noiseEnd);
            double sigma = std(ch, noiseStart, noiseEnd, baseline);

            if (sigma < 1e-9) {
                sigma = 1.0;
            }

            double[] energy = new double[n];

            for (int i = 0; i < n; i++) {
                double v = (ch[i] - baseline) / sigma;
                energy[i] = v * v;
            }

            // 滑动RMS，得到平滑能量包络
            double[] rms = movingMean(energy, 9);

            for (int i = 0; i < n; i++) {
                stack[i] += Math.sqrt(rms[i]);
            }
        }

        for (int i = 0; i < n; i++) {
            stack[i] /= channels.length;
        }

        // 再轻微平滑一次
        return movingMean(stack, 7);
    }

    private static class StaLtaResult {
        int index = -1;
        double maxRatio = 0;
    }

    /**
     * STA/LTA粗定位
     */
    private static StaLtaResult pickByStaLta(
            double[] score,
            int searchStart,
            int searchEnd,
            int staWin,
            int ltaWin,
            double threshold,
            int minContinue
    ) {
        StaLtaResult result = new StaLtaResult();

        int start = Math.max(searchStart + ltaWin + staWin, searchStart);
        int count = 0;

        for (int i = start; i < searchEnd; i++) {
            double sta = mean(score, i - staWin + 1, i + 1);
            double lta = mean(score, i - ltaWin - staWin + 1, i - staWin + 1);

            double ratio = sta / (lta + 1e-9);

            if (ratio > result.maxRatio) {
                result.maxRatio = ratio;
            }

            if (ratio > threshold) {
                count++;

                if (count >= minContinue) {
                    // STA/LTA触发通常偏晚，往前回推半个STA窗口
                    result.index = Math.max(searchStart, i - minContinue - staWin / 2);
                    return result;
                }
            } else {
                count = 0;
            }
        }

        return result;
    }

    /**
     * AIC拾取，寻找噪声段和信号段的分界点
     */
    private static int pickByAic(double[] x, int start, int end) {
        start = Math.max(0, start);
        end = Math.min(x.length - 1, end);

        double bestAic = Double.POSITIVE_INFINITY;
        int bestIndex = start;

        for (int k = start + 5; k < end - 5; k++) {
            double var1 = variance(x, start, k);
            double var2 = variance(x, k, end);

            var1 = Math.max(var1, 1e-12);
            var2 = Math.max(var2, 1e-12);

            double aic = (k - start) * Math.log(var1)
                    + (end - k - 1) * Math.log(var2);

            if (aic < bestAic) {
                bestAic = aic;
                bestIndex = k;
            }
        }

        return bestIndex;
    }

    /**
     * 从粗定位位置往前反推真正起跳点
     */
    private static int backtrackOnset(
            double[] score,
            int searchStart,
            int coarseIndex,
            double sigmaFactor
    ) {
        int noiseStart = Math.max(0, searchStart - 400);
        int noiseEnd = Math.max(noiseStart + 10, searchStart - 80);

        double noiseMean = mean(score, noiseStart, noiseEnd);
        double noiseStd = std(score, noiseStart, noiseEnd, noiseMean);

        double threshold = noiseMean + sigmaFactor * noiseStd;

        int peak = findMaxIndex(
                score,
                coarseIndex,
                Math.min(score.length - 1, coarseIndex + 180)
        );

        for (int i = peak; i > searchStart + 5; i--) {
            boolean below = true;

            for (int j = i - 5; j <= i; j++) {
                if (score[j] > threshold) {
                    below = false;
                    break;
                }
            }

            if (below) {
                return i + 1;
            }
        }

        return coarseIndex;
    }

    private static int findMaxIndex(double[] x, int start, int end) {
        start = Math.max(0, start);
        end = Math.min(x.length, end);

        int index = start;
        double max = -Double.MAX_VALUE;

        for (int i = start; i < end; i++) {
            if (x[i] > max) {
                max = x[i];
                index = i;
            }
        }

        return index;
    }

    private static double mean(float[] x, int start, int end) {
        start = Math.max(0, start);
        end = Math.min(x.length, end);

        double sum = 0;
        int count = 0;

        for (int i = start; i < end; i++) {
            sum += x[i];
            count++;
        }

        return count == 0 ? 0 : sum / count;
    }

    private static double mean(double[] x, int start, int end) {
        start = Math.max(0, start);
        end = Math.min(x.length, end);

        double sum = 0;
        int count = 0;

        for (int i = start; i < end; i++) {
            sum += x[i];
            count++;
        }

        return count == 0 ? 0 : sum / count;
    }

    private static double std(float[] x, int start, int end, double mean) {
        start = Math.max(0, start);
        end = Math.min(x.length, end);

        double sum = 0;
        int count = 0;

        for (int i = start; i < end; i++) {
            double d = x[i] - mean;
            sum += d * d;
            count++;
        }

        return count <= 1 ? 0 : Math.sqrt(sum / (count - 1));
    }

    private static double std(double[] x, int start, int end, double mean) {
        start = Math.max(0, start);
        end = Math.min(x.length, end);

        double sum = 0;
        int count = 0;

        for (int i = start; i < end; i++) {
            double d = x[i] - mean;
            sum += d * d;
            count++;
        }

        return count <= 1 ? 0 : Math.sqrt(sum / (count - 1));
    }

    private static double variance(double[] x, int start, int end) {
        double m = mean(x, start, end);
        double sum = 0;
        int count = 0;

        for (int i = start; i < end; i++) {
            double d = x[i] - m;
            sum += d * d;
            count++;
        }

        return count <= 1 ? 0 : sum / (count - 1);
    }

    private static double[] movingMean(double[] x, int win) {
        int n = x.length;
        double[] y = new double[n];

        int half = win / 2;

        for (int i = 0; i < n; i++) {
            int s = Math.max(0, i - half);
            int e = Math.min(n - 1, i + half);

            double sum = 0;
            int count = 0;

            for (int j = s; j <= e; j++) {
                sum += x[j];
                count++;
            }

            y[i] = sum / count;
        }

        return y;
    }
}
