package com.zeus.tec.util.Filter;

import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;

public class TrapezoidFilterConfig {

    public boolean applyTrapezoidFilter = true;
    /**
     * 通带开始
     */
    public double lowFreq = 100;

    /**
     * 通带结束
     */
    public double highFreq = 2000;
    /**
     * 最小显示频率
     */
    public float minFreq = 0;

    /**
     * 最大显示频率
     */
    public float MaxFreq = 30000;

    /**
     * 两侧过渡带宽
     */
    public double transitionWidth = 300;

    /**
     * 采样率
     */
    public double sampleRate = 100000;

    public static Gson gson  = new Gson();
    public static TrapezoidFilterConfig loadConfig(SharedPreferences sp) {
        //sp;// = getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        String json = sp.getString("filterconfig_json", null);
        if (json == null || json.trim().isEmpty()) {
            return createDefaultConfig();
        }
        try {
            TrapezoidFilterConfig config = gson.fromJson(json, TrapezoidFilterConfig.class);
            return config;
        } catch (Exception e) {
            return createDefaultConfig();
        }
    }
    public static void saveConfig(TrapezoidFilterConfig config,SharedPreferences sp) {
        String json = gson.toJson(config);
        sp.edit().putString("filterconfig_json", json).apply();
    }

    public double getF1() {
        return Math.max(0, lowFreq - transitionWidth);
    }

    public double getF2() {
        return lowFreq;
    }

    public double getF3() {
        return highFreq;
    }

    public double getF4() {
        double nyquist = sampleRate / 2.0;
        return Math.min(
                nyquist,
                highFreq + transitionWidth
        );
    }
    private  static TrapezoidFilterConfig createDefaultConfig() {
        TrapezoidFilterConfig config = new TrapezoidFilterConfig();
        return config;
    }
}
