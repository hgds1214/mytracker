package com.zeus.tec.util.Filter;

public class FilterConfig {

    public static final int TYPE_LOW_PASS = 0;
    public static final int TYPE_HIGH_PASS = 1;
    public static final int TYPE_BAND_PASS = 2;
    public static final int TYPE_BAND_STOP = 3;

    public int filterType = TYPE_BAND_PASS;

    public double lowCutFreq = 10.0;
    public double highCutFreq = 100.0;

    public double sampleRate = 100000.0;
}
