package com.zeus.tec.ui.dpld.utils;

import android.os.Bundle;

import com.zeus.tec.model.dpld.DpldDetectInfo;
import com.zeus.tec.model.dpld.DpldProjectInfo;
import com.zeus.tec.util.Filter.TrapezoidFilterConfig;

public class DpldCache {

    public TcpClient tcpClient ;

    public static DpldCache dpldCache ;

    public  DpldDetectInfo dpldDetectInfo = new DpldDetectInfo();

    public float currentVelocity =4780;

    public String dpldDrillFilePath;

    public TrapezoidFilterConfig filterConfig = new TrapezoidFilterConfig();
    public float [][] rawDataArray ;

    public static DpldCache newInstance() {
        if (dpldCache==null){
            dpldCache = new DpldCache();
        }
        else {
        }
        return dpldCache;
    }

    public  DpldProjectInfo dpldProjectInfo ;





}
