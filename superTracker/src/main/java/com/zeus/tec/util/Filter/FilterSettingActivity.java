package com.zeus.tec.util.Filter;

import static com.zeus.tec.util.Filter.FilterUtils.calcSpectrum;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.blankj.utilcode.util.ToastUtils;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.ui.CMSW.util.CmswCache;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.util.Filter.FilterUtils.SpectrumResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FilterSettingActivity extends AppCompatActivity implements View.OnClickListener {

    private LineChart chartSpectrum;
    private Spinner spFilterType;
    private EditText etLowFreq;
    private EditText etHighFreq;
    private SeekBar seekLowFreq;
    private SeekBar seekHighFreq;
    private SeekBar seekTransition;
    private EditText etTransition;
    private TextView btnPreview;
    private TextView btnApply;
    private TextView tvWindowInfo;

    private Switch isFilterSwitch;

    private TrapezoidFilterConfig filterConfig = new TrapezoidFilterConfig();

    // 原始波形数据，实际使用时从 Intent 或全局数据中传入
    public float[] rawSignal;
    private int defHighFreq  = 2000;
    private int defLowFreq  = 100;
    private  int defransition =100;

    private  int maxfrq = 30000;

    // 打开滤波页面，并处理返回结果


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filter_setting);
        chartSpectrum = findViewById(R.id.chartSpectrum);
        etLowFreq = findViewById(R.id.etLowFreq);
        etHighFreq = findViewById(R.id.etHighFreq);
        seekLowFreq = findViewById(R.id.seekLowFreq);
        seekHighFreq = findViewById(R.id.seekHighFreq);
        seekTransition = findViewById(R.id.seekTransition);
        etTransition = findViewById(R.id.etTransition);
       // btnPreview = findViewById(R.id.btnPreview);
        btnApply = findViewById(R.id.btnApply);
        tvWindowInfo =findViewById(R.id.tvWindowInfo);
        isFilterSwitch = findViewById(R.id.is_filter_switch);
        if (DpldCache.newInstance().rawDataArray!=null)
        {
            rawSignal = DpldCache.newInstance().rawDataArray[0];
            maxfrq = 5000;
        }
        else if (CmswCache.newInstance().rawDataArray!=null){
            rawSignal = CmswCache.newInstance().rawDataArray[0];
        }
        else {
            ToastUtils.showLong("未获取到原始数据！");
            return;
        }
       // initSpinner();
       // initChart();
        filterConfig = TrapezoidFilterConfig.loadConfig(getSharedPreferences("trapezoidFilterConfig_sp", Context.MODE_PRIVATE));
        initSpectrumChart();
        initSeekBars();
        initListenter();
        isFilterSwitch.setChecked(filterConfig.applyTrapezoidFilter);
        isFilterSwitch.setOnCheckedChangeListener((compoundButton, b) -> filterConfig.applyTrapezoidFilter=b);
        // 示例波形
       // rawSignal = mockSignal();


        refreshSpectrum();
    }

    public float [] filteredSignal;
    private void refreshSpectrum() {

        /*
         * 1. 滤波
         */

        filteredSignal =
                TrapezoidFilterUtils.filter(
                        rawSignal,
                        filterConfig
                );
        /*
         * 2. 原始频谱
         */

        SpectrumResult originalSpectrum =
                calcSpectrum(
                        rawSignal,
                        filterConfig.sampleRate
                );


        /*
         * 3. 滤波后频谱
         */

        SpectrumResult filteredSpectrum =
                calcSpectrum(filteredSignal,filterConfig.sampleRate
                );


        /*
         * 4. 创建三个DataSet
         */

        LineDataSet filterWindow =
                createFilterWindowDataSet(filterConfig);

        LineDataSet original =
                createOriginalDataSet(
                        originalSpectrum
                );

        LineDataSet filtered =
                createFilteredDataSet(
                        filteredSpectrum
                );


        /*
         * 注意顺序：
         *
         * 窗口先画
         * 原始第二
         * 滤波结果最后
         */

        LineData lineData =
                new LineData(
                        filterWindow,
                        original,
                        filtered
                );


        chartSpectrum.setData(
                lineData
        );


        chartSpectrum.notifyDataSetChanged();

        chartSpectrum.invalidate();


        updateWindowText();
    }
    private void updateFilterWindowOnly() {
        if (chartSpectrum.getData() == null)
            return;
        ILineDataSet old =
                chartSpectrum
                        .getData()
                        .getDataSetByLabel(
                                "滤波窗口",
                                true
                        );


        if (old == null)
            return;


        old.clear();


        float f1 =
                (float) filterConfig.getF1();

        float f2 =
                (float) filterConfig.getF2();

        float f3 =
                (float) filterConfig.getF3();

        float f4 =
                (float) filterConfig.getF4();


        old.addEntry(
                new Entry(0, 0)
        );

        old.addEntry(
                new Entry(f1, 0)
        );

        old.addEntry(
                new Entry(f2, 1)
        );

        old.addEntry(
                new Entry(f3, 1)
        );

        old.addEntry(
                new Entry(f4, 0)
        );

        old.addEntry(
                new Entry(
                        (float)
                                (filterConfig.sampleRate / 2),
                        0
                )
        );


        chartSpectrum
                .getData()
                .notifyDataChanged();

        chartSpectrum
                .notifyDataSetChanged();

        chartSpectrum.invalidate();


        updateWindowText();
    }
    private boolean checkFilterConfig() {

        double nyquist =
                filterConfig.sampleRate / 2.0;


        if (filterConfig.lowFreq < 0) {

            filterConfig.lowFreq = 0;
        }


        if (filterConfig.highFreq > nyquist) {

            filterConfig.highFreq = nyquist;
        }


        if (filterConfig.lowFreq
                >= filterConfig.highFreq) {

            return false;
        }


        if (filterConfig.transitionWidth < 0) {

            filterConfig.transitionWidth = 0;
        }


        return true;
    }
    private void updateWindowText() {

        tvWindowInfo.setText(
                String.format(
                        Locale.getDefault(),
                        "%.1f  /  %.1f  /  %.1f  /  %.1f Hz",
                        filterConfig.getF1(),
                        filterConfig.getF2(),
                        filterConfig.getF3(),
                        filterConfig.getF4()
                )
        );
    }
    private void initSpectrumChart() {

        chartSpectrum.getDescription()
                .setEnabled(false);

        chartSpectrum.getLegend()
                .setEnabled(false);

        chartSpectrum.setTouchEnabled(true);

        chartSpectrum.setDragEnabled(true);

        chartSpectrum.setScaleXEnabled(true);

        chartSpectrum.setScaleYEnabled(false);

        chartSpectrum.setPinchZoom(false);

        chartSpectrum.setBackgroundColor(
                Color.parseColor("#071828")
        );


        XAxis xAxis =
                chartSpectrum.getXAxis();
        xAxis.setAxisMinimum(filterConfig.minFreq);
        xAxis.setAxisMaximum(maxfrq);
        xAxis.setPosition(
                XAxis.XAxisPosition.BOTTOM
        );

        xAxis.setTextColor(
                Color.parseColor("#7991AA")
        );

        xAxis.setAxisLineColor(
                Color.parseColor("#35516D")
        );

        xAxis.setGridColor(
                Color.parseColor("#152F46")
        );

        xAxis.setGranularityEnabled(true);


        YAxis left =
                chartSpectrum.getAxisLeft();

        left.setAxisMinimum(0f);

        left.setTextColor(
                Color.parseColor("#7991AA")
        );

        left.setGridColor(
                Color.parseColor("#152F46")
        );

        left.setAxisLineColor(
                Color.parseColor("#35516D")
        );


        /*
         * 右轴专门用于滤波响应：
         *
         * 0 ~ 1
         *
         * 不显示刻度。
         */
        YAxis right =
                chartSpectrum.getAxisRight();

        right.setAxisMinimum(0f);

        right.setAxisMaximum(1.05f);

        right.setEnabled(false);


        chartSpectrum.setExtraOffsets(
                5,
                5,
                8,
                5
        );
    }

    private LineDataSet createOriginalDataSet( FilterUtils.SpectrumResult spectrum) {

        List<Entry> entries =
                new ArrayList<>();


        for (int i = 0;i < spectrum.frequency.length;i++)
        {
            entries.add(
                    new Entry(
                            spectrum.frequency[i],
                            spectrum.amplitude[i]
                    )
            );
        }


        LineDataSet set =
                new LineDataSet(
                        entries,
                        "原始频谱"
                );


        set.setColor(
                Color.rgb(
                        72,
                        157,
                        255
                )
        );


        set.setLineWidth(1.3f);

        set.setDrawCircles(false);

        set.setDrawValues(false);


        // 填充
        set.setDrawFilled(true);

        set.setFillColor(
                Color.rgb(
                        58,
                        142,
                        255
                )
        );

        /*
         * 原始频谱透明度比较低，
         * 让滤波结果成为视觉主体。
         */
        set.setFillAlpha(28);


        set.setMode(
                LineDataSet.Mode.LINEAR
        );


        set.setFillFormatter(
                (dataSet, dataProvider) -> 0f
        );


        return set;
    }

    private LineDataSet createFilteredDataSet(SpectrumResult spectrum) {

        List<Entry> entries =
                new ArrayList<>();


        for (int i = 0;
             i < spectrum.frequency.length;
             i++) {

            entries.add(
                    new Entry(
                            spectrum.frequency[i],
                            spectrum.amplitude[i]
                    )
            );
        }


        LineDataSet set =
                new LineDataSet(
                        entries,
                        "滤波后"
                );


        set.setColor(
                Color.rgb(
                        48,
                        222,
                        166
                )
        );


        set.setLineWidth(2.0f);

        set.setDrawCircles(false);

        set.setDrawValues(false);


        set.setDrawFilled(true);


        set.setFillColor(
                Color.rgb(
                        35,
                        203,
                        147
                )
        );


        /*
         * 滤波后数据透明度更高
         */
        set.setFillAlpha(65);


        set.setMode(
                LineDataSet.Mode.LINEAR
        );


        set.setFillFormatter(
                (dataSet, dataProvider) -> 0f
        );


        return set;
    }

    private LineDataSet createFilterWindowDataSet(TrapezoidFilterConfig config) {

        List<Entry> entries =
                new ArrayList<>();


        float f1 =
                (float) config.getF1();

        float f2 =
                (float) config.getF2();

        float f3 =
                (float) config.getF3();

        float f4 =
                (float) config.getF4();


        /*
         * 梯形6个关键点
         */

        entries.add(
                new Entry(
                        0,
                        0
                )
        );

        entries.add(
                new Entry(
                        f1,
                        0
                )
        );

        entries.add(
                new Entry(
                        f2,
                        1
                )
        );

        entries.add(
                new Entry(
                        f3,
                        1
                )
        );

        entries.add(
                new Entry(
                        f4,
                        0
                )
        );

        entries.add(
                new Entry(
                        (float)
                                (config.sampleRate / 2),
                        0
                )
        );


        LineDataSet set =
                new LineDataSet(
                        entries,
                        "滤波窗口"
                );


        /*
         * 非常关键：
         * 使用右侧0~1坐标轴。
         */
        set.setAxisDependency(
                YAxis.AxisDependency.RIGHT
        );


        set.setColor(
                Color.rgb(
                        244,
                        185,
                        66
                )
        );


        set.setLineWidth(1.6f);

        set.setDrawCircles(false);

        set.setDrawValues(false);


        /*
         * 梯形窗口半透明覆盖层
         */
        set.setDrawFilled(true);

        set.setFillColor(
                Color.rgb(
                        244,
                        185,
                        66
                )
        );

        set.setFillAlpha(32);


        set.setMode(
                LineDataSet.Mode.LINEAR
        );


        set.setFillFormatter(
                (dataSet, dataProvider) -> 0f
        );


        return set;
    }

    private void initSpinner() {

        String[] types = {
                "低通滤波",
                "高通滤波",
                "带通滤波",
                "带阻滤波"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                types
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spFilterType.setAdapter(adapter);
        spFilterType.setSelection(2);
    }

    private void initChart() {

        chartSpectrum.getDescription().setEnabled(false);
        chartSpectrum.setTouchEnabled(true);
        chartSpectrum.setDragEnabled(true);
        chartSpectrum.setScaleEnabled(true);
        chartSpectrum.setPinchZoom(true);
        chartSpectrum.setBackgroundColor(0xFF061B3A);
        chartSpectrum.getLegend().setEnabled(false);

        XAxis xAxis = chartSpectrum.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(0xFFFFFFFF);
        xAxis.setGridColor(0xFF2A3E55);
        xAxis.setAxisLineColor(0xFFB8C7D9);

        YAxis leftAxis = chartSpectrum.getAxisLeft();
        leftAxis.setTextColor(0xFFFFFFFF);
        leftAxis.setGridColor(0xFF2A3E55);
        leftAxis.setAxisLineColor(0xFFB8C7D9);

        chartSpectrum.getAxisRight().setEnabled(false);
    }

    private void initSeekBars() {

        // 假设频率范围 0~500 Hz
        seekLowFreq.setMax(maxfrq);
        seekHighFreq.setMax(maxfrq);
        seekTransition.setMax(1000);
        seekLowFreq.setProgress(100);
        seekHighFreq.setProgress(2000);
        seekTransition.setProgress(300);
        seekTransition.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean b) {
                filterConfig.transitionWidth = progress;
                etTransition.setText( String.valueOf(progress));
                /*
                 * 拖动期间只更新梯形窗口
                 */
                updateFilterWindowOnly();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                refreshSpectrum();
            }
        });
        seekLowFreq.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {

                        filterConfig.lowFreq =
                                progress;

                        etLowFreq.setText(
                                String.valueOf(progress)
                        );
                        /*
                         * 拖动期间只更新梯形窗口
                         */
                        updateFilterWindowOnly();
                    }


                    @Override
                    public void onStartTrackingTouch(
                            SeekBar seekBar) {
                    }
                    @Override
                    public void onStopTrackingTouch(
                            SeekBar seekBar) {
                        /*
                         * 松手以后重新滤波
                         */
                        refreshSpectrum();
                    }
                });
        seekHighFreq.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {
                        filterConfig.highFreq = progress;
                        etHighFreq.setText( String.valueOf(progress));
                        /*
                         * 拖动期间只更新梯形窗口
                         */
                        updateFilterWindowOnly();
                    }


                    @Override
                    public void onStartTrackingTouch( SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(
                            SeekBar seekBar) {
                        /*
                         * 松手以后重新滤波
                         */
                        refreshSpectrum();
                    }
                });
        seekLowFreq.setProgress((int)filterConfig.lowFreq);
        seekHighFreq.setProgress((int)filterConfig.highFreq);
        seekTransition.setProgress((int)filterConfig.transitionWidth);
    }

