package com.zeus.tec.ui.dpld.utils;

import android.os.Bundle;

import com.zeus.tec.model.dpld.DpldDetectInfo;
import com.zeus.tec.model.dpld.DpldProjectInfo;

public class DpldCache {

    public TcpClient tcpClient ;
    public static DpldCache dpldCache ;

    public  DpldDetectInfo dpldDetectInfo;

    public String dpldDrillFilePath;

    public float [][] rawDataArray ;

    public static DpldCache newInstance() {
       // Bundle args = new Bundle();
        if (dpldCache==null){
            dpldCache = new DpldCache();
        }
        else {

        }
        return dpldCache;
    }

    public  DpldProjectInfo dpldProjectInfo ;





}
