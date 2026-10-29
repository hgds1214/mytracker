package com.zeus.tec.ui.GPR.analysis;

import java.io.*;
import java.nio.*;

/** Single-channel DZT or private little-endian double-precision processing cache. */
public final class TraceFile implements Closeable {
    public final int samples, traces, bits;
    public final double rangeNs, scansPerMeter;
    public final long offset, trailingBytes;
    public final File file;
    private final RandomAccessFile raf;
    private final boolean cache;
    private final byte[] bytes;
    private boolean closed;
    private final long openedLength, openedModified;
    private TraceFile(File f, RandomAccessFile r, int n, int t, int b, double range,
                      double spm, long off, long tail, boolean internal) {
        file=f; raf=r; samples=n; traces=t; bits=b; rangeNs=range;
        scansPerMeter=spm; offset=off; trailingBytes=tail; cache=internal;
        bytes=new byte[n*(internal?8:b/8)];openedLength=f.length();openedModified=f.lastModified();
    }
    public static TraceFile dzt(File f) throws IOException {
        RandomAccessFile r=new RandomAccessFile(f,"r");
        try {
            byte[] h=new byte[54]; r.readFully(h);
            ByteBuffer b=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
            int tag=b.getShort(0)&65535, data=b.getShort(2)&65535;
            int n=b.getShort(4)&65535, bits=b.getShort(6)&65535, channels=b.getShort(52)&65535;
            double range=b.getFloat(26), spm=b.getFloat(14);
            if(tag!=0x00ff) throw new IOException("不支持的DZT标识："+Integer.toHexString(tag));
            if(n<2 || (bits!=8 && bits!=16 && bits!=32)) throw new IOException("DZT采样点数或位宽无效");
            if(channels!=1) throw new IOException("目前仅支持单通道DZT；该文件通道数："+channels);
            if(!ProcessingPipeline.finite(range)||range<=0) throw new IOException("DZT时间窗无效，无法确定采样间隔");
            // 与上传 readDZT.m 采用相同约定；特殊厂商扩展必须单独确认。
            long off=data<1024 ? data*1024L : channels*1024L;
            if(off<1024 || off>=r.length()) throw new IOException("DZT数据偏移无效");
            long stride=(long)n*bits/8, payload=r.length()-off, count=payload/stride;
            if(count<1 || count>Integer.MAX_VALUE) throw new IOException("DZT完整道数无效");
            return new TraceFile(f,r,n,(int)count,bits,range,spm,off,payload%stride,false);
        } catch(Throwable e) { r.close(); throw e; }
    }
    public static TraceFile cache(File f, TraceFile geometry) throws IOException {
        long expected=(long)geometry.samples*geometry.traces*8;
        if(f.length()!=expected) throw new IOException("处理缓存长度错误");
        return new TraceFile(f,new RandomAccessFile(f,"r"),geometry.samples,geometry.traces,64,
            geometry.rangeNs,geometry.scansPerMeter,0,0,true);
    }
    public synchronized void verifyUnchanged() throws IOException {
        if(closed || file.length()!=openedLength || file.lastModified()!=openedModified)
            throw new IOException("数据文件已改变，请停止采集并重新打开分析");
    }
    public double dtNs() { return rangeNs/(samples-1); }
    public synchronized void read(int index, double[] out) throws IOException {
        if(closed) throw new IOException("数据源已关闭");
        if(index<0||index>=traces||out.length!=samples) throw new IOException("雷达道索引/长度无效");
        raf.seek(offset+(long)index*bytes.length); raf.readFully(bytes);
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<samples;i++) out[i]=cache?b.getDouble():bits==8?(b.get()&255)-128:
            bits==16?(b.getShort()&65535)-32768:b.getInt();
    }
    public synchronized void close() throws IOException { if(!closed){closed=true;raf.close();} }
    public static final class Writer implements Closeable {
        private final OutputStream out;
        private final ByteBuffer b;
        public Writer(File f,int n) throws IOException {
            out=new BufferedOutputStream(new FileOutputStream(f),65536);
            b=ByteBuffer.allocate(n*8).order(ByteOrder.LITTLE_ENDIAN);
        }
        public void write(double[] x) throws IOException {
            b.clear();
            for(double v:x){if(!ProcessingPipeline.finite(v))throw new IOException("处理结果溢出，请调整参数");b.putDouble(v);}
            out.write(b.array());
        }
        public void close() throws IOException {out.close();}
    }
}
