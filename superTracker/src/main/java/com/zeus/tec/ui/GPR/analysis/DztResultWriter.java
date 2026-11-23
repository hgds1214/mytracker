package com.zeus.tec.ui.GPR.analysis;

import java.io.*;
import java.nio.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Export a complete processed profile; one global scale, never per-trace normalization. */
public final class DztResultWriter {
    private DztResultWriter() {}
    public static final class Result {
        public final File dzt, metadata;
        public final double unitsPerCount;
        Result(File f,File m,double scale){dzt=f;metadata=m;unitsPerCount=scale;}
    }
    public static Result save(TraceFile original,TraceFile processed,String processingJson,
                              ProcessingPipeline.Progress progress) throws IOException {
        if(original==processed||original.samples!=processed.samples||original.traces!=processed.traces)
            throw new IOException("只能保存与原始数据尺寸一致的已处理结果");
        original.verifyUnchanged();processed.verifyUnchanged();ProcessingPipeline.check();
        File folder=original.file.getAbsoluteFile().getParentFile();
        if(folder==null||!folder.isDirectory())throw new IOException("原数据目录不可用");
        long expected=original.offset+(long)processed.samples*processed.traces*2;
        if(folder.getUsableSpace()<expected+1048576)throw new IOException("保存空间不足");
        String base=original.file.getName().replaceFirst("(?i)\\.dzt$","");
        // Keep names reasonably short even if an input file already has a但是完全避免温漂这个改动太大，可能还是得想下其他办法，一时半会可能出不来。 long name.
        if(base.length()>64)base=base.substring(0,64);
        String stem=base+"_processed_"+new SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date())
            +"_"+UUID.randomUUID().toString().substring(0,8);
        File destination=new File(folder,stem+".dzt"),sidecar=new File(folder,stem+".processing.json");
        File temp=File.createTempFile(".gpr_export_",".tmp",folder),jsonTemp=null;
        boolean ownDzt=false,ownJson=false,done=false;
        try {
            jsonTemp=File.createTempFile(".gpr_export_",".json.tmp",folder);
            double[] trace=new double[processed.samples];double peak=0;
            for(int t=0;t<processed.traces;t++){
                ProcessingPipeline.check();processed.read(t,trace);
                for(double v:trace){if(!ProcessingPipeline.finite(v))throw new IOException("处理结果含非有限值，无法保存");peak=Math.max(peak,Math.abs(v));}
                if(t%32==0)progress.update((int)(40L*t/processed.traces));
            }
            final double units=peak==0?1:peak/32760.0;
            byte[] header=new byte[(int)original.offset];
            try(RandomAccessFile source=new RandomAccessFile(original.file,"r")){source.readFully(header);}
            ByteBuffer h=ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
            h.putShort(4,(short)processed.samples);h.putShort(6,(short)16);h.putShort(8,(short)32768);
            h.putFloat(26,(float)processed.rangeNs);h.putShort(52,(short)1);
            // Preserve original acquisition timing, range, position and complete extended header.
            byte[] bytes=new byte[processed.samples*2];ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            try(FileOutputStream file=new FileOutputStream(temp);BufferedOutputStream out=new BufferedOutputStream(file,65536)){
                out.write(header);
                for(int t=0;t<processed.traces;t++){
                    ProcessingPipeline.check();processed.read(t,trace);b.clear();
                    for(double value:trace){
                        // Divide by peak first: avoids overflow/underflow in value * scale.
                        long q=peak==0?0:Math.round(value/peak*32760);
                        b.putShort((short)(32768+Math.max(-32760,Math.min(32760,q))));
                    }
                    out.write(bytes);if(t%32==0)progress.update(40+(int)(55L*t/processed.traces));
                }
                out.flush();file.getFD().sync();
            }
            String metadata="{\n\"schema\":\"gpr-processed-dzt-v1\",\n\"bits\":16,\n\"zero\":32768,\n"
                +"\"unitsPerCount\":"+units+",\n\"globalPeak\":"+peak+",\n"
                +"\"decode\":\"processed = (uint16 - 32768) * unitsPerCount\",\n"
                +"\"processing\":"+processingJson+"\n}\n";
            try(FileOutputStream out=new FileOutputStream(jsonTemp)){
                out.write(metadata.getBytes("UTF-8"));out.getFD().sync();
            }
            if(temp.length()!=expected)throw new IOException("DZT写入长度不正确");
            try(TraceFile check=TraceFile.dzt(temp)){
                if(check.samples!=processed.samples||check.traces!=processed.traces||check.bits!=16||check.trailingBytes!=0)
                    throw new IOException("DZT回读验证失败");
                check.read(0,trace);check.read(check.traces-1,trace);
            }
            original.verifyUnchanged();processed.verifyUnchanged();ProcessingPipeline.check();
            // Reserve both names; never overwrite a source or existing result.
            if(!destination.createNewFile())throw new IOException("结果文件名冲突，请重试");ownDzt=true;
            if(!sidecar.createNewFile())throw new IOException("结果元数据文件名冲突，请重试");ownJson=true;
            if(!jsonTemp.renameTo(sidecar))throw new IOException("无法提交处理参数文件");
            if(!temp.renameTo(destination))throw new IOException("无法提交DZT结果文件");
            done=true;return new Result(destination,sidecar,units);
        } finally {
            temp.delete();if(jsonTemp!=null)jsonTemp.delete();
            if(!done){if(ownDzt)destination.delete();if(ownJson)sidecar.delete();}
        }
    }
}
