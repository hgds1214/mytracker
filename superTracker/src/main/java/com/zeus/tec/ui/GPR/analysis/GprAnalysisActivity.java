package com.zeus.tec.ui.GPR.analysis;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Self-contained native Android analysis page. minSdk21, Java8. */
public final class GprAnalysisActivity extends Activity {
    private static final int BG=0xff0b1219,PANEL=0xff14212c,TEXT=0xffe7eff5,MUTED=0xff91a8b9,ACCENT=0xff35d5be;
    private final ExecutorService io=Executors.newSingleThreadExecutor(),render=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final AtomicInteger renderVersion=new AtomicInteger();
    private final ProcessingPipeline.Params params=new ProcessingPipeline.Params();
    private final CheckBox[] enabled=new CheckBox[4];
    private final TextView[] details=new TextView[4];
    private final List<View> parameterControls=new ArrayList<>();
    private TraceFile raw,processed;
    private File session;
    private GrayRadarView radar;
    private TextView meta,status,viewLabel;
    private ProgressBar progress;
    private Button apply,cancel,toggle,save;
    private ProcessingPipeline.Params completedParams;
    private volatile boolean saving;
    private SeekBar position;
    private boolean busy,showProcessed,normalizing,dirty,stopRequested;
    private double contrast=1;
    private Future<?> processing,renderTask;
    private Runnable pendingRender;
    private boolean alive(){return !isFinishing()&&!isDestroyed();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable surface(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private Button button(String s,boolean accent){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setTextColor(accent?BG:TEXT);
        b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(12),0,dp(12),0);b.setBackground(surface(accent?ACCENT:0xff243746));return b;}
    private void addButton(LinearLayout l,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(40));p.setMargins(dp(4),0,dp(4),0);l.addView(b,p);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(state!=null){params.bandpass=state.getBoolean("bp",true);params.dewow=state.getBoolean("dw",true);
            params.background=state.getBoolean("bg",true);params.gain=state.getBoolean("gn",true);
            params.lowMHz=state.getDouble("lo",80);params.highMHz=state.getDouble("hi",160);params.order=state.getInt("order",4);
            params.windowNs=state.getDouble("window",5);params.backgroundTraces=state.getInt("traces",501);
            params.gainPerNs=state.getDouble("slope",.05);params.matlabDewow=state.getBoolean("compat",true);}
        build();String path=getIntent().getStringExtra("filePath");
        if(path==null||path.isEmpty()){error("未收到DZT文件路径");return;}
        setBusy(true);status.setText("正在检查DZT文件头…");
        io.execute(()->{
            TraceFile opened=null;
            try{
                session=new File(getCacheDir(),"gpr_analysis_"+UUID.randomUUID());
                if(!session.mkdirs())throw new IOException("无法创建处理缓存目录");
                opened=TraceFile.dzt(new File(path));final TraceFile f=opened;
                main.post(()->{if(!alive()){close(f);return;}raw=f;radar.bind(f);setBusy(false);
                    String project=getIntent().getStringExtra("projectName");
                    meta.setText((project==null?"":project+" / ")+f.file.getName()+String.format(Locale.CHINA,
                        "   ·   %,d道 / %d点 / %d bit   ·   %.2f ns   ·   Δt %.4f ns",f.traces,f.samples,f.bits,f.rangeNs,f.dtNs()));
                    status.setText(f.trailingBytes>0?"警告：末尾 "+f.trailingBytes+" 字节不足完整道，已忽略":"已打开原始数据；请确认参数后运行处理");
                    updateSummaries();refresh();});
            }catch(Exception e){close(opened);main.post(()->{if(alive()){setBusy(false);error(e.getMessage());}});}
        });
    }
        private void build(){
        LinearLayout root=column();root.setPadding(dp(16),dp(10),dp(16),dp(10));root.setBackgroundColor(BG);setContentView(root);
        LinearLayout top=row();Button back=button("‹ 返回",false);addButton(top,back);back.setOnClickListener(v->finish());
        TextView title=text("雷达数据分析",22,TEXT);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.setMargins(dp(14),0,0,0);top.addView(title,tp);
        toggle=button("查看处理结果",false);addButton(top,toggle);toggle.setEnabled(false);toggle.setOnClickListener(v->{showProcessed=!showProcessed;refresh();});root.addView(top);
        meta=text("DZT / 单通道分析工作区",11,MUTED);meta.setPadding(dp(4),dp(9),0,dp(10));root.addView(meta);
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=new LinearLayout(this);body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout chart=column();chart.setBackground(surface(PANEL));chart.setPadding(dp(8),dp(6),dp(8),dp(6));
        body.addView(chart,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout chartTools=row();viewLabel=text("原始数据 · 灰度",12,ACCENT);chartTools.addView(viewLabel,new LinearLayout.LayoutParams(0,-2,1));
        Button minus=button("−",false),plus=button("＋",false),fit=button("全览",false);addButton(chartTools,minus);addButton(chartTools,plus);addButton(chartTools,fit);
        minus.setOnClickListener(v->radar.zoom(.5f));plus.setOnClickListener(v->radar.zoom(2));fit.setOnClickListener(v->{if(raw!=null)radar.setWindow(0,raw.traces,true);});chart.addView(chartTools);
        radar=new GrayRadarView(this);chart.addView(radar,new LinearLayout.LayoutParams(-1,0,1));radar.setListener((s,n)->scheduleRender());
        position=new SeekBar(this);position.setMax(10000);chart.addView(position,new LinearLayout.LayoutParams(-1,dp(26)));
        position.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
        public void onProgressChanged(SeekBar b,int p,boolean user){if(user&&raw!=null)radar.setWindow((int)((long)(raw.traces-radar.count())*p/10000),radar.count(),true);}});
        TextView hint=text("拖动平移 · 双指缩放 · 点击选道 · 全览时抽道，放大查看细节",10,MUTED);chart.addView(hint);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout.LayoutParams sp=landscape?new LinearLayout.LayoutParams(dp(264),-1):new LinearLayout.LayoutParams(-1,dp(224));
        sp.setMargins(landscape?dp(12):0,landscape?0:dp(8),0,0);body.addView(scroll,sp);
        LinearLayout side=column();side.setPadding(dp(12),dp(12),dp(12),dp(12));side.setBackground(surface(PANEL));scroll.addView(side);
        side.addView(text("处理流程",17,TEXT));TextView intro=text("按顺序执行 · 每次从原始数据重新计算",10,MUTED);intro.setPadding(0,dp(4),0,dp(12));side.addView(intro);
        String[] names={"01  带通滤波","02  Dewow 去低频漂移","03  滑动背景去除","04  线性时间增益"};
        boolean[] flags={params.bandpass,params.dewow,params.background,params.gain};
        for(int i=0;i<4;i++){
            final int index=i;LinearLayout card=column();card.setPadding(dp(8),dp(4),dp(8),dp(9));card.setBackground(surface(0xff1d2d3a));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,0,0,dp(8));side.addView(card,cp);
            LinearLayout line=row();CheckBox cb=new CheckBox(this);enabled[i]=cb;cb.setButtonTintList(ColorStateList.valueOf(ACCENT));cb.setText(names[i]);cb.setTextSize(12);cb.setTextColor(TEXT);cb.setChecked(flags[i]);
            line.addView(cb,new LinearLayout.LayoutParams(0,-2,1));Button settings=button("设置",false);settings.setTextSize(10);line.addView(settings,new LinearLayout.LayoutParams(dp(54),dp(34)));card.addView(line);
            details[i]=text("",10,MUTED);details[i].setPadding(dp(6),0,0,0);card.addView(details[i]);
            parameterControls.add(cb);parameterControls.add(settings);settings.setOnClickListener(v->configure(index));
            cb.setOnCheckedChangeListener((b,on)->{if(index==0)params.bandpass=on;else if(index==1)params.dewow=on;else if(index==2)params.background=on;else params.gain=on;markDirty();});
        }
        side.addView(text("显示设置",13,TEXT));CheckBox norm=new CheckBox(this);norm.setText("逐道归一化（仅显示）");norm.setTextSize(11);norm.setTextColor(TEXT);norm.setButtonTintList(ColorStateList.valueOf(ACCENT));side.addView(norm);
        norm.setOnCheckedChangeListener((b,on)->{normalizing=on;scheduleRender();});
        side.addView(text("对比度  0.25× — 4×",10,MUTED));SeekBar contrastBar=new SeekBar(this);contrastBar.setMax(100);contrastBar.setProgress(50);side.addView(contrastBar);
        contrastBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean user){contrast=Math.pow(4,(p-50)/50.0);if(user)scheduleRender();}});
        LinearLayout footer=row();footer.setPadding(0,dp(10),0,0);status=text("正在准备…",11,MUTED);footer.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        cancel=button("取消",false);addButton(footer,cancel);cancel.setVisibility(View.GONE);cancel.setOnClickListener(v->{stopRequested=true;cancel.setEnabled(false);status.setText(saving?"正在取消保存…":"正在取消，保留上次结果…");if(processing!=null)processing.cancel(true);});
        save=button("保存 DZT",false);addButton(footer,save);save.setEnabled(false);save.setOnClickListener(v->saveDzt());
        apply=button("运行处理",true);addButton(footer,apply);apply.setOnClickListener(v->runProcessing());root.addView(footer);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);root.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));updateSummaries();
    }
    private void markDirty(){dirty=true;updateSummaries();if(processed!=null)status.setText("参数已更改，重新运行后生效；当前保留上次结果");}
    private void updateSummaries(){
        details[0].setText(String.format(Locale.CHINA,"%.2f–%.2f MHz · %d阶 · 双向零相位",params.lowMHz,params.highMHz,params.order));
        details[1].setText(String.format(Locale.CHINA,"%.2f ns · %s",params.windowNs,params.matlabDewow?"MATLAB逐点更新":"原始道滑动均值"));
        details[2].setText(params.backgroundTraces+"道窗口 · 两端截断 · 使用相邻道");
        details[3].setText(String.format(Locale.CHINA,"G(t) = 1 + %.4f × t(ns)",params.gainPerNs));
    }
    private EditText field(LinearLayout form,String label,String value,boolean integer){
        TextView t=text(label,12,0xff324555);t.setPadding(0,dp(9),0,0);form.addView(t);EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setTextColor(0xff132738);
        e.setTextSize(16);e.setInputType(InputType.TYPE_CLASS_NUMBER|(integer?0:InputType.TYPE_NUMBER_FLAG_DECIMAL));form.addView(e);return e;
    }
    private void configure(int which){
        if(raw==null||busy)return;LinearLayout form=column();form.setPadding(dp(22),dp(6),dp(22),dp(10));
        EditText a=null,b=null,c=null;CheckBox compat=null;String explanation;
        if(which==0){a=field(form,"下限频率 MHz",String.valueOf(params.lowMHz),false);b=field(form,"上限频率 MHz",String.valueOf(params.highMHz),false);c=field(form,"Butterworth 原型阶数 1～6",String.valueOf(params.order),true);
            explanation=String.format(Locale.CHINA,"Nyquist = %.3f MHz，截止频率须低于此值。带通单向阶数为原型阶数的2倍，再前后向滤波。",500/raw.dtNs());}
        else if(which==1){a=field(form,"时间滑窗 ns",String.valueOf(params.windowNs),false);compat=new CheckBox(this);compat.setTextColor(0xff324555);compat.setTextSize(12);compat.setText("兼容 MATLAB 逐点更新");compat.setChecked(params.matlabDewow);form.addView(compat);
            explanation="窗口按 Δt 换算为至少3点的奇数，两端截断。兼容模式复现上传脚本的原位更新；关闭后使用原始道计算滑动均值。";}
        else if(which==2){a=field(form,"背景窗口 道数",String.valueOf(params.backgroundTraces),true);explanation="按相同时间采样点，减去相邻道均值；偶数窗口自动增为奇数，两端截断。窗口1会将数据归零，请谨慎选择。";}
        else {a=field(form,"每 ns 增益系数 /ns",String.valueOf(params.gainPerNs),false);explanation=String.format(Locale.CHINA,"G(t)=1+k×t。末端增益当前为 %.2f 倍。逐道归一化会影响对增益效果的判断。",1+params.gainPerNs*raw.rangeNs);}
        TextView note=text(explanation,12,0xff576c7b);note.setPadding(0,dp(10),0,0);form.addView(note);
        final EditText fa=a,fb=b,fc=c;final CheckBox check=compat;
        String[] titles={"带通滤波","Dewow 参数","滑动背景均值","线性时间增益"};
        ScrollView formScroll=new ScrollView(this);formScroll.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(titles[which]).setView(formScroll).setNegativeButton("取消",null).setPositiveButton("保存参数",null).create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{
            try{ProcessingPipeline.Params next=params.copy();
                if(which==0){next.lowMHz=Double.parseDouble(fa.getText().toString());next.highMHz=Double.parseDouble(fb.getText().toString());next.order=Integer.parseInt(fc.getText().toString());
                    new RadarAlgorithms.Bandpass(raw.dtNs(),next.lowMHz,next.highMHz,next.order);if(raw.samples<=6*next.order)throw new IllegalArgumentException("采样点数不足");
                    params.lowMHz=next.lowMHz;params.highMHz=next.highMHz;params.order=next.order;}
                else if(which==1){double n=Double.parseDouble(fa.getText().toString());if(!ProcessingPipeline.finite(n)||n<=0||n>2*raw.rangeNs)throw new IllegalArgumentException("窗口须大于0，且不超过时间窗的2倍");params.windowNs=n;params.matlabDewow=check.isChecked();}
                else if(which==2){int n=Integer.parseInt(fa.getText().toString());if(n<1||n>100001)throw new IllegalArgumentException("请输入1～100001道");params.backgroundTraces=n;}
                else {double n=Double.parseDouble(fa.getText().toString());if(!ProcessingPipeline.finite(n)||n<0||n>100)throw new IllegalArgumentException("请输入0～100 /ns");params.gainPerNs=n;}
                markDirty();dialog.dismiss();
            }catch(Exception e){fa.setError(e.getMessage()==null?"请输入有效参数":e.getMessage());}
        }));dialog.show();
    }
    private void setBusy(boolean on){busy=on;apply.setEnabled(!on&&raw!=null);save.setEnabled(!on&&processed!=null);for(View v:parameterControls)v.setEnabled(!on&&raw!=null);
        cancel.setVisibility(on&&raw!=null?View.VISIBLE:View.GONE);cancel.setEnabled(true);progress.setVisibility(on?View.VISIBLE:View.GONE);}
    private void runProcessing(){
        if(busy||raw==null)return;ProcessingPipeline.Params snapshot=params.copy();
        try{snapshot.validate(raw);}catch(Exception e){error(e.getMessage());return;}
        setBusy(true);stopRequested=false;progress.setIndeterminate(false);progress.setProgress(0);status.setText("正在处理完整数据…");
        // execute wrapper always runs its finally, even if the Future is cancelled before task starts.
        FutureTask<Void> task=new FutureTask<>(()->{
            TraceFile result=ProcessingPipeline.process(raw,snapshot,session,p->main.post(()->{if(alive()&&!stopRequested){progress.setProgress(p);status.setText("完整数据处理 "+p+"%");}}));
            main.post(()->{if(!alive()||stopRequested){closeDelete(result);return;}TraceFile old=processed;processed=result;showProcessed=true;dirty=false;completedParams=snapshot.copy();
                closeDelete(old);toggle.setEnabled(true);status.setText("处理完成 · 点击保存 DZT 导出结果");refresh();});return null;});
        processing=task;
        io.execute(()->{try{task.run();task.get();}
            catch(CancellationException e){main.post(()->{if(alive())status.setText("已取消；保留原始数据和上次结果");});}
            catch(Exception e){Throwable cause=e.getCause()==null?e:e.getCause();main.post(()->{if(alive())error(cause.getMessage());});}
            finally{main.post(()->{if(alive())setBusy(false);});}});
    }
    private String completedMetadata() throws org.json.JSONException {
        ProcessingPipeline.Params p=completedParams;
        if(p==null)throw new IllegalStateException("没有可保存的处理结果");
        org.json.JSONObject j=new org.json.JSONObject();
        j.put("sourceFile",raw.file.getName());j.put("samples",raw.samples);j.put("traces",raw.traces);
        j.put("rangeNs",raw.rangeNs);j.put("dtNs",raw.dtNs());
        j.put("bandpassEnabled",p.bandpass);j.put("lowMHz",p.lowMHz);j.put("highMHz",p.highMHz);j.put("order",p.order);
        j.put("dewowEnabled",p.dewow);j.put("dewowWindowNs",p.windowNs);j.put("matlabDewow",p.matlabDewow);
        j.put("backgroundEnabled",p.background);j.put("backgroundTraces",p.backgroundTraces);
        j.put("gainEnabled",p.gain);j.put("gainPerNs",p.gainPerNs);
        j.put("displayNormalizationApplied",false);return j.toString();
    }
    private void saveDzt(){
        if(busy||processed==null)return;
        final String metadata;
        try{metadata=completedMetadata();}catch(Exception e){error(e.getMessage());return;}
        if(dirty){new AlertDialog.Builder(this).setTitle("保存上次已完成的结果？")
            .setMessage("参数已修改但尚未重新运行。本次保存上次运行的结果及当时参数。")
            .setNegativeButton("取消",null).setPositiveButton("保存已有结果",(d,w)->exportDzt(metadata)).show();}
        else exportDzt(metadata);
    }
    private void exportDzt(String metadata){
        if(busy||processed==null)return;
        final TraceFile result=processed;saving=true;setBusy(true);stopRequested=false;
        progress.setIndeterminate(false);progress.setProgress(0);status.setText("正在保存完整处理结果…");
        final java.util.concurrent.atomic.AtomicReference<DztResultWriter.Result> committed=new java.util.concurrent.atomic.AtomicReference<>();
        FutureTask<Void> task=new FutureTask<>(()->{
            DztResultWriter.Result saved=DztResultWriter.save(raw,result,metadata,p->main.post(()->{
                if(alive()&&!stopRequested){progress.setProgress(p);status.setText("保存 DZT "+p+"%");}}));
            committed.set(saved);return null;
        });
        processing=task;
        io.execute(()->{try{task.run();task.get();}
            catch(CancellationException e){main.post(()->{if(alive()&&committed.get()==null)status.setText("保存已取消，未生成结果文件");});}
            catch(Exception e){Throwable cause=e.getCause()==null?e:e.getCause();main.post(()->{if(alive())error(cause.getMessage());});}
            finally{main.post(()->{if(alive()){
                saving=false;setBusy(false);DztResultWriter.Result saved=committed.get();
                if(saved!=null){status.setText("已保存："+saved.dzt.getName());
                    new AlertDialog.Builder(this).setTitle("DZT已保存")
                        .setMessage(saved.dzt.getAbsolutePath()+"\n\n已保存完整测线，与原始数据位于同一目录；处理参数及振幅换算系数保存在同名 processing.json。")
                        .setPositiveButton("确定",null).show();}
            }});}});
    }
    private void refresh(){
        toggle.setText(showProcessed?"查看原始数据":"查看处理结果");viewLabel.setText((showProcessed?"处理结果":"原始数据")+" · 灰度"+(dirty&&showProcessed?" · 参数待更新":""));scheduleRender();
    }
    private void scheduleRender(){
        if(raw==null)return;int version=renderVersion.incrementAndGet();if(pendingRender!=null)main.removeCallbacks(pendingRender);if(renderTask!=null)renderTask.cancel(true);
        pendingRender=()->{
            final TraceFile source=showProcessed&&processed!=null?processed:raw;final int first=radar.first(),count=radar.count();
            final double displayContrast=contrast;final boolean normalize=normalizing;
            position.setProgress(raw.traces==count?0:(int)(10000L*first/(raw.traces-count)));
            int width=Math.max(256,radar.getWidth()),height=Math.max(256,radar.getHeight());
            renderTask=render.submit(()->{
                try{android.graphics.Bitmap bitmap=GrayRenderer.render(source,first,count,width,height,displayContrast,normalize);
                    main.post(()->{if(alive()&&version==renderVersion.get())radar.showBitmap(bitmap,first,count);else bitmap.recycle();});}
                catch(CancellationException ignored){}
                catch(Exception e){main.post(()->{if(alive()&&version==renderVersion.get())radar.message("显示失败："+e.getMessage());});}
            });
        };main.postDelayed(pendingRender,70);
    }
    private void error(String message){status.setText("操作未完成");radar.message(raw==null?"无法打开DZT文件":"");new AlertDialog.Builder(this).setTitle("请检查数据或参数").setMessage(message==null?"未知错误":message).setPositiveButton("确定",null).show();}
    private static void close(TraceFile f){if(f!=null)try{f.close();}catch(IOException ignored){}}
    private static void closeDelete(TraceFile f){if(f!=null){close(f);f.file.delete();}}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("bp",params.bandpass);b.putBoolean("dw",params.dewow);b.putBoolean("bg",params.background);b.putBoolean("gn",params.gain);
        b.putDouble("lo",params.lowMHz);b.putDouble("hi",params.highMHz);b.putInt("order",params.order);b.putDouble("window",params.windowNs);b.putInt("traces",params.backgroundTraces);b.putDouble("slope",params.gainPerNs);b.putBoolean("compat",params.matlabDewow);}
    @Override protected void onDestroy(){
        if(processing!=null)processing.cancel(true);if(renderTask!=null)renderTask.cancel(true);renderVersion.incrementAndGet();
        if(pendingRender!=null)main.removeCallbacks(pendingRender);render.shutdownNow();
        io.execute(()->{close(raw);closeDelete(processed);if(session!=null){File[] files=session.listFiles();if(files!=null)for(File f:files)f.delete();session.delete();}});io.shutdown();super.onDestroy();
    }
}
