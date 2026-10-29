package com.zeus.tec.ui.GPR;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.Time;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityGprProjectBinding;
import com.zeus.tec.model.dpld.DpldProjectInfo;
import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.leida.sampleTest.ILeidaReciveListener;
import com.zeus.tec.model.leida.sampleTest.Message1;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.ui.GPR.model.GprInfo;
import com.zeus.tec.ui.GPR.util.GprCache;
import com.zeus.tec.ui.leida.interfaceUtil.DialogCallback;
import com.zeus.tec.ui.leida.util.IOtool;
import com.zeus.tec.ui.leida.util.MesseagWindows;
import com.zeus.tec.ui.leida.util.fastToast;
import com.zeus.tec.ui.tracker.util.TextHelper;
import com.zeus.tec.ui.tracker.util.TimeUtil;
import com.zeus.tec.util.SPUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GprProjectActivity extends AppCompatActivity {

    ActivityGprProjectBinding binding ;

    public int [] sampleLength = {512,1024,2048};
    public int [] frequency = {1000,2000,4000};
    private  String [] starArray = {"512","1024","2048"};
    private  String [] frequencyArray = {"1000","2000","4000"};
    int sampleLength_index =1 ;
    int frequency_index =1;
    Gson gson = new Gson();


    Bundle tmp;
    GprInfo info = new GprInfo();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityGprProjectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SPUtil.init(this,"Gpr");
        Spinner sp_frequency = findViewById(R.id.sp_Frequency);
        Spinner sp_startAdapter = findViewById(R.id.sp_sampleLength);
        ArrayAdapter<String> startAdapter = new ArrayAdapter<String>(this, R.layout.item_select,starArray);
        ArrayAdapter <String> frequencyAdapter = new ArrayAdapter<String>(this, R.layout.item_select,frequencyArray);


        sp_frequency.setAdapter(frequencyAdapter);
        sp_startAdapter.setAdapter(startAdapter);
        sp_frequency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                frequency_index = position;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                frequency_index =0;
            }
        });

        sp_startAdapter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                sampleLength_index = position;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                sampleLength_index = 0;
            }
        });
        binding.ivBack.setOnClickListener( v->{
            FeedbackUtil.getInstance().doFeedback();
            finish();
        });
        binding.tvNext.setOnClickListener( v-> {
            FeedbackUtil.getInstance().doFeedback();
            clickNext();
        });
        InitUI();
        InitUpd();
    }


    private void InitUpd (){
        dataCache = DataCache.GetInstance();
        SharedPreferences sp =  this.getSharedPreferences("udp_config", Context.MODE_PRIVATE);
        dataCache.server_ip =(sp.getString("udp_ip","192.168.40.100"));
     //   dataCache.server_ip = "192.168.43.155";
        dataCache.CreateReceiveThread(new ILeidaReciveListener() {
            @RequiresApi(api = Build.VERSION_CODES.O)
            @Override
            public void onReciveData() {
               dataCache.timeList.add(LocalDateTime.now().toString());
            }

            @Override
            public void onSetStatusCallBack() {
                ToastUtils.showLong("设备启动成功");
            }

            @Override
            public void ongetStatus() {
                if (dataCache.DeviceStatus != null) {
                    if (dataCache.DeviceStatus.WorkStatus == 0) {
                        ToastUtils.showLong("停止采集成功");
                        // CloseReceiveThread();
                    } else if (dataCache.DeviceStatus.WorkStatus > 0) {
                        //MessageBox1.Show("停止采集失败!");
                        ToastUtils.showLong("停止采集失败");
                    } else {
                        // MessageBox.Show("停止采集命令发送失败!");
                        ToastUtils.showLong("停止采集命令失败");
                    }
                } else {
                    // MessageBox.Show("停止采集命令发送失败!");
                    ToastUtils.showLong("停止采集命令发送失败");
                }
                dataCache.SettingStatus = null;
                dataCache.sendcode = 0;
            }
        });
        try {
            dataCache.CreateSendSocket();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
    private void InitUI (){
        GprInfo lastInfo = loadConfig();
        if (lastInfo!=null){
            binding.edtProject.setText(lastInfo.projectId);
            binding.edtPipeLength.setText(String.valueOf(lastInfo.drillPipeLength));
            binding.edtAmp.setText(String.valueOf(lastInfo.Amp1) );
            binding.edtDelay.setText(String.valueOf(lastInfo.Delay1) );
            binding.edtOverlaynumber.setText(String.valueOf(lastInfo.overlaynumbe) );
            binding.edtTimeSpace.setText(String.valueOf(lastInfo.timeSpace));
            binding.tvGyRO2.setText(String.valueOf(lastInfo.GYROThreshold));
        }
    }
    private GprInfo loadConfig() {
        String json = SPUtil.getString("PROJECTINFO");
        //String json = sp.getString(KEY_CONFIG, null);
        GprInfo gprInfo = new GprInfo();
        if (json == null || json.trim().isEmpty()) {
            return gprInfo;
        }

        try {
            GprInfo config = gson.fromJson(json, GprInfo.class);
            return config;
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
            return gprInfo;
        }
    }

    private void saveLastInfo(GprInfo gprInfo) {
        String json = gson.toJson(gprInfo);
        SPUtil.putString("PROJECTINFO",json);
    }
    private void clickNext(){
        judgement();
    }

    DataCache dataCache = DataCache.GetInstance();
    GprCache gprCache = GprCache.GetInstance();
    private void judgement(){
        try {
            String project = binding.edtProject.getText().toString();
            if (TextHelper.isInvalidTextAndShowWarn(project, "项目编号")) {
                return;
            }
            String edtAmpstring = binding.edtAmp.getText().toString();
            if (TextUtils.isEmpty(edtAmpstring)) {
                ToastUtils.showLong("放大倍数不能为空");
                return;
            }
            int edtAmp =Integer.parseInt(edtAmpstring);
            String edtDelaystring = binding.edtDelay.getText().toString();
            if (TextUtils.isEmpty(edtDelaystring)) {
                ToastUtils.showLong("延迟点数不能为空");
                return;
            }
            int edtDelay = Integer.parseInt(edtDelaystring);
            String edtOverlaynumber = binding.edtOverlaynumber.getText().toString();
            if (TextUtils.isEmpty(edtOverlaynumber)) {
                ToastUtils.showLong("叠加次数不能为空");
                return;
            }
            int overLayNumber = Integer.parseInt(edtOverlaynumber);
            if (overLayNumber < 1 || overLayNumber > 1000) {
                ToastUtils.showLong("叠加次数在"+1000+"以内");
                return;
            }
            String pipeLengthStr = binding.edtPipeLength.getText().toString();
            if (TextUtils.isEmpty(pipeLengthStr)) {
                ToastUtils.showLong("打点距离(CM)不能为空");
                return;
            }
            float drillPipeLength = Float.parseFloat(pipeLengthStr);
            if (drillPipeLength < 1|| drillPipeLength > 1000) {
                ToastUtils.showLong("打点距离只能是1到"+1000+"之间");
                return;
            }
            String edtTimeSpace = binding.edtTimeSpace.getText().toString();
            if (TextUtils.isEmpty(edtTimeSpace)) {
                ToastUtils.showLong("时间间隔(ms)");
                return;
            }
            float timeSpace = Float.parseFloat(edtTimeSpace);
            if (timeSpace < 10 || timeSpace > 1000) {
                ToastUtils.showLong("时间间隔只能是10到"+1000+"之间");
                return;
            }
            String GYRO = binding.tvGyRO2.getText().toString();
            if (TextUtils.isEmpty(GYRO))
            {
                ToastUtils.showLong("陀螺阈值");
            }
            float GYRO1 = Float.parseFloat(GYRO);
            if (GYRO1<5){
                ToastUtils.showLong("陀螺阈值必须大于5！");
                return;
            }
            info.projectId = project;
            info.sampleLength = sampleLength[sampleLength_index];
            info.frequency = frequency[ frequency_index];
            info.Amp1 = edtAmp;
            info.Delay1 = edtDelay;
            info.overlaynumbe =overLayNumber;
            info.drillPipeLength = drillPipeLength;
            info.timeSpace = timeSpace;
            float GYROThreshold = 50;
            int AmplifyValue = GetAmp(edtAmp);
            int SampleCount = sampleLength_index;
            int SampleFrequency = frequency_index;
            if (dataCache.send.code == 0x00) {
                dataCache.send.code = 0x01;
            } else {
                dataCache.send.code = 0x00;
            }
          //  startActivity(new Intent(GprProjectActivity.this, GprCollectActivity.class));
            Message1 message = new Message1();
            byte[] data = message.SettingOrder(dataCache.send.code, Integer.parseInt(starArray[SampleCount]), overLayNumber, edtDelay, AmplifyValue, Integer.parseInt(frequencyArray[SampleFrequency]), timeSpace, GYROThreshold);
            dataCache.SettingStatus = new DataCache.SettingStatusBean();
            dataCache.SettingStatus.SettingStatus = -1;
            Thread th = new Thread(() -> {
                try {
                    dataCache.send.Send(data);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            });
            th.start();
            Thread.sleep(1000);
            if (dataCache.SettingStatus != null) {
                if (dataCache.SettingStatus.SettingStatus == 1) {
                    dataCache.sampleintervel = timeSpace;
                    fastToast.showToast("配置成功");
                    String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "GprData";
                    if (!FileUtils.createOrExistsDir(rootPath)) {
                        LogUtils.e("创建文件失败：" + rootPath);
                        ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                    }
                    String projectPath = rootPath +File.separator+project;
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
                        String jsonGprProjectInfo = gson.toJson(info);
                        IOtool.saveText( projectInfoPath,jsonGprProjectInfo);
                        gprCache.gprInfo = info;
                        saveLastInfo(info);
                        startActivity(new Intent(GprProjectActivity.this, GprCollectActivity.class));
                        startActivity(new Intent(GprProjectActivity.this, GprCollectActivity.class));
                    }
                } else if (dataCache.SettingStatus.SettingStatus == 0) {
                    fastToast.showToast("配置失败请重试");
                } else {
                    fastToast.showToast("配置命令发送失败1，请重试");
                }
            } else {
                fastToast.showToast("配置命令发送失败2，请重试！");
            }
            dataCache.SettingStatus = null;
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }
    private int GetAmp(float amp)
    {
        int result = 0;
        result = (int)(amp * 2.0);
        return result;
    }
    private void CreatProject_Click()
    {
       // int result = cache.GetSetting(info.projectId, info.sampleLength, info.overlaynumbe, info.Delay1, AmplifyValue, info.frequency, info.timeSpace, info.GYROThreshold);
        // if (result == 1)
        //测试
        if(true)
        {
            String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "GprData";
            if (!FileUtils.createOrExistsDir(rootPath)) {
                LogUtils.e("创建文件失败：" + rootPath);
                ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                return ;
            }
            String path = rootPath +File.separator+ info.projectId + ".info";
            if (IOtool.isFileExists(path))
            {
                MesseagWindows.showMessageBox(GprProjectActivity.this, "是否覆盖原项目", "该项目已存在，是否覆盖原项目", new DialogCallback() {
                    @Override
                    public void onPositiveButtonClick() {
                       // saveData(path,finalContent,rootPath,cache);
                    }
                    @Override
                    public void onNegativeButtonClick() {
                    }
                });
            }
            else
            {
              //  saveData(path,finalContent,rootPath,cache);
                Toast.makeText(this,"设备项目创建成功",Toast.LENGTH_SHORT);
                //this.DialogResult = DialogResult.OK;
                // this.Close();
                // startActivity(new Intent(ProjectleidainfoActivity.this, LeidaDataCollectActivity.class));
            }
        }
    }

    private void saveProjectInfo (String path){

    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        /*
         *
         * UDP释放
         *
         *
         */
        dataCache.CloseReceiveThread();
        dataCache.CloseSendSocket();
    }
}