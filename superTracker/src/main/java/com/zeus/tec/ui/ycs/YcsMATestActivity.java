package com.zeus.tec.ui.ycs;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import com.blankj.utilcode.util.ToastUtils;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityYcsMatestBinding;
import com.zeus.tec.model.ycs.YcsMainCache;
import com.zeus.tec.ui.leida.interfaceUtil.DialogCallback;
import com.zeus.tec.ui.leida.util.MesseagWindows;

import java.util.ArrayList;
import java.util.List;

public class YcsMATestActivity extends AppCompatActivity {

    ActivityYcsMatestBinding binding ;
    Context context ;
    YcsMainCache cache = YcsMainCache.GetInstance();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityYcsMatestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        context = this;
        initView();
        initListence();

    }

    private void  initView (){
        initLineChart(binding.ycsSampleChart);
        String[] ampItems = {
                "0x00 - 0倍",
                "0x01 - 10倍",
                "0x02 - 100倍",
                "0x03 - 1000倍"
        };
        setSpinnerAdpater(binding.spinnerAmp,ampItems);
        String [] fsItems = {
                "3.0",
                "4.0",
                "5.0",
                "10.0"
        };
        setSpinnerAdpater(binding.spinner2,fsItems);
        String [] fsSendItems = {
                "400Hz",
                "100Hz",
                "25Hz",
                "6.25Hz"
        };
        setSpinnerAdpater(binding.spinnerSendFs,fsSendItems);
        String [] waveNumberItems = {
                "10",
                "20",
                "30",
                "40"
        };
        setSpinnerAdpater(binding.spinnerWaveNumber,waveNumberItems);
    }
    private void drawSample(List<float[]> list) {
        LineChart chart = binding.ycsSampleChart;
        chart.setVisibility(View.VISIBLE);
        LineData lineData = new LineData();
        LineDataSet dataSet;
        List<Entry> entries;
        float fs = Float.parseFloat((String)binding.spinner2.getSelectedItem());
        for (int j = 0; j < list.size(); j++) {
            entries = new ArrayList<>();
            int size = list.get(j).length;
            for (int i = 1; i < size; i++) {
                entries.add(new Entry((float)i*fs, list.get(j)[i]));
            }
            dataSet = new LineDataSet(entries, orientationStr[j]);
            dataSet.setDrawCircles(false);
            dataSet.setColor(colorAry[j]);
            dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
            dataSet.setLineWidth(1);
            if (swithStatus[j])
            {
              //  dataSet.setMode(LineDataSet.Mode.HORIZONTAL_BEZIER);
                lineData.addDataSet(dataSet);
                chart.setData(lineData);
            }
        }
        chart.invalidate();
    }
    private boolean[] swithStatus = {true, true, true};
    private String[] orientationStr = {"Z方向", "Y方向", "X方向"};

    private int[] colorAry = {Color.RED, Color.GREEN, Color.BLUE};
    private void initLineChart(LineChart chart) {
        Description description = new Description();
        description.setText("响应曲线 Y轴:感应电动势(mV)|(mV/A) X轴:时间|(us)");
        description.setTextColor(Color.BLACK);
        description.setYOffset(15);
        description.setXOffset(110);
        chart.setDescription(description);
        XAxis xAxis = chart.getXAxis();
      //  xAxis.setAxisMaximum(4.5f);
       // xAxis.setAxisMinimum(2);
        xAxis.setGranularity(1f); // 每隔 10 显示一个标签
        xAxis.setGranularityEnabled(true);

        chart.setDrawBorders(true);

//        chart.setMinOffset(0);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
//        xAxis.setEnabled(true);
//        xAxis.setTextColor(Color.BLACK);
//        xAxis.setDrawGridLinesBehindData(true);//当设置为 true：网格线在数据图形的背后绘制。
        xAxis.setAvoidFirstLastClipping(true);//当设置为 true：X 轴的第一个和最后一个标签将会自动留出一定的空白间距
//        DashPathEffect dashPathEffect = new DashPathEffect(new float[]{5f, 5f}, 1);
//        xAxis.setGridDashedLine(dashPathEffect);
//        xAxis.setAxisLineWidth(2);

//        xAxis.setLabelCount(8);
//        YAxis leftYAxis = chart.getAxisLeft();
//
//        leftYAxis.setEnabled(true);
//        leftYAxis.setDrawGridLines(true);
//        leftYAxis.setGridDashedLine(dashPathEffect);
//        leftYAxis.setDrawGridLinesBehindData(true);
//        leftYAxis.setGridLineWidth(1);
//        leftYAxis.setPosition(YAxis.YAxisLabelPosition.INSIDE_CHART);
//        leftYAxis.setTextColor(Color.BLACK);
//        leftYAxis.setDrawZeroLine(true);
//        leftYAxis.setYOffset(5);
        //   rightYaxis.setEnabled(false);
        YAxis yAxis = chart.getAxisLeft();
        yAxis.setPosition(YAxis.YAxisLabelPosition.INSIDE_CHART);
        // yAxis.setPosition(YAxis.YAxisLabelPosition.INSIDE_CHART);
      //  yAxis.setAxisMaximum(6f);
        yAxis.setYOffset(-5);
      //  yAxis.setAxisMinimum(-4f);
     //   yAxis.setGranularity(1f); // 每隔 10 显示一个标签
        yAxis.setLabelCount(9, false);
       // yAxis.setGranularityEnabled(true);
//        yAxis.setValueFormatter(new ValueFormatter() {
//            @Override
//            public String getFormattedValue(float value) {
//                return String.format("10^%.0f", value); //将 log10 值转换为指数形式
//            }
//        });
        YAxis rightYaxis = chart.getAxisRight();
        rightYaxis.setEnabled(false);
        Legend legend = chart.getLegend();
        legend.setForm(Legend.LegendForm.SQUARE);
        legend.setTextSize(12f);
        legend.setDrawInside(false);
        legend.setEnabled(true);
    }
    List<float []> testDataList = new ArrayList<>();
    private void initListence (){
        binding.getChdataBtn.setOnClickListener(v -> MesseagWindows.showMessageBox(context, "开始采集", "是否后去全部通道波形", new DialogCallback() {
            @Override
            public void onPositiveButtonClick() {
               testDataList = cache.GetChData((byte)(binding.spinnerAmp.getSelectedItemId()),Float.parseFloat((String)binding.spinner2.getSelectedItem()) );
              if (testDataList.size()==0){
                //  ToastUtils.showLong("未采集到波形");

              }
              else {
                  drawSample(testDataList);
                  ToastUtils.showLong("获取数据成功");
              }
            }

            @Override
            public void onNegativeButtonClick() {
            }
        }));
        binding.sendWaveBtn.setOnClickListener(v -> MesseagWindows.showMessageBox(context, "波形测试", "发射波形测试", new DialogCallback() {
            @Override
            public void onPositiveButtonClick() {

               int result =  cache.SendWaveTest((byte)binding.spinnerSendFs.getSelectedItemId(),Short.parseShort((String) binding.spinnerWaveNumber.getSelectedItem()) );
               if (result==1){
                   ToastUtils.showLong("发送成功！");
               }
               else {
                   ToastUtils.showLong("result=-1");
               }

            }

            @Override
            public void onNegativeButtonClick() {
            }
        }));
        binding.xSwith.setOnCheckedChangeListener((buttonView, isChecked) -> {

            swithStatus[0] = isChecked;
            drawSample(testDataList);
          //  iPointList.clickOn(currentPosition);
        });
        binding.ySwith.setOnCheckedChangeListener((buttonView, isChecked) -> {
            swithStatus[1] = isChecked;
            drawSample(testDataList);
          //  iPointList.clickOn(currentPosition);
        });
        binding.zSwith.setOnCheckedChangeListener((buttonView, isChecked) -> {

            swithStatus[2] = isChecked;
            drawSample(testDataList);
           // iPointList.clickOn(currentPosition);
        });
        binding.ycsBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void setSpinnerAdpater (Spinner spinner,String [] items){
        ArrayAdapter arrayAdapter = new ArrayAdapter(this, R.layout.simple_spinner_item,items);
        arrayAdapter.setDropDownViewResource(R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(arrayAdapter);
    }
}