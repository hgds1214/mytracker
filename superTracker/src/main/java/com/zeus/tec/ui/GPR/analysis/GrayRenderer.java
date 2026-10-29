package com.zeus.tec.ui.GPR.analysis;
import android.graphics.Bitmap;
import java.io.IOException;

final class GrayRenderer {
    static Bitmap render(TraceFile f,int first,int count,int requestedWidth,int requestedHeight,
                         double contrast,boolean normalize) throws IOException {
        int w=Math.max(1,Math.min(count,Math.min(1200,requestedWidth)));
        int h=Math.max(1,Math.min(f.samples,Math.min(1024,requestedHeight)));
        double[] trace=new double[f.samples];float[] image=new float[w*h];double squares=0;
        for(int x=0;x<w;x++){
            ProcessingPipeline.check();int t=first+(int)((long)x*count/w);f.read(t,trace);
            double peak=0;if(normalize)for(double v:trace)peak=Math.max(peak,Math.abs(v));
            double divisor=normalize?Math.max(peak,1e-100):1;
            for(int y=0;y<h;y++){
                int lo=(int)((long)y*f.samples/h),hi=Math.max(lo+1,(int)((long)(y+1)*f.samples/h));
                double v=trace[lo];for(int s=lo+1;s<hi;s++)if(Math.abs(trace[s])>Math.abs(v))v=trace[s];
                v/=divisor;image[y*w+x]=(float)v;squares+=v*v;
            }
        }
        double limit=normalize?1:Math.max(1e-100,3*Math.sqrt(squares/image.length));
        int[] pixels=new int[image.length];
        for(int i=0;i<pixels.length;i++){
            int gray=(int)Math.round(127.5+127.5*Math.max(-1,Math.min(1,image[i]/limit*contrast)));
            pixels[i]=0xff000000|(gray<<16)|(gray<<8)|gray;
        }
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
    }
}
