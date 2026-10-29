package com.zeus.tec.ui.GPR.analysis;

import java.io.*;
import java.util.concurrent.CancellationException;

/** Two streaming passes: sample-axis kernels, then trace-axis background and gain. */
public final class ProcessingPipeline {
    public static final class Params {
        public boolean bandpass=true, dewow=true, background=true, gain=true, matlabDewow=true;
        public double lowMHz=80, highMHz=160, windowNs=5, gainPerNs=.05;
        public int order=4, backgroundTraces=501;
        public Params copy(){Params p=new Params();p.bandpass=bandpass;p.dewow=dewow;p.background=background;
            p.gain=gain;p.matlabDewow=matlabDewow;p.lowMHz=lowMHz;p.highMHz=highMHz;
            p.windowNs=windowNs;p.gainPerNs=gainPerNs;p.order=order;p.backgroundTraces=backgroundTraces;return p;}
        public void validate(TraceFile f) {
            if(bandpass){new RadarAlgorithms.Bandpass(f.dtNs(),lowMHz,highMHz,order);
                if(f.samples<=6*order)throw new IllegalArgumentException("采样点不足，无法进行零相位滤波");}
            if(dewow&&(!finite(windowNs)||windowNs<=0))throw new IllegalArgumentException("Dewow窗口必须大于0 ns");
            if(background&&(backgroundTraces<1||backgroundTraces>100001))throw new IllegalArgumentException("背景窗口范围：1～100001道");
            if(gain&&(!finite(gainPerNs)||gainPerNs<0||gainPerNs>100))throw new IllegalArgumentException("线性增益范围：0～100 /ns");
        }
    }
    public interface Progress { void update(int percent); }
    public static boolean finite(double x){return !Double.isNaN(x)&&!Double.isInfinite(x);}
    public static void check(){if(Thread.currentThread().isInterrupted())throw new CancellationException("已取消处理");}
    public static TraceFile process(TraceFile raw,Params p,File session,Progress progress) throws IOException {
        p.validate(raw); check();raw.verifyUnchanged();
        long need=(long)raw.samples*raw.traces*16+16*1024*1024;
        if(session.getUsableSpace()<need)throw new IOException("缓存空间不足，需要约 "+(need/1048576)+" MB");
        File stage=File.createTempFile("stage_",".bin",session), result=File.createTempFile("result_",".bin",session);
        boolean success=false;
        try {
            double[] x=new double[raw.samples];
            RadarAlgorithms.Bandpass bp=p.bandpass?new RadarAlgorithms.Bandpass(raw.dtNs(),p.lowMHz,p.highMHz,p.order):null;
            try(TraceFile.Writer w=new TraceFile.Writer(stage,raw.samples)){
                for(int t=0;t<raw.traces;t++){
                    check();raw.read(t,x);if(bp!=null)bp.apply(x);
                    if(p.dewow)RadarAlgorithms.dewow(x,raw.dtNs(),p.windowNs,p.matlabDewow);
                    w.write(x);if(t%32==0)progress.update((int)(45L*t/raw.traces));
                }
            }
            try(TraceFile source=TraceFile.cache(stage,raw);TraceFile.Writer w=new TraceFile.Writer(result,raw.samples)){
                double[] sum=new double[raw.samples],scratch=new double[raw.samples];
                int win=Math.min(p.backgroundTraces,raw.traces);if(win%2==0)win++;
                int half=win/2,lo=0,hi=-1;
                for(int t=0;t<raw.traces;t++){
                    check();
                    if(p.background){
                        int nextLo=Math.max(0,t-half),nextHi=Math.min(raw.traces-1,t+half);
                        while(lo<nextLo){check();source.read(lo++,scratch);for(int s=0;s<sum.length;s++)sum[s]-=scratch[s];}
                        while(hi<nextHi){check();source.read(++hi,scratch);for(int s=0;s<sum.length;s++)sum[s]+=scratch[s];}
                    }
                    source.read(t,x);
                    if(p.background)for(int s=0;s<x.length;s++)x[s]-=sum[s]/(hi-lo+1);
                    if(p.gain)RadarAlgorithms.gain(x,raw.dtNs(),p.gainPerNs);
                    w.write(x);if(t%32==0)progress.update(45+(int)(55L*t/raw.traces));
                }
            }
            check();raw.verifyUnchanged();TraceFile out=TraceFile.cache(result,raw);success=true;progress.update(100);return out;
        } finally {stage.delete();if(!success)result.delete();}
    }
}
