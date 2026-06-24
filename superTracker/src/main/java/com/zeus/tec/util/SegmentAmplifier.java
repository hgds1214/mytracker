package com.zeus.tec.util;

import com.github.mikephil.charting.data.Entry;

import java.util.ArrayList;
import java.util.List;

//分段放大
public class SegmentAmplifier {

    private static final int SEGMENT_COUNT = 15;

    /**
     * 生成15段放大倍数
     *
     * @param targetGain 第10段及之后的目标放大倍数
     * @return 15段增益数组，下标0对应第1段
     */
    public static double[] buildGainTable(double targetGain) {
        double[] gains = new double[SEGMENT_COUNT];

        for (int i = 1; i <= SEGMENT_COUNT; i++) {
            if (i <= 3) {
                gains[i - 1] = 1.0;
            } else if (i >= 10) {
                gains[i - 1] = targetGain;
            } else {
                // 第4~9段，共6段平滑过渡
                double t = (double) (i - 3) / 7.0;
                double s = smoothStep(t);
                gains[i - 1] = 1.0 + (targetGain - 1.0) * s;
            }
        }

        return gains;
    }

    /**
     * 平滑过渡函数
     */
    private static double smoothStep(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * 对数据按15段进行放大
     *
     * @param data 原始数据
     * @param targetGain 目标放大倍数
     * @return 放大后的数据
     */
    public static double[] amplify(double[] data, double targetGain) {
        if (data == null || data.length == 0) {
            return new double[0];
        }

        double[] result = new double[data.length];
        double[] gains = buildGainTable(targetGain);

        int segmentLength = (int) Math.ceil(data.length / 15.0);

        for (int i = 0; i < data.length; i++) {
            int segmentIndex = i / segmentLength;

            if (segmentIndex >= 15) {
                segmentIndex = 14;
            }

            result[i] = data[i] * gains[segmentIndex];
        }

        return result;
    }

    public static List<Entry> amplifyEntry(List<Entry> dataEntry, double targetGain,float max) {
        if (dataEntry == null || dataEntry.size() == 0) {
            return dataEntry;
        }
       // double[] result = new double[data.length];
        List<Entry> entryList = new ArrayList<>();
        double[] gains = buildGainTable(targetGain);
        int segmentLength = (int) Math.ceil(dataEntry.size() / 15.0);
        for (int i = 0; i < dataEntry.size(); i++) {
            int segmentIndex = i / segmentLength;

            if (segmentIndex >= 15) {
                segmentIndex = 14;
            }
            double y = dataEntry.get(i).getY()*gains[segmentIndex];
            entryList.add(new Entry(i,(float)y+max ));
           // dataEntry.get(i).setY((float)(dataEntry.get(i).getY()*gains[segmentIndex]));
        }

        return entryList;
    }
}
