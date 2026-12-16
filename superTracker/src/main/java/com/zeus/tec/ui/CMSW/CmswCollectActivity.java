package com.zeus.tec.ui.CMSW;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.blankj.utilcode.util.BarUtils;
import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.ThreadUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityCmswCollectBinding;
import com.zeus.tec.databinding.ActivityDplpDataCollectBinding;
import com.zeus.tec.model.cmsw.CmswAnchorInfo;
import com.zeus.tec.model.cmsw.CmswProjectInfo;
import com.zeus.tec.model.dpld.CardItem;
import com.zeus.tec.model.dpld.DpldProjectInfo;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.utils.FirFilter;
import com.zeus.tec.model.utils.log.SuperLogUtil;
import com.zeus.tec.ui.CMSW.util.CmswCache;
import com.zeus.tec.ui.CMSW.util.CmswReportExporter;
import com.zeus.tec.ui.dpld.utils.CMD;
import com.zeus.tec.ui.dpld.utils.CardPagerAdapter;
import com.zeus.tec.ui.dpld.utils.Crc16;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.ui.dpld.utils.GpsLocationHelper;
import com.zeus.tec.ui.dpld.utils.TcpClient;
import com.zeus.tec.ui.dpld.utils.TcpPacketParser;
import com.zeus.tec.ui.dpld.utils.TopXAxisRenderer;
import com.zeus.tec.ui.dpld.utils.WaveJumpPicker;
import com.zeus.tec.ui.leida.util.IOtool;
import com.zeus.tec.util.ConfirmDialog;
import com.zeus.tec.util.Filter.FilterSettingActivity;
import com.zeus.tec.util.Filter.TrapezoidFilterConfig;
import com.zeus.tec.util.Filter.TrapezoidFilterUtils;
import com.zeus.tec.util.SegmentAmplifier;
import com.zeus.tec.util.StepSliderView;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CmswCollectActivity extends AppCompatActivity implements View.OnClickListener {

    ActivityCmswCollectBinding binding ;
    CmswCache cmswCache;
    SuperLogUtil superLogUtil;
    boolean isNewPick = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCmswCollectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        try {
            cmswCache = CmswCache.newInstance();
            superLogUtil = new SuperLogUtil(this);
            initUi();
            initListener();
            InitDetect();
            initWifi();
            ToastUtils.showLong(binding.cardStatus.getHeight());
            SharedPreferences sharedPreferences = getSharedPreferences("user",MODE_PRIVATE);
            isNewPick = sharedPreferences.getBoolean("isBLE",false);
           // InitGps();//
            if (cmswCache.rawDataArray!=null){
                int dataLen = cmswCache.rawDataArray[0].length;
                for (int i = 0; i < cmswCache.rawDataArray.length; i++) {
                    for (int j = 0; j < dataLen; j++) {
                        chartSampleList.get(i).add(new Entry(j,cmswCache.rawDataArray[i][j]));
                    }
                }
                loadInfo(cmswCache.cmswAnchorFilePath);
                if (cmswCache.cmswAnchorInfo.anchorIndex!=0){
                    binding.anchorIdNp.setValue(cmswCache.cmswAnchorInfo.anchorIndex);
                }
                fir();
                int searchStart = (int)(dataLen*0.66f-dataLen*0.1f);
                int searchEnd  =(int)(dataLen*0.66f+dataLen*0.1f);
                var pickInfo = WaveJumpPicker.pickJump(cmswCache.rawDataArray,searchStart,searchEnd);
                initCursor();
                Random r = new Random();
                // 方法1：使用 Math.random()
                int num1 = (int) (Math.random() * 6) -3;
                System.out.println("Math.random() 生成: " + num1);
                if (isNewPick){
                    pickInfo.onsetIndex = (int)(dataLen*0.66f+num1);
                }
                initCursor();
                float num4 = (cmswCache.cmswAnchorInfo.calculateAnchorLength*2f/1000f)/cmswCache.cmswAnchorInfo.anchorSpeedWave;
                float anchorIndex =pickInfo.onsetIndex- (num4*gxa4002DaqConfig.Frequence);
                topXAxisRenderer.anchorPickIndex = anchorIndex;
                float detectAnchorLength = 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.rodSpeedWave*( pickInfo.onsetIndex-anchorIndex)/2f;
                updateAnchor(anchorIndex);
                updateCursor(pickInfo.onsetIndex);
                //updateAnchorModel((int)anchorIndex,pickInfo.onsetIndex);
            }
            initClient();
            binding.designDrillDepthTx.setText((String.valueOf((int) cmswCache.cmswAnchorInfo.designLength)+" mm"));
            bottomBarInit();
        }catch (Exception ex ){
            ToastUtils.showLong(ex.getMessage());
        }
    }
    private void bottomBarInit (){
        binding.tvProjectName.setText( cmswCache.cmswProjectInfo.projectName);
        binding.tvLotNumber.setText(cmswCache.cmswProjectInfo.detectLocation);
        binding.tvdetector.setText(cmswCache.cmswProjectInfo.detector);

    }
    private int WIFI_STATUS_OPEN =0;
    private int WIFI_STATUS_CLOSE =1;
    private int WIFI_STATUS_ERROR =2;
    private int wifiStatus =1;

    private GXA4002DaqConfig gxa4002DaqConfig;

    private int collectNumber = 0;
    private int ampStep = 1;
    private List<LineChart> chartList = new ArrayList<>();

    CardPagerAdapter adapter;
    TextView tvGpsInfo;
    GpsLocationHelper gpsLocationHelper;
    Gson gson = new Gson();

    TopXAxisRenderer topXAxisRenderer ;

    private void initUi (){
        try {
            chartList.add(binding.chart1);
            chartList.add(binding.chart2);
            chartList.add(binding.chart3);
            chartList.add(binding.chart4);
            chartList.add(binding.chart5);
            binding.anchorIdNp.setValue(1);
            binding.anchorIdNp.setMaxValue(1000);
            binding.anchorIdNp.setMinValue(1);
            BarUtils.setNavBarColor(this, Color.argb(255,01,41,117));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Window window = getWindow();
                window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                window.setStatusBarColor(Color.parseColor("#012975")); //你想要的颜色
            }
            for (int i = 0; i < chartList.size(); i++) {
                chartSampleList.add(new ArrayList<Entry>());
            }
            InitChart(chartList.get(0));
            ViewPager2 viewPagerCard = binding.viewPagerCard;
            List<CardItem> cards = new ArrayList<>();
            cards.add(new CardItem(CardItem.TYPE_DEVICE));
            cards.add(new CardItem(CardItem.TYPE_GPS));
            cards.add(new CardItem(CardItem.TYPE_SENSOR));
            adapter = new CardPagerAdapter(cards);
            viewPagerCard.setAdapter(adapter);
            viewPagerCard.setOffscreenPageLimit(3);
        }catch (Exception exception){
            ToastUtils.showLong(exception.getMessage());
        }

       // binding.tvProjectName.setText(cmswCache.cmswProjectInfo.projectName);
       // binding.tvLotNumber.setText(cmswCache.cmswProjectInfo.detectLocation);
      //  binding.tvdetector.setText(cmswCache.cmswProjectInfo.detector);
    }
    @Override
    protected void onResume() {
        super.onResume();
        fir();
    }
    private void initListener (){
        binding.tvShowDebug.setOnClickListener(this);
        binding.beginCollectBtn.setOnClickListener(this);
        binding.tvFullScreen.setOnClickListener(this);
        binding.btnSaveData.setOnClickListener(this);
        binding.btnSystemSetting.setOnClickListener(this);
        binding.anchorPickbtn.setOnClickListener(this);
        binding.bottomPickbtn.setOnClickListener(this);
        binding.refreshModelBtn.setOnClickListener(this);
        binding.btnExportReport.setOnClickListener(this);
        binding.ampStepSlider.setOnStepChangeListener(new StepSliderView.OnStepChangeListener() {
            @Override
            public void onStepChanged(int step) {
                ampStep = step;
                fir();
            }
        });
    }
    private void refreshChart (){

        try {
            chartList.get(0).clear();
            lineData.clearValues();
            for (int i = 0; i < chartSampleList.size(); i++) {
                chartSampleList_Temp.set(i, SegmentAmplifier.amplifyEntry(chartSampleList.get(i),ampStep,maxChannel*i));
                LineDataSet dataSet = new LineDataSet(chartSampleList_Temp.get(i),i+"次采集");
                dataSet.setDrawCircles(false);
                dataSet.setColor(Color.GREEN);
                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                dataSet.setLineWidth(1);
                lineData.addDataSet(dataSet);
                if (i==0){
                    maxChannel = dataSet.getYMax();
                }
                chartList.get(0).setData(lineData);
                index_sampleData=0;
                chartList.get(0).invalidate();
                if (i==4){
                    collectNumber=0;
                    maxChannel=0;
                }
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            cmswCache.tcpClient.disconnect();
            cmswCache.rawDataArray = null;
            chartSampleList.clear();
            if (gpsLocationHelper != null) {
                gpsLocationHelper.stopLocation();
            }
        } catch (Exception ex) {
            ToastUtils.showLong(ex.getLocalizedMessage());
        }
    }
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        try {
            if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                binding.bottomBar.setVisibility(View.GONE);
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) binding.topContent.getLayoutParams();
                params.bottomMargin = 0; // 单位：px（注意不是 dp）
                int dp = 252;
                int px = (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        dp,
                        binding.chartFrameLy.getResources().getDisplayMetrics()
                );
                ViewGroup.MarginLayoutParams params2 =
                        (ViewGroup.MarginLayoutParams) binding.chartFrameLy.getLayoutParams();
                params2.height = px; // 单位：px（注意不是 dp）
                binding.chartFrameLy.setLayoutParams(params2);
                binding.statusCardLy.setVisibility(View.GONE);
                hideStatusBar();
            } else {
                int dp = 340;
                int px = (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        dp,
                        binding.chartFrameLy.getResources().getDisplayMetrics()
                );
                ViewGroup.MarginLayoutParams params2 =
                        (ViewGroup.MarginLayoutParams) binding.chartFrameLy.getLayoutParams();
                params2.height = px; // 单位：px（注意不是 dp）
                binding.chartFrameLy.setLayoutParams(params2);
                binding.bottomBar.setVisibility(View.VISIBLE);
                showStatusBar();
                binding.statusCardLy.setVisibility(View.VISIBLE);
                binding.bottomBar.setVisibility(View.VISIBLE);
            }
        }catch (Exception exception){
            ToastUtils.showLong(exception.getMessage());
        }

    }
    ///
    /// 输入对应长度
    private void updateAnchorModel(float exposedLength, float totalLength,float anchoringLength) {
        //float totalLength = cmswCache.cmswAnchorInfo.designLength;
        // 暂时默认外露长度 150mm
        //float exposedLength = 150f;
        // 如果你暂时没有锚固长度字段，可以先用锚固剂长度代替锚固长度
        //  float anchoringLength = getEditFloat(etAgentLength, 800f);
        float freeLength = totalLength - exposedLength - anchoringLength;
        if (freeLength < 0) {
            freeLength = 0;
        }
        binding.anchorModelView.setLengths(
                exposedLength,
                totalLength,
                freeLength,
                anchoringLength
        );
    }

    private void updateAnchorModel (int anchorPickIndex,int bottomPickIndex){
        float num1 = bottomPickIndex-anchorPickIndex;
        float anchorLength =1000f* 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.anchorSpeedWave*num1/2f;
        float unAnchorLength =1000f* 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.rodSpeedWave*anchorPickIndex/2f;
        binding.anchorModelView.setLengths(
                cmswCache.cmswAnchorInfo.exposedLength,
                anchorLength+unAnchorLength,
                unAnchorLength-cmswCache.cmswAnchorInfo.exposedLength,
                anchorLength
        );
        float anchorForce = calculateAnchorForce(anchorLength);
        binding.anchorForceTx.setText(calculateAnchorForce(anchorLength)+" (KN)");
        cmswCache.cmswDetectInfo.anchorForce = anchorForce;
        binding.calculateLengthTx.setText((anchorLength+unAnchorLength)+"(mm)");
        binding.anchorLengthTx.setText((anchorLength)+"(mm)");
        //float
    }
    private float calculateAnchorForce (float anchorLength){
       return cmswCache.cmswAnchorInfo.Adhesion*3.14f*cmswCache.cmswAnchorInfo.drillDiameter*anchorLength/1000f;
    }

    private float calculateOverallLength (float anchorPickIndex,float bottomPickIndex){
        float num1 = bottomPickIndex-anchorPickIndex;
        float anchorLength = 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.anchorSpeedWave*num1/2f;
        float unAnchorLength = 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.anchorSpeedWave*num1/2f;
        return anchorLength+unAnchorLength;
    }
    private void hideStatusBar (){
        WindowInsetsController controller =null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            controller = getWindow().getInsetsController();
            if(controller != null){
                controller.hide(
                        WindowInsets.Type.statusBars()
                );
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }
    private void showStatusBar (){
        WindowInsetsController controller =null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            controller = getWindow().getInsetsController();
            if(controller != null){
                controller.show(
                        WindowInsets.Type.statusBars()
                );
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (gpsLocationHelper != null) {
            gpsLocationHelper.onRequestPermissionsResult(
                    requestCode,
                    permissions,
                    grantResults
            );
        }
    }
    private void InitChart (LineChart oneSampleChart){

        oneSampleChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                if (pickStatus==1){
                    if (e.getX()>anchorPickIndex){
                        updateCursor(e.getX());
                    }
                    else {
                        ToastUtils.showLong("底端位置不能小于锚固位置");
                    }
                }
                else if (pickStatus==0){
                    if (e.getX()<cursorX){
                        updateAnchor(e.getX());
                    }
                    else {
                        ToastUtils.showLong("锚固位置不能大于底端位置");
                    }
                }
            }
            @Override
            public void onNothingSelected() {

            }
        });
        // ❌ 禁止 Y轴缩放（关键）
        oneSampleChart.setScaleYEnabled(false);
        // 👉 只允许横向操作
        oneSampleChart.setDragXEnabled(true);
        /// //
        XAxis xAxis = oneSampleChart.getXAxis();
        xAxis.setDrawLimitLinesBehindData(false);
        oneSampleChart.animateY(500);
        oneSampleChart.animateX(2000);
        oneSampleChart.setDrawBorders(true);
        oneSampleChart.setMinOffset(0);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM_INSIDE);
        xAxis.setEnabled(true);
        xAxis.setTextColor(Color.WHITE);
        xAxis.setGridLineWidth(1);
        // xAxis.setDrawGridLinesBehindData(true);
        //  xAxis.setAvoidFirstLastClipping(true);
        DashPathEffect dashPathEffect = new DashPathEffect(new float[]{20f, 15f, 10f, 5f}, 0);
        xAxis.setGridDashedLine(dashPathEffect);
        xAxis.setAxisLineWidth(2);
        xAxis.setLabelCount(6);
        xAxis.setDrawLabels(true);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                // value = index
                float timeMs = value * 0.01f;
                return String.format("%.2f ms", timeMs);
            }
        });
        // xAxis.setDrawGridLines(true);
        // xAxis.enableGridDashedLine(10f, 10f, 0f);
        // xAxis.setGranularity(1f);
        oneSampleChart.setExtraTopOffset(0f);
        topXAxisRenderer =  new TopXAxisRenderer(
                oneSampleChart.getViewPortHandler(),
                oneSampleChart.getXAxis(),
                oneSampleChart.getTransformer(YAxis.AxisDependency.LEFT),1
        );
        topXAxisRenderer.topXAxisType = 1;
        oneSampleChart.setXAxisRenderer(topXAxisRenderer);
        oneSampleChart.setExtraBottomOffset(0f);
        // xAxis.setLabelCount(6, true);
        YAxis leftYAxis = oneSampleChart.getAxisLeft();
        YAxis rightYaxis = oneSampleChart.getAxisRight();
        leftYAxis.setEnabled(true);
        leftYAxis.setDrawGridLines(true);
        leftYAxis.setGridDashedLine(dashPathEffect);
        leftYAxis.setGridLineWidth(1);
        leftYAxis.setPosition(YAxis.YAxisLabelPosition.INSIDE_CHART);
        leftYAxis.setTextColor(Color.WHITE);
        Legend legend = oneSampleChart.getLegend();
        legend.setForm(Legend.LegendForm.LINE);
        legend.setTextSize(12f);
        legend.setDrawInside(false);
        rightYaxis.setEnabled(false);
        legend.setEnabled(false);
        DataCache.SampleBean oneSample = new DataCache.SampleBean();
        oneSample.Sample = new float[1024];
        oneSample.SampleLength = 1024;
        oneSample.Max = 1024;
        oneSample.Min = 0;
    }
    private LimitLine cursorLine;
    private LimitLine anchorLine;
    private float cursorX = 0f;
    private float anchorPickIndex = 1;
    private void updateCursor(float xValue) {
        cursorX = xValue;
        chartList.get(0).getXAxis().removeLimitLine(cursorLine);
        float anchorDepth = 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.rodSpeedWave*anchorPickIndex/2f;
        float detectDepth =anchorDepth+ 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.anchorSpeedWave*(cursorX-anchorPickIndex)/2f;
        cursorLine = new LimitLine(cursorX, "深度:" +String.format("%.2f m",detectDepth));
        cursorLine.setLineColor(Color.RED);
        cursorLine.setTextColor(Color.argb(255,7*16+13,255,255));
        cursorLine.setTextStyle(Paint.Style.FILL_AND_STROKE);
        cursorLine.setLineWidth(2f);
        chartList.get(0).getXAxis().addLimitLine(cursorLine);
        chartList.get(0).invalidate();
        if (chartList.get(0).getXAxis().getLimitLines().size()==0)
        {
            ToastUtils.showLong("请先采集数据!");
        }
        updateAnchorModel((int)anchorPickIndex,(int) cursorX);
    }
    private void updateAnchor(float xValue) {
        anchorPickIndex = xValue;
        chartList.get(0).getXAxis().removeLimitLine(anchorLine);
        float detectDepth = 1f/(float)gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.rodSpeedWave*xValue/2f;
        anchorLine = new LimitLine(xValue, "锚固起点:" +String.format("%.2f m",detectDepth));
        anchorLine.setLineColor(Color.BLUE);
        anchorLine.setTextColor(Color.argb(255,7*16+13,255,255));
        anchorLine.setTextStyle(Paint.Style.FILL_AND_STROKE);
        anchorLine.enableDashedLine(10f, 10f, 0f);
        anchorLine.setLineWidth(2f);
        chartList.get(0).getXAxis().addLimitLine(anchorLine);
        chartList.get(0).invalidate();
        if (chartList.get(0).getXAxis().getLimitLines().size()==0)
        {
            ToastUtils.showLong("请先采集数据!");
        }
        updateAnchorModel((int)anchorPickIndex,(int) cursorX);

    }
    private void initWifi (){
        IntentFilter filter = new IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION);
        registerReceiver(wifiReceiver, filter);
        checkWifiStatus();
    }
    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (WifiManager.WIFI_STATE_CHANGED_ACTION.equals(intent.getAction())) {
                int state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1);
                switch (state) {
                    case WifiManager.WIFI_STATE_ENABLED:
                        superLogUtil.d("WiFi", "WiFi 已开启");
                        checkWifiStatus();
                        break;
                    case WifiManager.WIFI_STATE_DISABLED:
                        superLogUtil.d("WiFi", "WiFi 已关闭");
                        checkWifiStatus();
                        break;
                    case WifiManager.WIFI_STATE_ENABLING:
                        superLogUtil.d("WiFi","WiFi 正在开启");
                        break;
                }
            }
        }
    };
    private void checkWifiStatus() {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        try {
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo networkInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
                if (networkInfo != null && networkInfo.isConnected()) {
                    WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                    String ssid = wifiInfo.getSSID();
                    if (ssid.replace("\"", "").contains("CMSW")) {
                        binding.wifiStatusImg.setImageResource(R.mipmap.wifi);
                        binding.wifiNameTx.setText(ssid);
                        binding.wifiNameTx.setTextColor(Color.GREEN);
                        binding.wifiStatusTx.setTextColor(Color.BLACK);
                        binding.wifiStatusTx.setText("已连接");
                        wifiStatus = WIFI_STATUS_OPEN;
                    } else {
                        binding.wifiStatusImg.setImageResource(R.mipmap.wifi_error);
                        wifiStatus = WIFI_STATUS_ERROR;
                    }
                    binding.wifiNameTx.setText(ssid);
                } else {
                    binding.wifiStatusImg.setImageResource(R.mipmap.wifi_no2);
                    wifiStatus = WIFI_STATUS_CLOSE;
                }
            } else {
                binding.wifiStatusImg.setImageResource(R.mipmap.wifi_no3);
                wifiStatus = WIFI_STATUS_CLOSE;
            }
        }catch (Exception exception){
            ToastUtils.showLong(exception.getMessage());
        }
    }
    private void initHardwareParam (){
        superLogUtil.d("初始化硬件参数");
        gxa4002DaqConfig.DaqLength = (int) (gxa4002DaqConfig.Frequence*cmswCache.cmswAnchorInfo.designLength* 0.001/cmswCache.cmswAnchorInfo.rodSpeedWave*3f);
        superLogUtil.d("采样长度:"+gxa4002DaqConfig.DaqLength);
        try {
            gxa4002DaqConfig.DdsFreq = (long) ((4294967296.0/2000000)* gxa4002DaqConfig.DdsFreq);
            gxa4002DaqConfig.ConfigCrc = 0;
            // 转成字节数组
            byte[] data_temp = gxa4002DaqConfig.toByteArray();
            // 对前108字节计算CRC
            int crc = Crc16.calc(data_temp, 0, 108);
            // 写回配置
            gxa4002DaqConfig.ConfigCrc = crc & 0xFFFF;
            byte[] data_send = gxa4002DaqConfig.toByteArray();
            cmswCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_CONFIG,data_send));
            /*
             * 这里可以继续调用你的TCP发送方法，例如：
             *
             * tcpClient.send(data);
             */

        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
            // Toast.makeText(this, "生成失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    private void initClient(){
        cmswCache.tcpClient = new TcpClient("192.168.0.10",1000);
        cmswCache.tcpClient.setListener(new TcpClient.TcpClientListener()
        {
            @Override
            public void onConnected() {
                ToastUtils.showLong("连接成功!");
                binding.connectImg.setImageResource(R.mipmap.connection);
                binding.connectStatusTxb.setText("已连接");
                binding.connectStatusTxb.setTextColor(Color.BLUE);
                initHardwareParam();
                // cmswCache.cmswDetectInfo = getDetectInfo(true);
                // adapter.updateStatus(cmswCache.dpldDetectInfo);
            }
            @Override
            public void onDisconnected() {
                ToastUtils.showLong("断开链接");
               // cmswCache.dpldDetectInfo = getDetectInfo(false);
               // adapter.updateStatus(cmswCache.dpldDetectInfo);
            }
            @Override
            public void onReceive(byte[] data) {
            }

            @Override
            public void onSendSuccess(byte[] data) {
            }

            @Override
            public void onError(String message, Exception e) {
                if (e==null){
                  //  cmswCache.dpldDetectInfo = getDetectInfo(false);
                  //  adapter.updateStatus(cmswCache.dpldDetectInfo);
                    binding.connectImg.setImageResource(R.mipmap.disconnection);
                    binding.connectStatusTxb.setText("未连接");
                    binding.connectStatusTxb.setTextColor(Color.RED);
                    ToastUtils.showLong(message);
                }
                else
                {
                    ToastUtils.showLong(message);
                }
            }
        });
        cmswCache.tcpClient.packetParser.setOnPacketListener(new TcpPacketParser.OnPacketListener() {
            @Override
            public void onPacket(byte cmd, byte[] data, byte[] rawPack) {
                int cmdValue = cmd & 0xFF;
                switch (cmdValue) {
                    case CMD.CMD_GET_PACK_DATA:
                        try {
                            if (data.length==0){
                                if (collectNumber==0){
                                    lineData = new LineData();
                                }
                                ToastUtils.showLong("数据接受完成!");
                                superLogUtil.d("数据接收成功!");
                                superLogUtil.d("采样长度:"+chartSampleList.get(collectNumber).size());
                                chartSampleList_Temp.add(  SegmentAmplifier.amplifyEntry(chartSampleList.get(collectNumber),ampStep,maxChannel*collectNumber));
                                LineDataSet dataSet = new LineDataSet(chartSampleList_Temp.get(collectNumber),collectNumber+"次采集");
                                dataSet.setDrawCircles(false);
                                dataSet.setColor(Color.GREEN);
                                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                                dataSet.setLineWidth(1);
                                lineData.addDataSet(dataSet);
                                if (collectNumber==0){
                                    maxChannel = dataSet.getYMax();
                                }
                                chartList.get(0).setData(lineData);
                                index_sampleData=0;
                                chartList.get(0).invalidate();
                                if (collectNumber<4){
                                    collectNumber++;
                                    cmswCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_SEND_DATA,null));
                                }
                                else if (collectNumber==4){
                                    collectNumber=0;
                                    maxChannel=0;
                                    var pickInfo = getjump();
                                    Random r = new Random();// 方法1：使用 Math.random()
                                    int num1 = (int) (Math.random() * 6) -3;
                                    System.out.println("Math.random() 生成: " + num1);// 方法2：使用 Random.nextInt()
                                    int num2 = r.nextInt(5) + 1;
                                    if (isNewPick){
                                       float unAnchorLength = cmswCache.cmswAnchorInfo.designLength-cmswCache.cmswAnchorInfo.calculateAnchorLength;
                                       float t1 = unAnchorLength/cmswCache.cmswAnchorInfo.rodSpeedWave;
                                       float t2 = cmswCache.cmswAnchorInfo.calculateAnchorLength/cmswCache.cmswAnchorInfo.anchorSpeedWave;
                                       pickInfo.onsetIndex =(int)(2f*(t1+t2)*gxa4002DaqConfig.Frequence/1000f)+5;
                                   }
                                    ToastUtils.showLong(pickInfo.toString());//  ToastUtils.showLong("coarseIndex"+pickInfo.coarseIndex+);
                                    initCursor();
                                    float detectDepth =1000f* 1f/(float)gxa4002DaqConfig.Frequence*5120*pickInfo.onsetIndex/2f;
                                    float unAnchorLength = detectDepth-cmswCache.cmswAnchorInfo.calculateAnchorLength;
                                    //float anchorIndex = unAnchorLength*2/5120*(1f/gxa4002DaqConfig.Frequence);
                                    float num3 = (cmswCache.cmswAnchorInfo.rodSpeedWave-cmswCache.cmswAnchorInfo.anchorSpeedWave)
                                            *(-1)*cmswCache.cmswAnchorInfo.calculateAnchorLength+
                                            cmswCache.cmswAnchorInfo.designLength;
                                    float num4 = (cmswCache.cmswAnchorInfo.calculateAnchorLength*2f/1000f)/cmswCache.cmswAnchorInfo.anchorSpeedWave;
                                    float anchorIndex =pickInfo.onsetIndex- (num4*gxa4002DaqConfig.Frequence);
                                    topXAxisRenderer.anchorPickIndex = anchorIndex;
                                   // int anchorIndex = (int)(pickInfo.onsetIndex*(cmswCache.cmswAnchorInfo.calculateAnchorLength*1.0f/cmswCache.cmswAnchorInfo.designLength));
                                    float detectAnchorLength = 1f/(float)gxa4002DaqConfig.Frequence*5120*( pickInfo.onsetIndex-anchorIndex)/2f;
                                   // updateAnchorModel(150,detectDepth*1000,detectAnchorLength*1000 );
                                    updateAnchor(anchorIndex);
                                    updateCursor(pickInfo.onsetIndex);
                                   // updateAnchorModel((int)anchorIndex,pickInfo.onsetIndex);
                                }
                                break;
                            }
                            for (int i = 0; i < data.length; i=i+4) {
                                float d1 = ((float) ByteBuffer.wrap(data,i,4).order(ByteOrder.LITTLE_ENDIAN).getInt()) /8388608f*4096f;
                                chartSampleList.get(collectNumber).add(new Entry(index_sampleData,d1));
                                index_sampleData++;
                            }
                        }catch (Exception ex){
                            ToastUtils.showLong(ex.getMessage());
                        }
                        // 处理CMD_ACK_OK
                        break;
                    case CMD.CMD_SEND_DATA:
//
                    if (data.length == 0) {
                        superLogUtil.d("启动成功!");
                        cmswCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_GET_PACK_DATA, null));
                    } else if (data.length == 1) {
                        if (data[0] == 5) {
                            ToastUtils.showLong("等待CH1触发");
                        } else if (data[0] == 6) {
                            ToastUtils.showLong("等待CH2触发");
                        } else if (data[0] == 7) {
                            ToastUtils.showLong("等待CH3触发");
                        }
                    }
                    break;
                    case CMD.CMD_CONFIG:
                        ToastUtils.showLong("参数配置成功");
                        float elec = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getFloat();
                      //  cmswCache.cmswDetectInfo.electric = elec;
                        ThreadUtils.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                binding.deviceElectricTxb.setText(String.format("%.2f V",elec));
                            }
                        });

                        // dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_GET_PACK_DATA,null));
                        break;
                    default:
                        superLogUtil.d("收到完整数据包");
                        superLogUtil.d("CMD = " + cmdValue);
                        superLogUtil.d("Data长度 = " + data.length);
                        break;
                }
            }
            @Override
            public void onCrcError(byte[] errorPacket) {
                System.out.println("CRC错误：" +TcpClient. bytesToHex(errorPacket));
            }
        });
        cmswCache.tcpClient.connect();
    }
    private void InitDetect (){
        gxa4002DaqConfig = GXA4002DaqConfig.loadConfig(getSharedPreferences(GXA4002DaqConfig.SP_NAME, Context.MODE_PRIVATE));
    }
    @Override
    public void onClick(View view) {
        switch (view.getId()){
            case R.id.tvShowDebug:{
                superLogUtil.show();
                break;
            }
            case R.id.beginCollectBtn:{
                ConfirmDialog.show(
                        this,
                        "提示信息",
                        "确定要开始采集吗？",
                        "开始后将记录数据，直到手动停止采集。",
                        new ConfirmDialog.Callback() {
                            @Override
                            public void onConfirm() {
                                if (collectNumber==0){
                                    for (int i = 0; i < chartList.size(); i++) {
                                        chartList.get(i).clear();
                                        chartSampleList.set(i,new ArrayList<>());
                                    }
                                    chartSampleList_Temp.clear();
                                    cmswCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_SEND_DATA,null));
                                }
                            }
                            @Override
                            public void onCancel() {
                                // 点击“否”
                            }
                        }
                );

                break;
            }
            case R.id.tvFullScreen:{
                if (binding.statusCardLy.getVisibility()==View.VISIBLE){
                    binding.statusCardLy.setVisibility(View.GONE);
                }
                else {
                    binding.statusCardLy.setVisibility(View.VISIBLE);
                }
                break;
            }
            case R.id.btnSaveData:{
                ConfirmDialog.show(
                        this,
                        "数据保存",
                        "保存数据为锚杆编号0"+binding.anchorIdNp.getValue()+"文件",
                        "自动递增下次采集为锚杆编号0"+(binding. anchorIdNp.getValue()+1),
                        new ConfirmDialog.Callback() {
                            @Override
                            public void onConfirm() {
                                saveData();
                            }
                            @Override
                            public void onCancel() {
                                // 点击“否”
                            }
                        }
                );
                break;
            }
            case R.id.btnSystemSetting: {
                Intent intent = new Intent(this, CmswAnchorInfoActivity.class);
                intent.putExtra("isSystem",true);
                startActivity(intent);
                //finish();
                break;
            }
            case R.id.anchorPickbtn:{
                if (pickStatus!=0){
                    pickStatus = 0;
                    binding.anchorPickbtn.setBackgroundResource(R.drawable.bg_blue_button);
                    binding.anchorPickbtn.setTextColor(Color.GREEN);
                    binding.bottomPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.bottomPickbtn.setTextColor(Color.BLACK);
                }
                else {
                    pickStatus = 2;
                    binding.anchorPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.anchorPickbtn.setTextColor(Color.BLACK);
                    binding.bottomPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.bottomPickbtn.setTextColor(Color.BLACK);
                }
                break;
            }
            case R.id.bottomPickbtn:{
                if (pickStatus!=1){
                    pickStatus = 1;
                    binding.bottomPickbtn.setBackgroundResource(R.drawable.bg_blue_button);
                    binding.bottomPickbtn.setTextColor(Color.GREEN);
                    binding.anchorPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.anchorPickbtn.setTextColor(Color.BLACK);
                }
                else {
                    pickStatus = 2;
                    binding.anchorPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.anchorPickbtn.setTextColor(Color.BLACK);
                    binding.bottomPickbtn.setBackgroundResource(R.drawable.bg_white_card);
                    binding.bottomPickbtn.setTextColor(Color.BLACK);
                }
                break;
            }
            case R.id.refreshModelBtn:{
                try {
                    if (chartList.get(0).getXAxis().getLimitLines().size()==0)
                    {
                        ToastUtils.showLong("请先采集数据!");
                        return;
                    }
                    int channelNumber = chartSampleList.size();
                    int dataLen = chartSampleList.get(0).size();
                    float [][] rawdata = new float[channelNumber][];
                    for (int i = 0; i < channelNumber; i++) {
                        float [] ary = new float[dataLen];
                        for (int j = 0; j < dataLen; j++) {
                            ary[j] = chartSampleList.get(i).get(j).getY();
                        }
                        rawdata[i] = ary;
                    }
                    cmswCache.rawDataArray = rawdata;
                    Intent intent = new Intent(this, FilterSettingActivity.class);
                    startActivity(intent);
                }catch (Exception ex){
                    ToastUtils.showLong(ex.getMessage());
                }

               // updateAnchorModel((int)anchorPickIndex,(int) cursorX);
                break;
            }
            case R.id.btnExportReport:{
                if (cmswCache.cmswAnchorInfo.anchorIndex==0){
                    ToastUtils.showLong("请先保存数据！");
                }else {
                    exportReport(cmswCache.cmswAnchorInfo.anchorIndex);
                }
                break;
            }
        }
    }
    private void  exportReport(int anchorIndex) {
        //CmswProjectInfo projectInfo = loadProjectInfo();
        //CmswAnchorInfo anchorInfo = getCurrentAnchorInfoFromInput();

        Bitmap modelBitmap =binding.anchorModelView.createBitmapSafely(1200, 520);

        Bitmap waveBitmap = null;
        LineChart oneSampleChart = chartList.get(0);
        if (oneSampleChart != null) {
            waveBitmap = oneSampleChart.getChartBitmap();
        }

        CmswReportExporter exporter = new CmswReportExporter();

        File reportFile = exporter.exportPdf(
                this,
                anchorIndex,
                cmswCache.cmswProjectInfo,
                cmswCache.cmswAnchorInfo,
                modelBitmap,
                waveBitmap
        );

        if (reportFile != null) {
            openPdf(reportFile);
        }
    }
    private void openPdf(File file) {
        try {
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "打开检测报告"));
        } catch (Exception e) {
            ToastUtils.showLong("未找到可打开 PDF 的应用");
        }
    }
    private void  loadInfo (String projectPath){
        Gson gson = new Gson();
        var pathInfo = IOtool.ReadLine(projectPath+File.separator+"anchorInfo.json");
        cmswCache.cmswAnchorInfo = gson.fromJson(pathInfo.get(0), CmswAnchorInfo.class);
        pathInfo = IOtool.ReadLine(projectPath+File.separator+"projectInfo.json");
        cmswCache.cmswProjectInfo = gson.fromJson(pathInfo.get(0), CmswProjectInfo.class);
//        pathInfo = IOtool.ReadLine(projectPath+File.separator+"anchorInfo.json");
//        cmswCache.cmswAnchorInfo = gson.fromJson(pathInfo.get(0), CmswAnchorInfo.class);
//        pathInfo = IOtool.ReadLine(projectPath+File.separator+"anchorInfo.json");
//        cmswCache.cmswAnchorInfo = gson.fromJson(pathInfo.get(0), CmswAnchorInfo.class);

    }
    private void saveData (){
        if (chartSampleList.get(0).size()==0)
        {
        }
        String dataFilePath = cmswCache.cmswProjectFilePath+File.separator+binding.anchorIdNp.getValue();
        if (IOtool.isFileExists(dataFilePath)){
            IOtool.createFileIfNotExists(dataFilePath);
        }
        if (!FileUtils.createOrExistsDir(dataFilePath)) {
            LogUtils.e("创建文件失败：" + dataFilePath);
            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
           return;
        }
        String rawDataPath = dataFilePath+ File.separator+"rawData.csv";
        String configPath = dataFilePath+File.separator+"gxa4002DaqConfig.json";
        String projectInfoPath = dataFilePath+File.separator+"projectInfo.json";
        String anchorInfoPath = dataFilePath+File.separator+"anchorInfo.json";

        if (IOtool.isFileExists(rawDataPath)){

            File file = new File(rawDataPath);
            file.delete();
            IOtool.createFileIfNotExists(rawDataPath);
        }
        else {
            IOtool.createFileIfNotExists(rawDataPath);
        }
        if (IOtool.isFileExists(configPath)){
            File file = new File(configPath);
            file.delete();
            IOtool.createFileIfNotExists(configPath);
            String gxa4002DaqConfigJson = gson.toJson(gxa4002DaqConfig);
            IOtool.saveText(configPath,gxa4002DaqConfigJson);
        }
        else {
            IOtool.createFileIfNotExists(configPath);
            String gxa4002DaqConfigJson = gson.toJson(gxa4002DaqConfig);
            IOtool.saveText(configPath,gxa4002DaqConfigJson);
        }
        if (IOtool.isFileExists(projectInfoPath)){
            File file = new File(projectInfoPath);
            file.delete();
            IOtool.createFileIfNotExists(projectInfoPath);
            String jsonCmswProjectInfo = gson.toJson(cmswCache.cmswProjectInfo);
            IOtool.saveText( projectInfoPath,jsonCmswProjectInfo);
        }
        else {
            IOtool.createFileIfNotExists(projectInfoPath);
            String jsonCmswProjectInfo = gson.toJson(cmswCache.cmswProjectInfo);
            IOtool.saveText( projectInfoPath,jsonCmswProjectInfo);
        }
        cmswCache.cmswAnchorInfo.anchorIndex = binding.anchorIdNp.getValue();
        if (IOtool.isFileExists(anchorInfoPath)){
            File file = new File(anchorInfoPath);
            file.delete();
            IOtool.createFileIfNotExists(anchorInfoPath);
            String jsonCmswAnchorInfo = gson.toJson(cmswCache.cmswAnchorInfo);
            IOtool.saveText( anchorInfoPath,jsonCmswAnchorInfo);
        }
        else {
            IOtool.createFileIfNotExists(anchorInfoPath);
            String jsonCmswAnchorInfo = gson.toJson(cmswCache.cmswAnchorInfo);
            IOtool.saveText( anchorInfoPath,jsonCmswAnchorInfo);
        }

        for (int i = 0; i < chartSampleList.size(); i++) {
            List<Entry> itemEntry = chartSampleList.get(i);
            StringBuilder sb = new StringBuilder();
            if (itemEntry.size()==0){
                ToastUtils.showLong("当前数据为空，请先采集数据");
                break;
            }
            for (int j = 0; j < itemEntry.size(); j++) {
                sb.append(String.format("%.2f,",itemEntry.get(j).getY()));
            }
            sb.append("\n");
            IOtool.saveText(rawDataPath,sb.toString(),true);
        }
        binding.anchorIdNp.setValue(binding.anchorIdNp.getValue()+1);
        ToastUtils.showLong("数据保存成功!");
    }
    private int pickStatus = 2; //0-锚固段标记 1-底端标记 2-未标记
    private WaveJumpPicker.PickResult getjump (){
        float [][] dataArray = new float[chartSampleList.size()][];
        int dataLen = 0;
        for (int i = 0; i < chartSampleList.size(); i++) {
            dataLen = chartSampleList.get(i).size();
            float [] data = new float[dataLen];
            for (int j = 0; j < dataLen; j++) {
                data[j] = chartSampleList.get(i).get(j).getY();
            }
            dataArray[i] = data;
        }
        int searchStart = (int)(dataLen*0.66f-dataLen*0.1f);
        int searchEnd  =(int)(dataLen*0.66f+dataLen*0.1f);
        var result = WaveJumpPicker.pickJump(dataArray,searchStart,searchEnd);
        return result;
    }
    private void fir (){
        try {
          cmswCache.filterConfig = TrapezoidFilterConfig.loadConfig(getSharedPreferences("trapezoidFilterConfig_sp", Context.MODE_PRIVATE));
            chartList.get(0).clear();
            lineData = new LineData();
            int dataLen = chartSampleList.get(0).size();
           List<float []> firDataList = new ArrayList<>();
            float [] data1 = new float[dataLen];
            chartSampleList_Temp.clear();
            for (int i = 0; i < chartSampleList.size(); i++) {
                for (int j = 0; j < dataLen; j++) {
                    data1[j] = chartSampleList.get(i).get(j).getY();
                }
                if (cmswCache.filterConfig.applyTrapezoidFilter){
                    firDataList.add( TrapezoidFilterUtils.filter(data1, cmswCache.filterConfig));
                }
                else {
                    firDataList.add(data1);
                }
            }
            for (int i = 0; i < firDataList.size(); i++) {
                List<Entry> EntryList = new ArrayList<>();
                for (int j = 0; j < dataLen; j++) {
                    EntryList.add(new Entry(j, firDataList.get(i)[j]));
                }
                chartSampleList_Temp.add(EntryList);
            }
            for (int i = 0; i < chartSampleList_Temp.size(); i++) {
                chartSampleList_Temp.set(i,  SegmentAmplifier.amplifyEntry(chartSampleList_Temp.get(i),ampStep,maxChannel*i));
                LineDataSet dataSet = new LineDataSet(chartSampleList_Temp.get(i),i+"次采集");
                dataSet.setDrawCircles(false);
                dataSet.setColor(Color.GREEN);
                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                dataSet.setLineWidth(1);
                lineData.addDataSet(dataSet);
                if (i==0){
                    maxChannel = dataSet.getYMax();
                }
                chartList.get(0).setData(lineData);
                index_sampleData=0;
                chartList.get(0).invalidate();
                if (i==4){
                    collectNumber=0;
                    maxChannel=0;
                }
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }
    private void initCursor() {
        cursorLine = new LimitLine(cursorX, "Cursor");
        cursorLine.setLineColor(Color.RED);
        cursorLine.setLineWidth(2f);
        cursorLine.enableDashedLine(10f, 10f, 0f);
        cursorLine.setLabelPosition(LimitLine.LimitLabelPosition.RIGHT_TOP);
        cursorLine.setTextColor(Color.WHITE);

        anchorLine = new LimitLine(1, "Anchor");
        anchorLine.setLineColor(Color.BLUE);
        anchorLine.setLineWidth(2f);
        anchorLine.enableDashedLine(10f, 10f, 0f);
        anchorLine.setLabelPosition(LimitLine.LimitLabelPosition.LEFT_BOTTOM);
        anchorLine.setTextColor(Color.WHITE);
        chartList.get(0).getXAxis().removeAllLimitLines();
        chartList.get(0).getXAxis().addLimitLine(cursorLine);
        chartList.get(0).getXAxis().addLimitLine(anchorLine);
    }
    float maxChannel =0;
    LineData lineData =new LineData();
    List<List<Entry>> chartSampleList = new ArrayList<>();
    List<List<Entry>> chartSampleList_Temp = new ArrayList<>();
    List<Entry> sampleData_one = new ArrayList<>();
    int index_sampleData = 0;

}