package com.zeus.tec.ui.GPR.util;


import android.content.Context;

import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.leida.sampleTest.DataCache.SampleBean;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;


/**
 * GPR DZT文件保存
 * <p>
 * 基于真实DZT模板
 *
 */
public class DztWriter {
    /**
     * DZT固定头
     */
    private static final int HEADER_SIZE = 1024;
    /**
     * 保存DZT
     *
     * @param context
     * @param file          输出文件
     * @param data          雷达道数据
     * @param sampleLength  采样点
     * @param frequency     MHz
     * @param templateAsset 模板文件
     */
    public static void save(Context context, File file, List<DataCache.SampleBean> data,
            int sampleLength, int frequency, String templateAsset
    ) throws Exception {
        if (data == null || data.size() == 0) {
            throw new Exception("没有雷达数据");
        }
        /*
         * 读取模板Header
         */
        byte[] header = readTemplate(context, templateAsset);
        if (header.length < HEADER_SIZE) {
            throw new Exception("DZT模板错误");
        }
        /*
         * 修改Header
         */
        modifyHeader(header, sampleLength, data.size(), frequency);
        BufferedOutputStream out = new BufferedOutputStream(new FileOutputStream(file));
        /*
         * 写Header
         */
        out.write(header, 0, HEADER_SIZE);
        /*
         * 写雷达数据
         */

        for (SampleBean bean : data) {
            writeTrace(out, bean.Sample, sampleLength);
        }

        out.flush();
        out.close();
    }


    /**
     * 修改DZT头
     */
    private static void modifyHeader(byte[] header, int sampleLength, int traceCount, int frequency) {
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        /*
         * offset 4
         *
         * rh_nsamp
         *
         * 每道采样点
         */
        buffer.putShort(4, (short) sampleLength);
        /*
         * offset 6
         *
         * bit
         */
        buffer.putShort(6, (short) 16);
        /*
         * offset 10
         *
         * scans/sec
         */
        float scanRate = 1000.0f / frequency;
        buffer.putFloat(10, scanRate);
        /*
         * offset 26
         *
         * 时间窗 ns
         *
         * sample/frequency
         */
        float timeWindow = sampleLength * 1000.0f / frequency;
        buffer.putFloat(26, timeWindow);
        /*
         * offset 30
         *
         * pass
         */
        buffer.putShort(30, (short) 1);
        /*
         * offset52
         *
         * channel
         */
        buffer.putShort(52, (short) 1);
        char [] projectName = GprCache.GetInstance().gprInfo.projectId.toCharArray();
        for (int i = 0; i < projectName.length; i++) {
            buffer.putChar(114+i,projectName[i]);
        }
    }


    /**
     * 写一道数据
     * <p>
     * DZT:
     * <p>
     * uint16
     * <p>
     * 0对应负最大
     * 32768对应0
     * 65535对应正最大
     */
    private static void writeTrace(BufferedOutputStream out, float[] samples, int sampleLength) throws Exception
    {
        ByteBuffer buffer = ByteBuffer.allocate(sampleLength * 2);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        /*
         * 找当前道最大值
         */
        float max = 0;
        for (int i = 0; i < sampleLength; i++) {
            float v = samples[i];
            if (Math.abs(v) > max) {max = Math.abs(v);}
        }
        if (max < 1)
            max = 1;
        for (int i = 0; i < sampleLength; i++) {
            float value = samples[i];
            /*
             * 归一化
             *
             * -1 ~ +1
             */
            float norm = value / max;
            int dztValue = Math.round(32768 + norm * 30000);
            if (dztValue < 0)
                dztValue = 0;
            if (dztValue > 65535)
                dztValue = 65535;
            buffer.putShort((short) dztValue);
        }
        out.write(buffer.array());
    }


    /**
     * 读取模板
     */
    private static byte[] readTemplate(Context context, String asset) throws Exception {
        InputStream input = context.getAssets().open(asset);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int len;
        while ((len = input.read(buf)) > 0) {
            bos.write(buf, 0, len);}
        input.close();
        byte[] all = bos.toByteArray();
        byte[] header = new byte[HEADER_SIZE];
        System.arraycopy(all, 0, header, 0, HEADER_SIZE);
        return header;
    }
}
