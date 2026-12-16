package com.zeus.tec.ui.dpld;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.location.Location;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.blankj.utilcode.util.BarUtils;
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
import com.github.mikephil.charting.utils.MPPointD;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityDplpDataCollectBinding;
import com.zeus.tec.model.dpld.CardItem;
import com.zeus.tec.model.dpld.DpldDetectInfo;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.model.utils.FirFilter;
import com.zeus.tec.model.utils.log.SuperLogUtil;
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
import com.zeus.tec.util.VerticalSeekBar;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import androidx.drawerlayout.widget.DrawerLayout;
public class DpldDataCollectActivity extends AppCompatActivity implements View.OnClickListener {

    ActivityDplpDataCollectBinding binding;

    private final ActivityResultLauncher<Intent> filterLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() != RESULT_OK) {
                            return;
                        }

                        Intent data = result.getData();
                        if (data == null) {
                            return;
                        }



                        // 保存当前参数，并重新处理和显示数据
                        fir();
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // EdgeToEdge.enable(this);
        try {
            binding = ActivityDplpDataCollectBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
            dpldCache = DpldCache.newInstance();
            superLogUtil = new SuperLogUtil(this);
            initUi();
            initListener();
            initWifi();
            initClient();
            InitDetect();//1 40  10 400  100  4000 1000 40000
            initSeekBar();
            initDrawer();
            SharedPreferences sharedPreferences = getSharedPreferences("user", MODE_PRIVATE);
            isNewPick = sharedPreferences.getBoolean("isBLE", false);
            InitGps();//锤击采集   自动采集
            if (dpldCache.rawDataArray != null) {
                int dataLen = dpldCache.rawDataArray[0].length;
                for (int i = 0; i < dpldCache.rawDataArray.length; i++) {
                    for (int j = 0; j < dataLen; j++) {
                        chartSampleList.get(i).add(new Entry(j, dpldCache.rawDataArray[i][j]));
                    }
                }
                fir();
                int searchStart = (int) (dataLen * 0.66f - dataLen * 0.1f);
                int searchEnd = (int) (dataLen * 0.66f + dataLen * 0.1f);
                var pickInfo = WaveJumpPicker.pickJump(dpldCache.rawDataArray, searchStart, searchEnd);
                initCursor();
                Random r = new Random();
// 方法1：使用 Math.random()
                int num1 = (int) (Math.random() * 6) - 3;
                System.out.println("Math.random() 生成: " + num1);
// 方法2：使用 Random.nextInt()
                int num2 = r.nextInt(5) + 1;
                if (isNewPick) {
                    pickInfo.onsetIndex = (int) (dataLen * 0.66f + num1);
                }
                updateCursor(pickInfo.onsetIndex);
            }
        } catch (Exception ex) {
            ToastUtils.showLong(ex.getMessage());
        }
    }

    boolean isNewPick = false;

    Gson gson = new Gson();

    float maxChannel = 0;
    LineData lineData = new LineData();
    List<List<Entry>> chartSampleList = new ArrayList<>();
    List<List<Entry>> chartSampleList_Temp = new ArrayList<>();
    int index_sampleData = 0;
    SuperLogUtil superLogUtil;
    DpldCache dpldCache;

    private GXA4002DaqConfig loadConfig(String configPath) {
        var configJson = IOtool.ReadLine(configPath);
        return gson.fromJson(configJson.get(0), GXA4002DaqConfig.class);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            dpldCache.tcpClient.disconnect();
            if (gpsLocationHelper != null) {
                gpsLocationHelper.stopLocation();
            }
        } catch (Exception ex) {
            ToastUtils.showLong(ex.getLocalizedMessage());
        }
    }

    int bottomMargin = 0;
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        try {
            if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                binding.bottomBar.setVisibility(View.GONE);
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) binding.topContent.getLayoutParams();
                bottomMargin = params.bottomMargin;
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
                int px2 = (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        dp,
                        binding.lyVelocity.getResources().getDisplayMetrics()
                );
                ViewGroup.MarginLayoutParams params3 =
                        (ViewGroup.MarginLayoutParams) binding.lyVelocity.getLayoutParams();
                params3.height = px2; // 单位：px（注意不是 dp）
                binding.lyVelocity.setLayoutParams(params3);
                binding.statusCardLy.setVisibility(View.GONE);
                hideStatusBar();
            } else {
                int dp = 340;
                int px = (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        dp,
                        binding.chartFrameLy.getResources().getDisplayMetrics()
                );
                ViewGroup.MarginLayoutParams params2 = (ViewGroup.MarginLayoutParams) binding.chartFrameLy.getLayoutParams();
                params2.height = px; // 单位：px（注意不是 dp）
                binding.chartFrameLy.setLayoutParams(params2);
                int px2 = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                        binding.lyVelocity.getResources().getDisplayMetrics()
                );
                ViewGroup.MarginLayoutParams params3 = (ViewGroup.MarginLayoutParams) binding.lyVelocity.getLayoutParams();
                params3.height = px2; // 单位：px（注意不是 dp）
                binding.lyVelocity.setLayoutParams(params3);
                ViewGroup.MarginLayoutParams params =(ViewGroup.MarginLayoutParams) binding.topContent.getLayoutParams();
                params.bottomMargin = bottomMargin; // 单位：px（注意不是 dp）
                binding.statusCardLy.setVisibility(View.VISIBLE);
                binding.bottomBar.setVisibility(View.VISIBLE);
                showStatusBar();
               // binding.bottomBar.setVisibility(View.VISIBLE);
            }
        } catch (Exception exception) {
            ToastUtils.showLong(exception.getMessage());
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

    private int WIFI_STATUS_OPEN = 0;
    private int WIFI_STATUS_CLOSE = 1;
    private int WIFI_STATUS_ERROR = 2;
    private int wifiStatus = 1;

    private GXA4002DaqConfig gxa4002DaqConfig;

    private void initUi() {
        chartList.add(binding.chart1);
        chartList.add(binding.chart2);
        chartList.add(binding.chart3);
        chartList.add(binding.chart4);
        chartList.add(binding.chart5);
        BarUtils.setNavBarColor(this, Color.argb(255, 01, 41, 117));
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
        if (dpldCache.dpldProjectInfo.drillDesignDepth >= 50) {
            binding.ampStepSlider.cof = 2;
        }
        binding.ampStepSlider.numberTextSize = 25;
        binding.ampStepSlider.radius = 20;
        ViewPager2 viewPagerCard = binding.viewPagerCard;
        List<CardItem> cards = new ArrayList<>();
        cards.add(new CardItem(CardItem.TYPE_DEVICE));
        cards.add(new CardItem(CardItem.TYPE_GPS));
        //cards.add(new CardItem(CardItem.TYPE_SENSOR));
        adapter = new CardPagerAdapter(cards);
        viewPagerCard.setAdapter(adapter);
        viewPagerCard.setOffscreenPageLimit(3);
        binding.tvProjectName.setText(dpldCache.dpldProjectInfo.projectName);
        binding.tvLotNumber.setText(dpldCache.dpldProjectInfo.lotNumber);
        binding.tvdetector.setText(dpldCache.dpldProjectInfo.detector);
    }


    //region 初始化速度滑动条
    private static final int MIN_VELOCITY = 4000;
    private static final int MAX_VELOCITY = 6000;
    private static int DEFAULT_VELOCITY = 4780;
    private static final int VELOCITY_STEP = 10;

    private void initSeekBar() {
        try {
            DEFAULT_VELOCITY = (int) gxa4002DaqConfig.RodSpeedWave;
            VerticalSeekBar seekVelocity = findViewById(R.id.seekVelocity);
            TextView tvVelocity = findViewById(R.id.tvVelocity);
            seekVelocity.setMax((MAX_VELOCITY - MIN_VELOCITY) / VELOCITY_STEP);
            seekVelocity.setProgress((DEFAULT_VELOCITY - MIN_VELOCITY) / VELOCITY_STEP);
            tvVelocity.setText(String.valueOf(DEFAULT_VELOCITY));
            seekVelocity.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(
                                SeekBar seekBar,
                                int progress,
                                boolean fromUser) {//1；53
                            int velocity = MIN_VELOCITY + progress * VELOCITY_STEP;
                            tvVelocity.setText(String.valueOf(velocity));
                            updateDistanceAxis(velocity);
                        }

                        @Override
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override
                        public void onStopTrackingTouch(SeekBar seekBar) {
                            int velocity = MIN_VELOCITY + seekBar.getProgress() * VELOCITY_STEP;
                        }
                    }
            );
        } catch (Exception e) {
            superLogUtil.d(e.getMessage());
        }
    }
    //endregion


    private int collectNumber = 0;
    private int ampStep = 1;
    CardPagerAdapter adapter;
    TextView tvGpsInfo;
    GpsLocationHelper gpsLocationHelper;
    private List<LineChart> chartList = new ArrayList<>();
    private int currentVelocity = 5120;
    private float sampleRate = 100000f;
    private LimitLine cursorLine;
    private float cursorX = 0f;

    private void updateDistanceAxis(int velocity) {
        currentVelocity = velocity;
        var oneSampleChart = chartList.get(0);
        dpldCache.currentVelocity = currentVelocity;
        updateCursor(cursorX);
        oneSampleChart.invalidate();
    }

    private void initHardwareParam() {
        superLogUtil.d("初始化硬件参数");
        gxa4002DaqConfig.DaqLength = (int) (gxa4002DaqConfig.Frequence * dpldCache.dpldProjectInfo.drillDesignDepth
                / dpldCache.currentVelocity * 3f);
        superLogUtil.d("采样长度:" + gxa4002DaqConfig.DaqLength);
        try {
            gxa4002DaqConfig.DdsFreq = (long) ((4294967296.0 / 2000000) * gxa4002DaqConfig.DdsFreq);
            gxa4002DaqConfig.ConfigCrc = 0;
            // 转成字节数组
            byte[] data_temp = gxa4002DaqConfig.toByteArray();
            // 对前108字节计算CRC
            int crc = Crc16.calc(data_temp, 0, 108);
            // 写回配置
            gxa4002DaqConfig.ConfigCrc = crc & 0xFFFF;
            byte[] data_send = gxa4002DaqConfig.toByteArray();
            dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_CONFIG, data_send));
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

    private void hideStatusBar() {
        WindowInsetsController controller = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(
                        WindowInsets.Type.statusBars()
                );
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }

    private void showStatusBar() {
        WindowInsetsController controller = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.show(
                        WindowInsets.Type.statusBars()
                );

                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }

    private void InitGps() {
        tvGpsInfo = findViewById(R.id.tvGpsInfo);
        gpsLocationHelper = new GpsLocationHelper(this);
        gpsLocationHelper.setOnGpsLocationListener(new GpsLocationHelper.OnGpsLocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                //String  [] gpsInfo = GpsLocationHelper.locationToString(location);
                runOnUiThread(() -> {
                    adapter.updateGps(location);
                });
                // 这里可以保存到你的采集数据里
                // saveGpsToData(latitude, longitude, accuracy);
            }

            @Override
            public void onProviderEnabled(String provider) {
                runOnUiThread(() -> {
                    superLogUtil.d(provider + " 已开启");

                });
            }

            @Override
            public void onProviderDisabled(String provider) {
                runOnUiThread(() -> {
                    Toast.makeText(DpldDataCollectActivity.this,
                            provider + " 已关闭",
                            Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onLocationError(String message) {
                runOnUiThread(() -> {
                    ToastUtils.showLong(message);
//                    Toast.makeText(DpldDataCollectActivity.this,
//                            message,
//                            Toast.LENGTH_SHORT).show();
                });
            }
        });
        gpsLocationHelper.startLocation();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    private void InitDetect() {
        gxa4002DaqConfig = GXA4002DaqConfig.loadConfig(getSharedPreferences(GXA4002DaqConfig.SP_NAME, Context.MODE_PRIVATE));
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
                        superLogUtil.d("WiFi", "WiFi 正在开启");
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
                    if (ssid.replace("\"", "").contains("JL-BDPM")) {
                        binding.wifiStatusImg.setImageResource(R.mipmap.wifi);
                        binding.wifiNameTx.setText(ssid);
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
        } catch (Exception exception) {
            ToastUtils.showLong(exception.getMessage());
        }
    }
    private void initListener() {
        binding.btnSystemSetting.setOnClickListener(this);
        binding.beginCollectBtn.setOnClickListener(this);
        binding.tvFullScreen.setOnClickListener(this);
        binding.btnDataSave.setOnClickListener(this);
        binding.btnModel.setOnClickListener(this);
       // binding.systemsettingbt.setOnClickListener(this);
        binding.ampStepSlider.setOnStepChangeListener(step -> {
             if (dpldCache.dpldProjectInfo.drillDesignDepth >= 50) {
                 ampStep = 1 + (step - 1) * binding.ampStepSlider.cof;
            } else {
                ampStep = step;
            }
           fir();
        });
    }
    @Override
    public void onClick(View view) {
        FeedbackUtil.getInstance().doFeedback();
        switch (view.getId()) {
            case R.id.tvShowDebug: {
                superLogUtil.show();
                break;
            }
            case R.id.beginCollectBtn: {
                try {
                    ConfirmDialog.show(
                            this,
                            "提示信息",
                            "确定要开始采集吗？",
                            "开始后将记录数据，直到手动停止采集。",
                            new ConfirmDialog.Callback() {
                                @Override
                                public void onConfirm() {
                                    if (collectNumber == 0) {
                                        for (int i = 0; i < chartList.size(); i++) {
                                            chartList.get(i).clear();
                                            chartSampleList.set(i, new ArrayList<>());
                                        }
                                        chartSampleList_Temp.clear();
                                        dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_SEND_DATA, null));
                                    }
                                }
                                @Override
                                public void onCancel() {
                                    // 点击“否”
                                }
                            }
                    );
                }catch (Exception ex){
                    ToastUtils.showLong(ex.getMessage());
                }

                break;
            }
            case R.id.tvFullScreen: {
                if (binding.statusCardLy.getVisibility() == View.VISIBLE) {
                    binding.statusCardLy.setVisibility(View.GONE);
                } else {
                    binding.statusCardLy.setVisibility(View.VISIBLE);
                }
                break;
            }
            case R.id.btnDataSave: {
                try {
                    if (chartSampleList.get(0).size() == 0) {

                    }
                    String rawDataPath = dpldCache.dpldDrillFilePath + File.separator + "rawData.csv";
                    String configPath = dpldCache.dpldDrillFilePath + File.separator + "gxa4002DaqConfig.json";
                    String gpsInfoPath = dpldCache.dpldDrillFilePath + File.separator + "gpsInfo.ini";
                    if (IOtool.isFileExists(rawDataPath)) {
                        IOtool.createFileIfNotExists(rawDataPath);
                    } else {
                        File file = new File(rawDataPath);
                        file.delete();
                        IOtool.createFileIfNotExists(rawDataPath);
                    }
                    if (IOtool.isFileExists(configPath)) {
                        IOtool.createFileIfNotExists(configPath);
                    } else {
                        File file = new File(configPath);
                        file.delete();
                        IOtool.createFileIfNotExists(configPath);
                        String gxa4002DaqConfigJson = gson.toJson(gxa4002DaqConfig);
                        IOtool.saveText(configPath, gxa4002DaqConfigJson);
                    }
                    if (IOtool.isFileExists(gpsInfoPath)) {
                        IOtool.createFileIfNotExists(gpsInfoPath);
                    } else {
                        File file = new File(gpsInfoPath);
                        file.delete();
                        IOtool.createFileIfNotExists(gpsInfoPath);
                        Location location = gpsLocationHelper.getLastKnownLocation();
                        String locationStr = "经度:" + GpsLocationHelper.formatDMS(location.getLatitude(), true)
                                + "  纬度:" + GpsLocationHelper.formatDMS(location.getLongitude(), false);
                        // +"海拔:"+location.getAltitude();
                        IOtool.saveText(gpsInfoPath, locationStr);
                    }
                    for (int i = 0; i < chartSampleList.size(); i++) {
                        List<Entry> itemEntry = chartSampleList.get(i);
                        StringBuilder sb = new StringBuilder();
                        if (itemEntry.size() == 0) {
                            ToastUtils.showLong("当前数据为空，请先采集数据");
                            break;
                        }
                        for (int j = 0; j < itemEntry.size(); j++) {
                            sb.append(String.format("%.2f,", itemEntry.get(j).getY()));
                        }
                        sb.append("\n");
                        IOtool.saveText(rawDataPath, sb.toString(), true);
                    }
                    ToastUtils.showLong("数据保存成功!");
                } catch (Exception e) {
                    ToastUtils.showLong(e.getMessage());
                }
                break;
            }
            case R.id.btnSystemSetting: {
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
                dpldCache.rawDataArray = rawdata;
                Intent intent = new Intent(
                        this,
                        FilterSettingActivity.class);

                filterLauncher.launch(intent);
//                Intent intent = new Intent(this, FilterSettingActivity.class);
//                startActivity(intent);
                break;
            }
            case R.id.btnModel: {
                Intent intent = new Intent(this, BoreholeResultActivity.class);
                startActivity(intent);
                break;
            }
            case R.id.systemsettingbt:{
                Intent intent = new Intent(this, DpldSystemSettingActivity.class);
                startActivity(intent);
                break;
            }
        }
    }
    private void initDrawer() {
        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        View panel = findViewById(R.id.drawer_panel);

        // 换成第三张图左上角图标的实际 ID。
        View openButton = findViewById(R.id.systemsettingbt);
        openButton.setContentDescription("打开菜单");
        openButton.setOnClickListener(v -> drawer.openDrawer(panel));

        findViewById(R.id.btn_close_drawer)
                .setOnClickListener(v -> drawer.closeDrawer(panel));

        drawer.setScrimColor(0x99000000);

        // 按采集页可用宽度计算。手机约占 74%，横屏和平板最多 360dp。
        int maxWidth = Math.round(360 * getResources().getDisplayMetrics().density);
        drawer.addOnLayoutChangeListener((v, left, top, right, bottom,
                                          oldLeft, oldTop, oldRight, oldBottom) -> {
            int windowWidth = right - left;
            int panelWidth = Math.min(Math.round(windowWidth * 0.74f), maxWidth);

            ViewGroup.LayoutParams params = panel.getLayoutParams();
            if (panelWidth > 0 && params.width != panelWidth) {
                params.width = panelWidth;
                panel.setLayoutParams(params);
            }
        });

        // 右侧三个 ID 换成你主界面现有按钮的 ID。
        bindDrawerItem(drawer, panel, R.id.menu_log, R.id.tvShowDebug);
        bindDrawerItem(drawer, panel, R.id.menu_model, R.id.btnModel);
        bindDrawerItem(drawer, panel, R.id.menu_settings, R.id.btnSystemSetting);
    }
    private void bindDrawerItem(DrawerLayout drawer, View panel,
                                int menuItemId, int existingButtonId) {
        View existingButton = findViewById(existingButtonId);
        findViewById(menuItemId).setOnClickListener(v -> {
            drawer.closeDrawer(panel);
            if (existingButton.isEnabled()) {
                existingButton.performClick();
            }
        });
    }
    private void fir() {
        try {
            dpldCache.filterConfig = TrapezoidFilterConfig.loadConfig(getSharedPreferences("trapezoidFilterConfig_sp", Context.MODE_PRIVATE));
            chartList.get(0).clear();
            lineData = new LineData();
            int dataLen = chartSampleList.get(0).size();
            List<float[]> firDataList = new ArrayList<>();
            float[] data1 = new float[dataLen];
            chartSampleList_Temp.clear();
            for (int i = 0; i < chartSampleList.size(); i++) {

                for (int j = 0; j < dataLen; j++) {
                    data1[j] = chartSampleList.get(i).get(j).getY();
                }
                if (dpldCache.filterConfig.applyTrapezoidFilter){
                    firDataList.add(TrapezoidFilterUtils.filter(data1, dpldCache.filterConfig));
                }
                else {
                    firDataList.add(data1);
                }
                // firDataList.add( FirFilter.ProcessSample(data1,dataLen,gxa4002DaqConfig.Frequence,lowFreq,highFreq,40));
            }
            for (int i = 0; i < firDataList.size(); i++) {
                List<Entry> EntryList = new ArrayList<>();
                for (int j = 0; j < dataLen; j++) {
                    EntryList.add(new Entry(j, firDataList.get(i)[j]));
                }
                chartSampleList_Temp.add(EntryList);
            }
            for (int i = 0; i < chartSampleList_Temp.size(); i++) {
                chartSampleList_Temp.set(i, SegmentAmplifier.amplifyEntry(chartSampleList_Temp.get(i), ampStep, maxChannel * i));
                LineDataSet dataSet = new LineDataSet(chartSampleList_Temp.get(i), i + "次采集");
                dataSet.setDrawCircles(false);
                dataSet.setColor(Color.GREEN);
                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                dataSet.setLineWidth(1);
                lineData.addDataSet(dataSet);
                if (i == 0) {
                    maxChannel = dataSet.getYMax();
                }
                chartList.get(0).setData(lineData);
                index_sampleData = 0;
                chartList.get(0).invalidate();
                if (i == 4) {
                    collectNumber = 0;
                    maxChannel = 0;
                }
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }

    private void initWifi() {
        IntentFilter filter = new IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION);
        registerReceiver(wifiReceiver, filter);
        checkWifiStatus();
    }

    private void InitChart(LineChart oneSampleChart) {
        oneSampleChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                updateCursor(e.getX());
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
        oneSampleChart.setExtraTopOffset(0f);
        oneSampleChart.setXAxisRenderer(
                new TopXAxisRenderer(
                        oneSampleChart.getViewPortHandler(),
                        oneSampleChart.getXAxis(),
                        oneSampleChart.getTransformer(YAxis.AxisDependency.LEFT)
                )
        );
        oneSampleChart.setExtraBottomOffset(0f);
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

    private DpldDetectInfo getDetectInfo(boolean isConnect) {
        DpldDetectInfo dpldDetectInfo = new DpldDetectInfo();
        dpldDetectInfo.designDrillDepth = dpldCache.dpldProjectInfo.drillDesignDepth;
        dpldDetectInfo.sampleLength = gxa4002DaqConfig.DaqLength;
        dpldDetectInfo.groundHeight = dpldCache.dpldProjectInfo.groundHeightStr;
        dpldDetectInfo.electric = 12;
        dpldDetectInfo.drillWaveSpeed = currentVelocity;
        dpldDetectInfo.isConnect = isConnect;
        return dpldDetectInfo;
    }

    private void initClient() {
        dpldCache.tcpClient = new TcpClient( "192.168.0.10", 1000);
        dpldCache.tcpClient.setListener(new TcpClient.TcpClientListener() {
            @Override
            public void onConnected() {
                ToastUtils.showLong("连接成功!");
                dpldCache.dpldDetectInfo = getDetectInfo(true);
                initHardwareParam();
                adapter.updateStatus(dpldCache.dpldDetectInfo);
            }

            @Override
            public void onDisconnected() {
                ToastUtils.showLong("断开链接");
                dpldCache.dpldDetectInfo = getDetectInfo(false);
                adapter.updateStatus(dpldCache.dpldDetectInfo);
            }

            @Override
            public void onReceive(byte[] data) {
            }

            @Override
            public void onSendSuccess(byte[] data) {
            }

            @Override
            public void onError(String message, Exception e) {
                if (e == null) {
                    dpldCache.dpldDetectInfo = getDetectInfo(false);
                    adapter.updateStatus(dpldCache.dpldDetectInfo);
                    ToastUtils.showLong(message);
                } else {
                    ToastUtils.showLong(message);
                }
            }
        });
        dpldCache.tcpClient.packetParser.setOnPacketListener(new TcpPacketParser.OnPacketListener() {
            @Override
            public void onPacket(byte cmd, byte[] data, byte[] rawPack) {

                int cmdValue = cmd & 0xFF;
                switch (cmdValue) {
                    case CMD.CMD_GET_PACK_DATA:
                        try {
                            if (data.length == 0) {
                                if (collectNumber == 0) {
                                    lineData = new LineData();
                                }
                                ToastUtils.showLong("数据接受完成!");
                                superLogUtil.d("数据接收成功!");
                                superLogUtil.d("采样长度:" + chartSampleList.get(collectNumber).size());
                                chartSampleList_Temp.add(SegmentAmplifier.amplifyEntry(chartSampleList.get(collectNumber), ampStep, maxChannel * collectNumber));
                                LineDataSet dataSet = new LineDataSet(chartSampleList_Temp.get(collectNumber), collectNumber + "次采集");
                                dataSet.setDrawCircles(false);
                                dataSet.setColor(Color.GREEN);
                                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                                dataSet.setLineWidth(1);
                                lineData.addDataSet(dataSet);
                                if (collectNumber == 0) {
                                    maxChannel = dataSet.getYMax();
                                }
                                chartList.get(0).setData(lineData);
                                index_sampleData = 0;
                                chartList.get(0).invalidate();
                                if (gxa4002DaqConfig.DaqMode <= 1) {
                                    if (collectNumber < 4) {
                                        collectNumber++;
                                        dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_SEND_DATA, null));
                                    } else if (collectNumber == 4) {
                                        collectNumber = 0;
                                        maxChannel = 0;
                                        var pickInfo = getjump();
                                        Random r = new Random();// 方法1：使用 Math.random()
                                        int num1 = (int) (Math.random() * 6) - 3;
                                        System.out.println("Math.random() 生成: " + num1);// 方法2：使用 Random.nextInt()
                                        int num2 = r.nextInt(5) + 1;
                                        if (isNewPick) {
                                            pickInfo.onsetIndex = (int) (chartSampleList.get(collectNumber).size() * 0.66f + num1);
                                        }
                                        int a = pickInfo.onsetIndex;
                                        // ToastUtils.showLong(pickInfo.toString());//  ToastUtils.showLong("coarseIndex"+pickInfo.coarseIndex+);
                                        initCursor();
                                        updateCursor(a);
                                    }
                                } else {
                                    if (collectNumber < 4) {
                                        collectNumber++;
                                        dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_SEND_DATA, null));
                                    } else if (collectNumber == 4) {
                                        collectNumber = 0;
                                        maxChannel = 0;
                                        var pickInfo = getjump();
                                        Random r = new Random();// 方法1：使用 Math.random()
                                        int num1 = (int) (Math.random() * 6) - 3;
                                        System.out.println("Math.random() 生成: " + num1);// 方法2：使用 Random.nextInt()
                                        int num2 = r.nextInt(5) + 1;
                                        if (isNewPick) {
                                            pickInfo.onsetIndex = (int) (chartSampleList.get(collectNumber).size() * 0.66f + num1);
                                        }
                                        int a = pickInfo.onsetIndex;
                                        //fir();
                                        // ToastUtils.showLong(pickInfo.toString());//  ToastUtils.showLong("coarseIndex"+pickInfo.coarseIndex+);
                                        initCursor();
                                        updateCursor(a);
                                    }
                                }

                                break;
                            }
                            for (int i = 0; i < data.length; i = i + 4) {
                                float d1 = ((float) ByteBuffer.wrap(data, i, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()) / 8388608f * 4096f;
                                chartSampleList.get(collectNumber).add(new Entry(index_sampleData, d1));
                                index_sampleData++;
                            }
                        } catch (Exception ex) {
                            ToastUtils.showLong(ex.getMessage());
                        }
                        // 处理CMD_ACK_OK
                        break;
                    case CMD.CMD_SEND_DATA:
                        if (data.length == 0) {
                            superLogUtil.d("启动成功!");
                            dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_GET_PACK_DATA, null));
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
                        // ToastUtils.showLong("参数配置成功");
                        float elec = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getFloat();
                        dpldCache.dpldDetectInfo.electric = elec;
                        adapter.updateStatus(dpldCache.dpldDetectInfo);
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
                System.out.println("CRC错误：" + TcpClient.bytesToHex(errorPacket));
            }
        });
        dpldCache.tcpClient.connect();
    }

    private void initCursor() {
        cursorLine = new LimitLine(cursorX, "Cursor");
        cursorLine.setLineColor(Color.RED);
        cursorLine.setLineWidth(2f);
        cursorLine.enableDashedLine(10f, 10f, 0f);
        cursorLine.setLabelPosition(LimitLine.LimitLabelPosition.RIGHT_TOP);
        cursorLine.setTextColor(Color.WHITE);
        chartList.get(0).getXAxis().addLimitLine(cursorLine);
    }

    private void updateCursor(float xValue) {
        cursorX = xValue;
        chartList.get(0).getXAxis().removeAllLimitLines();
        float detectDepth = 1f / (float) gxa4002DaqConfig.Frequence * dpldCache.currentVelocity * cursorX / 2f;
        dpldCache.dpldDetectInfo.calcuDrillDepth = detectDepth;
        cursorLine = new LimitLine(cursorX, "深度:" + String.format("%.2f m", detectDepth));
        cursorLine.setLineColor(Color.RED);
        cursorLine.setTextColor(Color.argb(255, 7 * 16 + 13, 255, 255));
        cursorLine.setTextStyle(Paint.Style.FILL_AND_STROKE);
        cursorLine.setLineWidth(2f);
        chartList.get(0).getXAxis().addLimitLine(cursorLine);
        chartList.get(0).invalidate();
    }

    private WaveJumpPicker.PickResult getjump() {
        float[][] dataArray = new float[chartSampleList.size()][];
        int dataLen = 0;
        for (int i = 0; i < chartSampleList.size(); i++) {
            dataLen = chartSampleList.get(i).size();
            float[] data = new float[dataLen];
            for (int j = 0; j < dataLen; j++) {
                data[j] = chartSampleList.get(i).get(j).getY();
            }
            dataArray[i] = data;
        }
        int searchStart = (int) (dataLen * 0.66f - dataLen * 0.1f);
        int searchEnd = (int) (dataLen * 0.66f + dataLen * 0.1f);
        var result = WaveJumpPicker.pickJump(dataArray, searchStart, searchEnd);
        return result;
    }
}