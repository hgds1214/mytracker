package com.zeus.tec.ui.CMSW.util;


import com.zeus.tec.model.cmsw.CmswAnchorInfo;
import com.zeus.tec.model.cmsw.CmswDetectInfo;
import com.zeus.tec.model.cmsw.CmswProjectInfo;
import com.zeus.tec.ui.dpld.utils.TcpClient;
import com.zeus.tec.util.Filter.TrapezoidFilterConfig;

public class CmswCache {
    public TcpClient tcpClient ;
    public static CmswCache cmswCache ;

    public CmswAnchorInfo cmswAnchorInfo;

    public CmswDetectInfo cmswDetectInfo = new CmswDetectInfo();

    public String cmswProjectFilePath;
    public String cmswAnchorFilePath;

    public float [][] rawDataArray ;
    public TrapezoidFilterConfig filterConfig = new TrapezoidFilterConfig();
    public static CmswCache newInstance() {
        // Bundle args = new Bundle();
        if (cmswCache==null){
            cmswCache = new CmswCache();
        }
        else {

        }
        return cmswCache;
    }

    public  float calculateAnchorLength (float anchorDiameter,float anchoringAgentLength,float anchoringAgentDiameter,float drillDiameter){
        //锚固剂体积
        float num1 = anchoringAgentLength*3.14f*((anchoringAgentDiameter*anchoringAgentDiameter)/4);
        float num2 = 3.14f*(drillDiameter*drillDiameter/4f)-3.14f*(anchorDiameter*anchorDiameter/4);
        return  (num1/num2)/1.2f;

    }

    public CmswProjectInfo cmswProjectInfo ;
}