//    private void readConfigFromUi() {
//
//        filterConfig.filterType = spFilterType.getSelectedItemPosition();
//
//        try {
//            filterConfig.lowCutFreq = Double.parseDouble(etLowFreq.getText().toString());
//        } catch (Exception e) {
//            filterConfig.lowCutFreq = 0;
//        }
//
//        try {
//            filterConfig.highCutFreq = Double.parseDouble(etHighFreq.getText().toString());
//        } catch (Exception e) {
//            filterConfig.highCutFreq = 0;
//        }
//
//        filterConfig.sampleRate = 1000.0;
//
//        if (filterConfig.lowCutFreq > filterConfig.highCutFreq) {
//            double temp = filterConfig.lowCutFreq;
//            filterConfig.lowCutFreq = filterConfig.highCutFreq;
//            filterConfig.highCutFreq = temp;
//        }
//    }



    //更新滤波窗口
    private void updateFilterWindow() {
        chartSpectrum.getXAxis().removeAllLimitLines();
        float low = seekLowFreq.getProgress();
        float high = seekHighFreq.getProgress();
        LimitLine lowLine = new LimitLine(low, "low");
        lowLine.setLineColor(0xFFFFD54F);
        lowLine.setTextColor(0xFFFFD54F);
        lowLine.setLineWidth(2f);
        LimitLine highLine = new LimitLine(high, "high");
        highLine.setLineColor(0xFFFF5252);
        highLine.setTextColor(0xFFFF5252);
        highLine.setLineWidth(2f);
        chartSpectrum.getXAxis().addLimitLine(lowLine);
        chartSpectrum.getXAxis().addLimitLine(highLine);
        chartSpectrum.invalidate();
    }

    private double[] mockSignal() {
        int n = 1024;
        double[] signal = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / 1000.0;
            signal[i] =1.2 * Math.sin(2 * Math.PI * 20 * t)
                    + 0.8 * Math.sin(2 * Math.PI * 80 * t)
                    + 0.5 * Math.sin(2 * Math.PI * 140 * t);
        }
        return signal;
    }

    private void editListenerInit (EditText editText , SeekBar seekBar){
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String text = editText.getText().toString().trim();
                if (text.isEmpty()) {
                    return;
                }
                try {
                    double value = Double.parseDouble(text);
                    if (value < 0 || value > 5000) {
                        editText.setError("请输入0～5000之间的数值");
                    } else {
                        editText.setError(null);
                        seekBar.setProgress((int)value);
                    }
                } catch (NumberFormatException e) {
                    editText.setError("请输入有效数值");
                }
            }
        });
    }
    private void initListenter (){
        btnApply.setOnClickListener(this);

        findViewById(R.id.btnBack).setOnClickListener(this);
        findViewById(R.id.btnReset).setOnClickListener(this);
        findViewById(R.id.btnRestore).setOnClickListener(this);
        editListenerInit(etLowFreq,seekLowFreq);
        editListenerInit(etHighFreq,seekHighFreq);
        editListenerInit(etTransition,seekTransition);
    }
    @Override
    public void onClick(View view) {
        FeedbackUtil.getInstance().doFeedback();
        switch (view.getId()){
            case R.id.btnApply:{
                DpldCache.newInstance().filterConfig = filterConfig;
                CmswCache.newInstance().filterConfig = filterConfig;
                TrapezoidFilterConfig.saveConfig(filterConfig,getSharedPreferences("trapezoidFilterConfig_sp", Context.MODE_PRIVATE));
                Intent result = new Intent();
                setResult(RESULT_OK, result);
                finish();
                break;
            }
            case R.id.btnRestore:{
                DpldCache.newInstance().filterConfig.applyTrapezoidFilter = false;
                break;
            }
            case R.id.btnReset:{
                seekHighFreq.setProgress(defHighFreq);
                seekLowFreq.setProgress(defLowFreq);
                seekTransition.setProgress(defransition);
                etHighFreq.setText(String.valueOf(defHighFreq));
                etLowFreq.setText(String.valueOf(defLowFreq));
                etTransition.setText(String.valueOf(defransition));
                refreshSpectrum();
                break;
            }
            case R.id.btnBack:{
                finish();
                break;
            }
        }
    }
}
