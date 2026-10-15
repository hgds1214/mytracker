package com.zeus.tec.ui.GPR.util;

import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.ui.GPR.model.GprInfo;

public class GprCache {


    public static GprCache GetInstance()
    {
        if (_instance == null)
        {
            _instance = new GprCache();
        }
        return _instance;
    }
    public static GprCache _instance;
    public String deviceIp = "";
    public GprInfo gprInfo = new GprInfo();

    public String projectPath= "";
}
