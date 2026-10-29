package com.zeus.tec.ui.GPR.analysis;

import java.util.*;

/** Pure Java kernels. No Android or third-party DSP dependency. */
public final class RadarAlgorithms {
    private RadarAlgorithms() {}
    public static void dewow(double[] x,double dt,double windowNs,boolean matlabCompatibility) {
        int win=(int)Math.min(2L*x.length+1,Math.max(3,Math.round(windowNs/dt)));
        if(win%2==0)win++;
        int half=win/2;
        double[] original=matlabCompatibility?x:x.clone();
        // MATLAB compatibility intentionally uses already updated earlier samples.
        // Snapshot mode uses prefix sums for an ordinary centered moving average.
        if(!matlabCompatibility){
            double[] prefix=new double[x.length+1];
            for(int i=0;i<x.length;i++)prefix[i+1]=prefix[i]+original[i];
            for(int i=0;i<x.length;i++){
                int lo=Math.max(0,i-half),hi=Math.min(x.length,i+half+1);
                x[i]=original[i]-(prefix[hi]-prefix[lo])/(hi-lo);
            }
        } else {
            // O(n): running sum tracks in-place updates exactly.
            int lo=0,hi=Math.min(x.length-1,half); double sum=0;
            for(int j=lo;j<=hi;j++)sum+=x[j];
            for(int i=0;i<x.length;i++){
                double old=x[i]; x[i]=old-sum/(hi-lo+1); sum+=x[i]-old;
                int nextLo=Math.max(0,i+1-half),nextHi=Math.min(x.length-1,i+1+half);
                while(lo<nextLo)sum-=x[lo++];
                while(hi<nextHi)sum+=x[++hi];
            }
        }
    }
    public static void gain(double[] x,double dt,double slope) {
        for(int i=0;i<x.length;i++) x[i]*=1+slope*i*dt;
    }
    public static final class Bandpass {
        public final double[][] sos;
        private final int pad;
        public Bandpass(double dtNs,double lowMHz,double highMHz,int order) {
            double fs=1000/dtNs;
            if(order<1||order>6||!(dtNs>0&&lowMHz>0&&highMHz>lowMHz&&highMHz<fs/2))
                throw new IllegalArgumentException("带通参数无效：0 < 下限 < 上限 < Nyquist，阶数1～6");
            pad=6*order; // MATLAB transfer-function filtfilt: 3*(2*n)
            double wl=2*fs*Math.tan(Math.PI*lowMHz/fs), wh=2*fs*Math.tan(Math.PI*highMHz/fs);
            double bw=wh-wl,w0=Math.sqrt(wl*wh);
            List<C> poles=new ArrayList<>();
            for(int k=0;k<order;k++) {
                double theta=Math.PI*(2*k+1+order)/(2*order);
                C p=new C(Math.cos(theta),Math.sin(theta)).scale(bw/2);
                C root=p.mul(p).sub(new C(w0*w0,0)).sqrt();
                for(C s:new C[]{p.add(root),p.sub(root)}) {
                    C z=new C(2*fs,0).add(s).div(new C(2*fs,0).sub(s));
                    poles.add(z);
                }
            }
            sos=new double[order][6]; boolean[] used=new boolean[poles.size()]; int section=0;
            for(int i=0;i<poles.size();i++) if(!used[i]) {
                C p=poles.get(i); int best=-1; double error=Double.MAX_VALUE;
                for(int j=i+1;j<poles.size();j++)if(!used[j]){
                    C q=poles.get(j); double d=Math.hypot(q.r-p.r,q.i+p.i);
                    if(Math.abs(p.i)<1e-9 && Math.abs(q.i)<1e-9)d=0;
                    if(d<error){error=d;best=j;}
                }
                if(best<0||error>1e-6)throw new IllegalArgumentException("无法配对滤波器极点");
                used[i]=used[best]=true; C q=poles.get(best);
                sos[section++]=new double[]{1,0,-1,1,-p.add(q).r,p.mul(q).r};
            }
            // Each section receives a zero at +1 and -1; normalize at warped band center.
            double omega=2*Math.atan(w0/(2*fs)); C e=new C(Math.cos(-omega),Math.sin(-omega));
            for(double[] s:sos) {
                C num=new C(s[0],0).add(e.scale(s[1])).add(e.mul(e).scale(s[2]));
                C den=new C(1,0).add(e.scale(s[4])).add(e.mul(e).scale(s[5]));
                double g=den.abs()/num.abs(); for(int j=0;j<3;j++)s[j]*=g;
            }
        }
        public void apply(double[] x) {
            if(x.length<=pad)throw new IllegalArgumentException("采样点数必须大于 "+pad);
            double[] y=new double[x.length+2*pad]; System.arraycopy(x,0,y,pad,x.length);
            for(int i=0;i<pad;i++){y[i]=2*x[0]-x[pad-i];y[pad+x.length+i]=2*x[x.length-1]-x[x.length-2-i];}
            filter(y);reverse(y);filter(y);reverse(y);System.arraycopy(y,pad,x,0,x.length);
        }
        private void filter(double[] x) {
            for(double[] s:sos){
                double dc=(s[0]+s[1]+s[2])/(1+s[4]+s[5]);
                double z1=(dc-s[0])*x[0],z2=(s[2]-s[5]*dc)*x[0];
                for(int i=0;i<x.length;i++){
                    double v=x[i],y=s[0]*v+z1;
                    z1=s[1]*v-s[4]*y+z2;z2=s[2]*v-s[5]*y;x[i]=y;
                }
            }
        }
        private void reverse(double[] x){for(int i=0,j=x.length-1;i<j;i++,j--){double t=x[i];x[i]=x[j];x[j]=t;}}
    }
    private static final class C {
        final double r,i; C(double a,double b){r=a;i=b;}
        C add(C z){return new C(r+z.r,i+z.i);} C sub(C z){return new C(r-z.r,i-z.i);}
        C scale(double a){return new C(r*a,i*a);} C mul(C z){return new C(r*z.r-i*z.i,r*z.i+i*z.r);}
        C div(C z){double d=z.r*z.r+z.i*z.i;return new C((r*z.r+i*z.i)/d,(i*z.r-r*z.i)/d);}
        double abs(){return Math.hypot(r,i);} C sqrt(){double a=abs();return new C(Math.sqrt(Math.max(0,(a+r)/2)),Math.copySign(Math.sqrt(Math.max(0,(a-r)/2)),i));}
    }
}
