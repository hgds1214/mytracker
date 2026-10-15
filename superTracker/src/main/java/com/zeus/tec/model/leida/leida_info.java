package com.zeus.tec.model.leida;

import com.zeus.tec.model.leida.main.MainCache;

import java.io.Serializable;

import io.objectbox.annotation.Entity;
import io.objectbox.annotation.Id;
@Entity
public class leida_info implements Serializable {
    @Id
    public long id;
    private static leida_info _instance = new leida_info();
    public static leida_info GetInstance()
    {
        if (_instance == null)
        {
            _instance = new leida_info();

        }
        return _instance;
    }
    public  static  void setInstance (leida_info leidaInfo){
       _instance = leidaInfo;
    }
    public String creatTime = "";
    // 企业编号
    public String projectId = "";
    // 采样长度：0为512，1为1024，2为2048
    public int sampleLength = 1;
   //public int [] SpLength = {512,1024,2048};
    // 采样频率 0为1000，1为2000，2为4000
    public int frequency = 1;
    //public int [] FR = {1000,2000,4000};
    // 放大倍数
    public int  Amp1 =13; //范围0-63倍 。0代表13.5db 没放大一倍就是加0.5db。
    // 延迟点数
    public int  Delay1 = 1 ;
    // 叠加次数
    public int overlaynumbe = 32;
    // 打点距离（钻杆长度）
    public float drillPipeLength = 100.0f;
    // 时间间隔
    public float timeSpace = 300;

    //陀螺阈值
    public float GYROThreshold = 20;

    //下载地址
    public String dataDownload = "";

    //采集点数
    public int PointCount=0;

    //采集深度
    public float TotalDis =0;


    public long deviceID;

    // 是否数据合成
    public boolean isMerged;

    // 文件父目录，底下存放图片、数据文件、压缩文件
    public String projectRoot;
    // 数据文件
    public String dataPath;
    // 压缩文件
    public String zipPath;
    // 采集运行时长

}
