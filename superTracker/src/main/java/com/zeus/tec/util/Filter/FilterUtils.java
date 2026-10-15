package com.zeus.tec.util.Filter;

public class FilterUtils {

    /**
     * 对时域信号进行频域滤波
     */
    public static float[] applyFilter(float[] signal, FilterConfig config) {

        if (signal == null || signal.length == 0) {
            return new float[0];
        }

        int originalLength = signal.length;
        int n = FFTUtils.nextPowerOfTwo(originalLength);

        Complex[] input = new Complex[n];

        for (int i = 0; i < n; i++) {
            if (i < originalLength) {
                input[i] = new Complex(signal[i], 0);
            } else {
                input[i] = new Complex(0, 0);
            }
        }

        Complex[] spectrum = FFTUtils.fft(input);

        double df = config.sampleRate / n;

        for (int i = 0; i < n; i++) {

            double freq = i * df;

            boolean keep = shouldKeep(freq, config);

            if (!keep) {
                spectrum[i].re = 0;
                spectrum[i].im = 0;
            }
        }

        Complex[] filtered = FFTUtils.ifft(spectrum);

        float[] result = new float[originalLength];
        for (int i = 0; i < originalLength; i++) {
            result[i] = (float) filtered[i].re;
        }

        return result;
    }

    private static boolean shouldKeep(double freq, FilterConfig config) {

        switch (config.filterType) {

            case FilterConfig.TYPE_LOW_PASS:
                return freq <= config.highCutFreq;

            case FilterConfig.TYPE_HIGH_PASS:
                return freq >= config.lowCutFreq;

            case FilterConfig.TYPE_BAND_PASS:
                return freq >= config.lowCutFreq && freq <= config.highCutFreq;

            case FilterConfig.TYPE_BAND_STOP:
                return !(freq >= config.lowCutFreq && freq <= config.highCutFreq);

            default:
                return true;
        }
    }

    /**
     * 计算频谱幅值
     */
//    public static double[] calcSpectrum(float[] signal, double sampleRate) {
//
//        int n = FFTUtils.nextPowerOfTwo(signal.length);
//
//        Complex[] input = new Complex[n];
//
//        for (int i = 0; i < n; i++) {
//            input[i] = i < signal.length
//                    ? new Complex(signal[i], 0)
//                    : new Complex(0, 0);
//        }
//
//        Complex[] spectrum = FFTUtils.fft(input);
//
//        int half = n / 2;
//        double[] amp = new double[half];
//
//        for (int i = 0; i < half; i++) {
//            amp[i] = spectrum[i].abs();
//        }
//
//        return amp;
//    }


    public static SpectrumResult calcSpectrum(
            float[] signal,
            double sampleRate) {

        if (signal == null || signal.length == 0) {
            return null;
        }

        int signalLength = signal.length;

        // FFT长度，补零到2的幂
        int fftLength =
                FFTUtils.nextPowerOfTwo(signalLength);

        Complex[] input =
                new Complex[fftLength];

        /*
         * Hann窗总和
         *
         * 后面用于幅值归一化
         */
        double windowSum = 0.0;

        for (int i = 0; i < fftLength; i++) {

            if (i < signalLength) {

                double window;

                if (signalLength <= 1) {

                    window = 1.0;

                } else {
                    window =
                            0.5
                                    - 0.5
                                    * Math.cos(
                                    2.0
                                            * Math.PI
                                            * i
                                            / (signalLength - 1)
                            );
                }

                windowSum += window;

                input[i] =
                        new Complex(
                                signal[i] * window,
                                0
                        );
            } else {

                // 补零
                input[i] =
                        new Complex(0, 0);
            }
        }


        Complex[] spectrum =
                FFTUtils.fft(input);


        /*
         * 实信号只看正频率：
         *
         * 0 ~ Fs/2
         */
        int spectrumLength =
                fftLength / 2 + 1;


        SpectrumResult result =
                new SpectrumResult();

        result.frequency =
                new float[spectrumLength];

        result.amplitude =
                new float[spectrumLength];


        // 频率分辨率
        double df =
                sampleRate / fftLength;


        for (int i = 0;
             i < spectrumLength;
             i++) {

            double frequency =
                    i * df;


            double magnitude =
                    spectrum[i].abs();


            /*
             * Hann窗归一化
             *
             * 单边幅值谱：
             *
             * 2 * |FFT| / sum(window)
             */
            double amplitude =
                    magnitude
                            * 2.0
                            / windowSum;


            /*
             * DC分量不能乘2
             */
            if (i == 0) {
                amplitude =
                        magnitude / windowSum;
            }


            /*
             * Nyquist点不能乘2
             *
             * 仅偶数FFT长度存在
             */
            if (i == fftLength / 2) {
                amplitude =
                        magnitude / windowSum;
            }


            result.frequency[i] =
                    (float) frequency;

            result.amplitude[i] =
                    (float) amplitude;
        }


        return result;
    }
    public static class SpectrumResult {

        public float[] frequency;
        public float[] amplitude;

    }
}
