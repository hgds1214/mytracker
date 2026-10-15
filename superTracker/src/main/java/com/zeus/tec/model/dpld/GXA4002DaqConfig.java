package com.zeus.tec.model.dpld;
import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.zeus.tec.util.Filter.TrapezoidFilterConfig;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class GXA4002DaqConfig {


    public float RodSpeedWave = 4780;//新增
    /**
     * C#结构体总字节数
     */
    public static final int BYTE_SIZE = 112;

    public TrapezoidFilterConfig trapezoidFilterConfig = new TrapezoidFilterConfig();
    /*
     * Java 没有 unsigned byte，这里用 int 表示 0~255
     */
    public int Amp;

    /**
     * 原输入范围参数，现修改为预触发点数
     */
    public int PreTrigerPoints;

    /**
     * 采样模式
     */
    public int DaqMode;

    /**
     * 数据叠加算法
     */
    public int DataProcessMethod;

    /**
     * ushort，Java 用 int 表示 0~65535
     */
    public int DaqTimes;

    /**
     * ushort，Java 用 int 表示 0~65535
     */
    public int DaqLength;

    /**
     * uint，Java 用 long 表示 0~4294967295
     */
    public long Frequence;

    /**
     * 触发电压
     */
    public float TrigerVoltage;

    /**
     * uint
     */
    public long DelayPoints;

    /**
     * DDS频率
     */
    public long DdsFreq;

    /**
     * 正弦始终为0，为1则表示是脉冲波
     */
    public long DdsPhase;

    public long DdsPoints;

    public long DdsAmp;

    /**
     * 使用通道数：1 = 只用第一通道，其他为2通道
     */
    public int UsedChn;

    /**
     * wifi发送包间隔
     */
    public int SendInterval;

    public int rev2;
    public int rev3;
    public float Amp_float; //V4新增实际放大倍数值
    /**
     * 幅度校准值，固定7个float
     */
    public float[] AmpOffset = new float[6];//v4取一个float用于 Amp_float放大倍数

    /**
     * 直流校准值，固定8个float
     */
    public float[] DcOffset = new float[8];

    /**
     * 传感器灵敏度，固定2个float
     */
    public float[] Sensitivity = new float[2];

    /**
     * 配置CRC校验
     */
    public long ConfigCrc;



    /**
     * 转换为字节数组
     */
    public byte[] toByteArray() {
        checkArrayLength();

        ByteBuffer buffer = ByteBuffer.allocate(BYTE_SIZE);

        /*
         * C# / Windows / 常见MCU通信一般使用小端序
         */
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        putUByte(buffer, 0);
        putUByte(buffer, PreTrigerPoints);
        putUByte(buffer, DaqMode);
        putUByte(buffer, DataProcessMethod);

        putUShort(buffer, DaqTimes);
        putUShort(buffer, DaqLength);

        putUInt(buffer, Frequence);

        buffer.putFloat(TrigerVoltage);

        putUInt(buffer, DelayPoints);
        putUInt(buffer, DdsFreq);
        putUInt(buffer, DdsPhase);
        putUInt(buffer, DdsPoints);
        putUInt(buffer, DdsAmp);

        putUByte(buffer, UsedChn);
        putUByte(buffer, SendInterval);
        putUByte(buffer, rev2);
        putUByte(buffer, rev3);
        buffer.putFloat(Amp_float);
        for (float v : AmpOffset) {
            buffer.putFloat(v);
        }

        for (float v : DcOffset) {
            buffer.putFloat(v);
        }

        for (float v : Sensitivity) {
            buffer.putFloat(v);
        }

        putUInt(buffer, ConfigCrc);

        return buffer.array();
    }

    public static final String SP_NAME = "gxa4002_config";
    public static final String KEY_CONFIG = "config_json";
    private static final Gson gson = new Gson();
    public static GXA4002DaqConfig loadConfig(SharedPreferences sp) {
         //sp;// = getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);

        String json = sp.getString(KEY_CONFIG, null);

        if (json == null || json.trim().isEmpty()) {
            return createDefaultConfig();
        }

        try {
            GXA4002DaqConfig config = gson.fromJson(json, GXA4002DaqConfig.class);

            if (config.AmpOffset == null || config.AmpOffset.length != 6) {
                config.AmpOffset = new float[6];
            }

            if (config.DcOffset == null || config.DcOffset.length != 8) {
                config.DcOffset = new float[8];
            }

            if (config.Sensitivity == null || config.Sensitivity.length != 2) {
                config.Sensitivity = new float[]{1.0f, 1.0f};
            }

            return config;
        } catch (Exception e) {
            return createDefaultConfig();
        }
    }
    public static void saveConfig(GXA4002DaqConfig config,SharedPreferences sp) {
        String json = gson.toJson(config);
        sp.edit().putString(KEY_CONFIG, json).apply();
    }

    private  static GXA4002DaqConfig createDefaultConfig() {
        GXA4002DaqConfig config = new GXA4002DaqConfig();
        config.Amp = 0x00;
        config.PreTrigerPoints = 50;
        config.DaqMode = 0x01;
        config.DataProcessMethod = 0x00;
        config.DaqTimes = 1;
        config.DaqLength = 1024;
        config.Frequence = 1000000;
        config.TrigerVoltage = 100.0f;
        config.DelayPoints = 0;
        config.DdsFreq = 1000;
        config.DdsPhase = 1;
        config.DdsPoints = 20;
        config.DdsAmp = 50000;
        config.UsedChn = 1;
        config.SendInterval = 5;
        config.rev2 = 0;
        config.rev3 = 0;
        config.AmpOffset = new float[]{0, 0, 0, 0, 0, 0};
        config.DcOffset = new float[]{0, 0, 0, 0, 0, 0, 0, 0};
        config.Sensitivity = new float[]{0, 0};
        config.ConfigCrc = 0;
        return config;
    }
    private void checkArrayLength() {
        if (AmpOffset == null || AmpOffset.length != 6) {
            throw new IllegalArgumentException("AmpOffset长度必须为6");
        }
        if (DcOffset == null || DcOffset.length != 8) {
            throw new IllegalArgumentException("DcOffset长度必须为8");
        }
        if (Sensitivity == null || Sensitivity.length != 2) {
            throw new IllegalArgumentException("Sensitivity长度必须为2");
        }
    }

    private static void putUByte(ByteBuffer buffer, int value) {
        if (value < 0 || value > 0xFF) {
            throw new IllegalArgumentException("byte参数超出范围: " + value);
        }
        buffer.put((byte) (value & 0xFF));
    }

    private static void putUShort(ByteBuffer buffer, int value) {
        if (value < 0 || value > 0xFFFF) {
            throw new IllegalArgumentException("ushort参数超出范围: " + value);
        }
        buffer.putShort((short) (value & 0xFFFF));
    }

    private static void putUInt(ByteBuffer buffer, long value) {
        if (value < 0 || value > 0xFFFFFFFFL) {
            throw new IllegalArgumentException("uint参数超出范围: " + value);
        }

        buffer.putInt((int) (value & 0xFFFFFFFFL));
    }

    private static void putFloat(ByteBuffer buffer, float value) {
        if (value < 0 || value > 0xFFFFFFFFL) {
            throw new IllegalArgumentException("uint参数超出范围: " + value);
        }
        buffer.putFloat(value);
    }
}