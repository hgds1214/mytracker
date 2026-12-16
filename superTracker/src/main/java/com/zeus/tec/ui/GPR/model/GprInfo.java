package com.zeus.tec.ui.GPR.model;

public class GprInfo {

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
}
