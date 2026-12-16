package com.zeus.tec.model.cmsw;

public class CmswAnchorInfo { //锚杆信息
   public int anchorType = 0; //锚杆类型 0 锚杆 / 1 = 锚索 (不显示)
   public int rockFormationType  = 0; //岩层类型 0 = 煤层 1 = 岩层
   public float Adhesion = 2.57f ; //粘结力 Mpa 1.5-3.5 def:2.57
   public float anchorDiameter = 22; //锚杆直径 mm 1-100  def:22
   public float anchoringAgentLength = 800;//锚固剂长度 mm 800 1-9999 def 800
   public float anchoringAgentDiameter = 23;//锚固剂长度 mm 1-100 def 23
   public float rodSpeedWave = 5120; //杆体波速 m/s 1-9999 def 5120
   public float anchorSpeedWave = 3800;//锚固波速 m/s 1-9999 def 3800
   public float designLength = 2300; //设计长度 mm 1-99999 def 2300
   public float drillDiameter = 28;//钻孔直径 mm 1-300 def 28

   public float exposedLength = 50; // 外露长度 mm 0-500 def 50
   public int anchorIndex = 0;
   public float calculateAnchorLength = 0;

}
