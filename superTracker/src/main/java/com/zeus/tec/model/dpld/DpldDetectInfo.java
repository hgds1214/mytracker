package com.zeus.tec.model.dpld;

public class DpldDetectInfo {

    public float sampleLength ;
    public  float drillWaveSpeed =5120f;
    public  float calcuDrillDepth ;
    public float designDrillDepth;
    public float groundHeight ;
    public boolean isConnect ;
    public float electric;
    // (1/fs)*sampleLength*drillWaveSpeed = calcuDrillDepth;
    //sampleLength = calcuDrillDepth*fs/drillWaveSpeed;
}
