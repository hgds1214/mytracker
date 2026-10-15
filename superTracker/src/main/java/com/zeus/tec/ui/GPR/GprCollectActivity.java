package com.zeus.tec.ui.GPR;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.google.gson.Gson;
import com.zeus.tec.R;


import android.content.pm.ActivityInfo;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;


import com.zeus.tec.databinding.ActivityGprCollectBinding;
import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.leida.sampleTest.DataCache.SampleBean;
import com.zeus.tec.model.leida.sampleTest.Message1;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.ui.GPR.model.GprInfo;
import com.zeus.tec.ui.GPR.util.DztWriter;
import com.zeus.tec.ui.GPR.util.GprCache;
import com.zeus.tec.ui.GPR.util.SampleQueueManager;
import com.zeus.tec.ui.leida.util.DecimalFormat1;
import com.zeus.tec.ui.leida.util.IOtool;
import com.zeus.tec.ui.leida.util.fastToast;
import com.zeus.tec.util.BlackSpinnerAdapter;
import com.zeus.tec.util.SPUtil;


import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class GprCollectActivity extends AppCompatActivity implements View.OnClickListener {


    //============================
    // UI
    //============================

    ActivityGprCollectBinding binding ;
    private LinearLayout rightPanel;

    private TextView statusText;

    private GprWaveView waveView;

    private GprBScanView bscanView;

    private GprWaveStackView waveStackView;

    private TextView tv_timerecord;

    //============================
    // 数据
    //============================

    private SampleQueueManager sampleManager;

    //============================
    // Handler刷新
    //============================

    private Handler uiHandler = new Handler(Looper.getMainLooper());

    private boolean running = false;

    GprCache gprCache = GprCache.GetInstance();
    /**
     * UI刷新周期
     * 20Hz
     */
    private static final int REFRESH_TIME = 500;

    DataCache cache1 = DataCache.GetInstance();

    /// 侧边栏
    private Spinner spSampleLength;
    private Spinner spFrequency;

    private SeekBar seekInterval;
    private SeekBar seekDelay;
    private SeekBar seekGain;


    private TextView tvInterval;
    private TextView tvDelay;
    private TextView tvGain;

    private Button btnApply;

    private void initSettingView(){

        spSampleLength = findViewById(R.id.spSampleLength);

        spFrequency = findViewById(R.id.spFrequency);

        seekInterval = findViewById(R.id.seekInterval);

        seekDelay = findViewById(R.id.seekDelay);

        seekGain = findViewById(R.id.seekGain);

        tvInterval = findViewById(R.id.tvInterval);
        tvDelay = findViewById(R.id.tvDelay);
        tvGain = findViewById(R.id.tvGain);
        btnApply = findViewById(R.id.btnApply);
        initSpinner();
        initSeek();

    }
    private void  initSpinner (){
        List<String> length = Arrays.asList("512", "1024", "2048");
       // String[] length={"512", "1024", "2048"};
        BlackSpinnerAdapter adapter = new BlackSpinnerAdapter(this,length);
       // ArrayAdapter<String> adapter= new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, length);
        spSampleLength.setAdapter(adapter);
        List<String> freq = Arrays.asList("1000", "2000", "4000");
       // String[] freq={"1000", "2000", "4000"};
        BlackSpinnerAdapter adapter2 = new BlackSpinnerAdapter(this,freq);
     //   ArrayAdapter<String> adapter2= new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, freq);
        spFrequency.setAdapter(adapter2);
    }

    private void initSeek() {
        seekInterval.setMax(18);
        //seekInterval.setProgress(0);
        seekInterval.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int i, boolean b) {

                int interval = 150 + i * 50;
                tvInterval.setText(interval + " ms");
//                int value = 100 + i;
//                tvInterval.setText(value + " ms");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
        seekDelay.setMax(10);
        seekDelay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int i, boolean b) {
                tvDelay.setText(String.valueOf(i));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekGain.setMax(63);

        seekGain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int level, boolean b) {
                float db = 13.5f + level * 0.5f;
                tvGain.setText(level + "级 " + String.format("%.1fdB", db));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
        seekGain.setProgress(13);
    }
    ///

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            binding = ActivityGprCollectBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
            initView();
            initData();
            initSettingView();
            initListener();
            startRefresh();
        } catch (Exception e)  {
            ToastUtils.showLong(e.getMessage());
        }
        /*
         * 强制横屏
         */
    }

    /**
     * 隐藏状态栏
     */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController insetsController = getWindow().getInsetsController();
            if (insetsController != null) {
                insetsController.hide(WindowInsets.Type.statusBars() );
                insetsController.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
        }
    }
    private Button btnWaveStack;
    private Button btnGray;
    private Button btnAScan;
    private Button btnColor;
    private Button btnSetting;

    private Button btnSave;
    private Button btnStart;

    private Button btnSettingParams;

    private Context context ;

    private TextView tvVoltage;

    private Gson gson = new Gson();

    /**
     * 初始化控件
     */
    @SuppressLint("WrongViewCast")
    private void initView() {
        try {
            context = this;
            btnWaveStack = findViewById(R.id.btnWaveStack);
            btnGray = findViewById(R.id.btnGray);
            btnAScan = findViewById(R.id.btnAScan);
            btnColor = findViewById(R.id.btnColor);
            tvVoltage = findViewById(R.id.tvelectric);
            btnSetting = findViewById(R.id.btnSetting);
            waveStackView = findViewById(R.id.waveStackView);
            bscanView = findViewById(R.id.bscanView);
            waveView = findViewById(R.id.waveView);
            selectDisplayButton(btnWaveStack);
            switchDisplayMode(DisplayMode.WAVE_STACK);
           // btnSettingParams = findViewById(R.id.settingParamsBtn);
            btnSave = findViewById(R.id.btnSave);
            btnStart = findViewById(R.id.btnStart);
            rightPanel = findViewById(R.id.rightPanel);
            statusText = findViewById(R.id.tvStatus);
            waveView = findViewById(R.id.waveView);
            bscanView = findViewById(R.id.bscanView);
            waveStackView = findViewById(R.id.waveStackView);
            /*
             * 最多显示100道波列。
             */
            waveStackView.setMaxTraceCount(50);
            /*
             * 波形显示增益。
             */
            waveStackView.setDisplayGain(1f);
            /*
             * 波列宽度占本道间距的80%。
             */
            waveStackView.setTraceWidthRatio(0.5f);
            /*
             * 正半波红色填充，负半波不填充。
             */
            // 默认选中“波列图”
            selectDisplayButton(btnWaveStack);
            waveStackView.setFillPositive(true);
            waveStackView.setFillNegative(false);
            waveStackView.setAutoNormalize(true);
            /// 初始化 采样长度 和 采样频率 spinner 和适配器
//            Spinner sp_frequency = findViewById(R.id.spSampleLengthSet );
//            Spinner sp_startAdapter = findViewById(R.id.spFrequencySet);
//            ArrayAdapter<String> startAdapter = new ArrayAdapter<String>(this, R.layout.item_select,starArray);
//            ArrayAdapter <String> frequencyAdapter = new ArrayAdapter<String>(this, R.layout.item_select,frequencyArray);
//            sp_frequency.setAdapter(frequencyAdapter);
//            sp_startAdapter.setAdapter(startAdapter);
//            sp_frequency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
//                @Override
//                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
//                    frequency_index = position;
//                }
//
//                @Override
//                public void onNothingSelected(AdapterView<?> parent) {
//                    frequency_index =0;
//                }
//            });
//
//            sp_startAdapter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
//                @Override
//                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
//                    sampleLength_index = position;
//                }
//
//                @Override
//                public void onNothingSelected(AdapterView<?> parent) {
//                    sampleLength_index = 0;
//                }
//            });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 初始化数据
     */
    private void initData() {
        sampleManager = SampleQueueManager.getInstance();
        updateStatus("设备准备");
    }

    /**
     * 按钮事件
     */
    private void initListener() {
        //参数设置
        btnSetting.setOnClickListener(this);
        //显示设置
        //增益
//        btnGain.setOnClickListener(v -> {
//            // TODO
//            // 打开增益设置
//        });
// 保存

        btnSave.setOnClickListener(this);
        //开始采集
        btnStart.setOnClickListener(this);

        btnWaveStack.setOnClickListener(this);

        btnGray.setOnClickListener(this);

        btnAScan.setOnClickListener(this);

        btnColor.setOnClickListener(this);

        btnApply.setOnClickListener(this);

       // btnSetting.setOnClickListener(v -> toggleRightPanel());
    }
    private void saveLastInfo(GprInfo gprInfo) {
        String json = gson.toJson(gprInfo);
        SPUtil.putString("PROJECTINFO",json);
    }
/// 互斥选中
    private void selectDisplayButton(Button selectedButton) {
        btnWaveStack.setSelected(selectedButton == btnWaveStack);
        btnGray.setSelected(selectedButton == btnGray);
        btnAScan.setSelected(selectedButton == btnAScan);
        btnColor.setSelected(selectedButton == btnColor);
    }

    @Override
    public void onClick(View view) {
        FeedbackUtil.getInstance().doFeedback();
        switch (view.getId()){
            case R.id.btnSetting:{
                showRightPanel();
                break;
            }
            case R.id.btnApply:{
                try {
                    int sampleLength = Integer.parseInt(spSampleLength.getSelectedItem().toString());
                    int frequency = Integer.parseInt(spFrequency.getSelectedItem().toString());
                    float interval = 150 + seekInterval.getProgress() * 50;
                    int delay = seekDelay.getProgress();
                    int gainLevel = seekGain.getProgress();
                    float gainDb = 13.5f+ gainLevel*0.5f;
                    Message1 message = new Message1();
                    byte[] data = message.SettingOrder(cache1.send.code, sampleLength, 32, delay,
                            gainLevel,frequency, interval, 30f);
                    cache1.SettingStatus = new DataCache.SettingStatusBean();
                    cache1.SettingStatus.SettingStatus = -1;
                    Thread th = new Thread(() -> {
                        try {
                            cache1.send.Send(data);
                        } catch (Exception exception) {
                            exception.printStackTrace();
                        }
                    });
                    th.start();
                    Thread.sleep(1000);
                    if (cache1.SettingStatus != null) {
                        if (cache1.SettingStatus.SettingStatus == 1) {
                            cache1.sampleintervel = interval;
                            // fastToast.showToast("配置成功");
                            //gprCache.gprInfo.projectId = project;
                            gprCache.gprInfo.sampleLength = sampleLength;
                            gprCache.gprInfo.frequency =frequency;
                            gprCache.gprInfo.Amp1 = gainLevel;
                            gprCache.gprInfo.Delay1 = delay;
                            //  gprCache.gprInfo.overlaynumbe =overLayNumber;
                            //  gprCache.gprInfo.drillPipeLength = drillPipeLength;
                            gprCache.gprInfo.timeSpace = interval;
                            String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "GprData";
                            if (!FileUtils.createOrExistsDir(rootPath)) {
                                LogUtils.e("创建文件失败：" + rootPath);
                                ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                            }
                            String projectPath = rootPath +File.separator+gprCache.gprInfo.projectId;
                            gprCache.projectPath = projectPath;
                            if (!FileUtils.createOrExistsDir(projectPath)) {
                                LogUtils.e("创建文件失败：" + projectPath);
                                ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                            }
                            String projectInfoPath = projectPath+File.separator+"projectInfo.json";
                            if (!IOtool.isFileExists(projectInfoPath)){
                                IOtool.createFileIfNotExists(projectInfoPath);
                            }
                            else {
                                File file = new File(projectInfoPath);
                                file.delete();
                                IOtool.createFileIfNotExists(projectInfoPath);
                                String jsonGprProjectInfo = gson.toJson(gprCache.gprInfo);
                                IOtool.saveText( projectInfoPath,jsonGprProjectInfo);

                                saveLastInfo(gprCache.gprInfo);
                                // startActivity(new Intent(GprProjectActivity.this, GprCollectActivity.class));
                            }
                        } else if (cache1.SettingStatus.SettingStatus == 0) {
                            fastToast.showToast("配置失败请重试");
                        } else {
                            fastToast.showToast("配置命令发送失败1，请重试");
                        }
                    } else {
                        fastToast.showToast("配置命令发送失败2，请重试！");
                    }
                    cache1.SettingStatus = null;
                    Toast.makeText(this, "参数设置完成", Toast.LENGTH_SHORT).show();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                break;
            }
            case R.id.btnColor:{
                selectDisplayButton(btnColor);
                switchDisplayMode(DisplayMode.COLOR_BSCAN);
                break;
            }
            case R.id.btnAScan:{
                selectDisplayButton(btnAScan);
                switchDisplayMode(DisplayMode.SINGLE_WAVE);
                break;
            }
            case R.id.btnGray:{
                selectDisplayButton(btnGray);
                switchDisplayMode(DisplayMode.GRAY_BSCAN);
                break;
            }
            case R.id.btnSave:{
                saveData();
                break;
            }
            case R.id.btnStart:{
                if (!running) {
                    startCollect();
                } else {
                    stopCollect();
                }
                break;
            }
            case R.id.btnWaveStack:{
                selectDisplayButton(btnWaveStack);
                switchDisplayMode(DisplayMode.WAVE_STACK);
                break;
            }
        }
    }

    private enum DisplayMode {
        WAVE_STACK,
        GRAY_BSCAN,
        SINGLE_WAVE,
        COLOR_BSCAN
    }
/// 显示模式切换：
    private void switchDisplayMode(DisplayMode mode) {
        waveStackView.setVisibility(
                mode == DisplayMode.WAVE_STACK
                        ? View.VISIBLE
                        : View.GONE
        );

        bscanView.setVisibility(
                mode == DisplayMode.GRAY_BSCAN
                        || mode == DisplayMode.COLOR_BSCAN
                        ? View.VISIBLE
                        : View.GONE
        );

        waveView.setVisibility(
                mode == DisplayMode.SINGLE_WAVE
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    /**
     * 开始采集
     */
    private void startCollect() {

        running = true;
        btnStart.setText("⏸️ 停止");
        updateStatus("正在采集");
        /*
         * 启动UDP
         *
         * 这里调用你的UDP类
         *
         * UdpReceiver.start()
         *
         */
        try {
            start_test_click();
        } catch (Exception exception) {
            ToastUtils.showLong(exception.getMessage());
        }
    }

    public void start_test_click() throws IOException, InterruptedException {
        FeedbackUtil.getInstance().doFeedback();
        Message1 message = new Message1();
        byte[] data2 = message.GetDeviceStatus(cache1.send.code);
        cache1.DeviceStatus = new DataCache.StatusBean();
        cache1.DeviceStatus.WorkStatus = -1;
        Thread th2 = new Thread(() -> {
            try {
                cache1.send.Send(data2);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        th2.start();
        Thread.sleep(3000);
        if (cache1.DeviceStatus != null) {
            if (cache1.DeviceStatus.WorkStatus == 0) {
                if (cache1.send.code == 0x00) {
                    cache1.send.code = 0x01;
                } else {
                    cache1.send.code = 0x00;
                }
                message = new Message1();
                byte[] data1 = message.StartWorkOrder(cache1.send.code);
                cache1.DeviceStatus = new DataCache.StatusBean();
                cache1.DeviceStatus.WorkStatus = -1;
                Thread th3 = new Thread(() -> {
                    try {
                        cache1.send.Send(data1);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                });
                th3.start();
                Thread.sleep(1000);
                if (cache1.DeviceStatus != null) {
                    if (cache1.DeviceStatus.WorkStatus > 0) {
                        // CreateSampleExcuteThread();
                        fastToast.showToast("启动采集成功");
                    } else if (cache1.DeviceStatus.WorkStatus == 0) {
                        fastToast.showToast("启动采集失败");
                    } else {
                        fastToast.showToast("启动采集命令发送失败");
                    }
                } else {
                    fastToast.showToast("启动采集命令发送失败");
                }
            } else if (cache1.DeviceStatus.WorkStatus == 1) {
                fastToast.showToast("设备正在工作,中无法请求");
            } else if (cache1.DeviceStatus.WorkStatus == -1) {
                fastToast.showToast("启动采集失败");
            }
        } else {
            fastToast.showToast("启动采集命令发送失败");
        }
    }

    /**
     * 停止采集
     */
    private void stopCollect() {
        try {
            running = false;
            btnStart.setText("▶️ 开始");
            updateStatus("采集停止");
            /*
             *
             * UdpReceiver.stop()
             *
             */
            Stop_Click();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void Stop_Click() throws IOException, InterruptedException {
        FeedbackUtil.getInstance().doFeedback();
        cache1.sendcode = 2;
        if (cache1.send.code == 0x00) {
            cache1.send.code = 0x01;
        } else {
            cache1.send.code = 0x00;
        }
        Message1 message = new Message1();
        byte[] data = message.StopWorkOrder(cache1.send.code);
        cache1.DeviceStatus = new DataCache.StatusBean();
        cache1.DeviceStatus.WorkStatus = -1;
        Thread th2 = new Thread(() -> {
            try {
                cache1.send.Send(data);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        th2.start();
    }

    /**
     * UI刷新线程
     * <p>
     * UDP线程
     * |
     * Queue
     * |
     * UI 20Hz
     */
    private void startRefresh(){
        uiHandler.post(refreshTask);
    }
    private Runnable refreshTask = new Runnable() {

        @Override
        public void run() {
            if (running) {
                updateDisplay();
            }
            uiHandler.postDelayed(this, REFRESH_TIME);
        }
    };
    private ArrayList<SampleBean> collectBuffer = new ArrayList<>();

    private void updateDisplay() {
        List<SampleBean> beans = sampleManager.pollSamples();
        if (beans == null || beans.isEmpty()) {
            return;
        }
        SampleBean latestBean = null;
        for (SampleBean bean : beans) {
            if (bean == null
                    || bean.Sample == null
                    || bean.Sample.length == 0) {
                continue;
            }
            latestBean = bean;
            /*
             * 灰度B扫，每一道都必须加入。
             */
            bscanView.addTrace(bean.Sample);
            collectBuffer.add(bean);
            /*
             * 波列B扫，每一道也必须加入。
             */
            waveStackView.addTrace(bean.Sample);
        }

        /*
         * 单道A扫只显示最新一道。
         */
        if (latestBean != null) {
            waveView.updateWave(latestBean.Sample);
           // updateStatus("采集中  道数：" + sampleManager.getTotalCount());
            runOnUiThread(() -> {
                binding.tvTrace.setText("道数: "+sampleManager.getTotalCount());
            });
        }
    }


    /**
     * 显示右侧面板
     */
    private void showRightPanel() {
        if (rightPanel.getVisibility() != View.VISIBLE) {
            rightPanel.setVisibility(View.VISIBLE);
        } else {
            rightPanel.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startUdpLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopUdpLoop();
    }



    private void startUdpLoop() {
        stopUdpLoop();  // 防止重复启动
        scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            try {
                ShowDeviceStatus(statusText,tvVoltage,binding.tvGyro);
            } catch (Exception e) {
                ToastUtils.showLong(e.getMessage());
            }
        }, 0, 4, TimeUnit.SECONDS);
    }

    private void stopUdpLoop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }

    }
    private ScheduledExecutorService scheduler;
    public void ShowDeviceStatus(TextView device_status, TextView device_voltage, TextView device_gyro) throws IOException, InterruptedException {

        // TimeSpan ts = DateTime.UtcNow - new DateTime(1970, 1, 1, 0, 0, 0, 0);
        try {
            System.currentTimeMillis();
            long current_time = System.currentTimeMillis();
            if (current_time - cache1.LastTime > 5000) {
                Message1 message = new Message1();
                byte[] data = message.GetDeviceStatus(cache1.send.code);
                cache1.DeviceStatus = new DataCache.StatusBean();
                cache1.DeviceStatus.Time = 0;
                cache1.send.Send(data);
                Thread.sleep(1000);
                if (cache1.DeviceStatus != null) {
                    long LastTime = cache1.DeviceStatus.Time;
                    int workmode = cache1.DeviceStatus.WorkStatus;
                    float electric = cache1.DeviceStatus.Electricity;
                    float gyro = cache1.DeviceStatus.GYRO;
                    cache1.LastTime = LastTime;
                    if ((current_time - cache1.LastTime) > 5000) {
                        ((Activity) context).runOnUiThread(() -> device_status.setText("未连接"));
                    } else {
                        if (workmode == 0) {
                            ((Activity) context).runOnUiThread(() -> device_status.setText("空闲"));

                        } else if (workmode == 1) {
                            ((Activity) context).runOnUiThread(() -> device_status.setText("定时采样中"));

                        } else if (workmode == 2) {
                            ((Activity) context).runOnUiThread(() -> device_status.setText("触发采样中"));
                        } else {
                            ((Activity) context).runOnUiThread(() -> device_status.setText("未知"));
                        }

                        ((Activity) context).runOnUiThread(() -> {
                            device_voltage.setText("当前电量:"+DecimalFormat1.getdecimalFormat(electric, 1)+"V");
                            device_gyro.setText("陀螺值:"+DecimalFormat1.getdecimalFormat(gyro, 2));

                        });
                    }
                } else {
                    ((Activity) context).runOnUiThread(() -> {
                        device_status.setText("未连接");
                        device_voltage.setText("");
                    });
                }
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    /**
     * 保存数据
     */
    private void saveData() {
        updateStatus("保存数据...");
        String dataPath = gprCache.projectPath +File.separator+gprCache.gprInfo.projectId+".dzt";
        /*
         *
         * DataWriter.save()
         *
         */
        saveDzt(dataPath);
    }

    private void saveDzt(String dataPath) {
        File file = new File(dataPath);
        try {
            DztWriter.save(this, file, collectBuffer, gprCache.gprInfo.sampleLength, gprCache.gprInfo.frequency, "gpr_template.dzt");
            updateStatus("保存成功:" + file.getAbsolutePath());
            collectBuffer.clear();
            sampleManager.traceCount =0;
        } catch (Exception e) {
            //e.printStackTrace();
            updateStatus(e.getMessage());
        }
    }


    /**
     * 状态显示
     */
    private void updateStatus(String msg) {
        runOnUiThread(() -> {
            statusText.setText(msg);
        });
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        running = false;
        uiHandler.removeCallbacks(refreshTask);
        /*
         *
         * UDP释放
         *
         *
         */
        cache1.CloseReceiveThread();
        cache1.CloseSendSocket();

    }


}
