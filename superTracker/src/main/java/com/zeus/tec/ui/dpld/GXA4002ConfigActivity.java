package com.zeus.tec.ui.dpld;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.blankj.utilcode.util.ToastUtils;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.model.utils.log.SuperLogUtil;
import com.zeus.tec.ui.dpld.utils.CMD;
import com.zeus.tec.ui.dpld.utils.Crc16;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.ui.dpld.utils.TcpClient;
import com.zeus.tec.ui.dpld.utils.TcpPacketParser;
import com.zeus.tec.ui.leida.util.IOtool;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class GXA4002ConfigActivity extends AppCompatActivity {

    private static final String TAG = "GXA4002Config";
    private static final String SP_NAME = "gxa4002_config";
    private static final String KEY_CONFIG = "config_json";

    private Spinner spAmp;
    private Spinner spDaqMode;
    private Spinner spDataProcessMethod;
    private Spinner spDdsPhase;

    private EditText edtPreTriggerPoints;
    private EditText edtDaqTimes;
    private EditText edtDaqLength;
    private EditText edtFrequence;
    private EditText edtTriggerVoltage;
    private EditText edtDelayPoints;
    private EditText edtDdsFreq;
    private EditText edtDdsPoints;
    private EditText edtDdsAmp;
    private EditText edtSendInterval;
    private EditText edtAmpOffset;
    private EditText edtDcOffset;
    private EditText edtSensitivity;
    private EditText edtConfigCrc;

    private RadioGroup rgUsedChn;
    private RadioButton rbCh1;
    private RadioButton rbCh2;

    private Button btnSaveConfig;
    private Button btnBuildBytes;

    private final Gson gson = new Gson();
    SuperLogUtil superLogUtil;
    DpldCache dpldCache ;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
       // EdgeToEdge.enable(this);
        setContentView(R.layout.activity_gxa4002_config);
        initViews();
        initSpinners();
        GXA4002DaqConfig config = loadConfig();
        showConfig(config);
        dpldCache = DpldCache.newInstance();
        superLogUtil = new SuperLogUtil(this);
        dpldCache.tcpClient = new TcpClient("192.168.0.10",1000);

        dpldCache.tcpClient.setListener(new TcpClient.TcpClientListener()
        {
            @Override
            public void onConnected() {
                ToastUtils.showLong("连接成功!");
            }

            @Override
            public void onDisconnected() {
                ToastUtils.showLong("断开链接");
            }

            @Override
            public void onReceive(byte[] data) {
                ToastUtils.showLong("接受数据:"+data.toString());
            }

            @Override
            public void onSendSuccess(byte[] data) {

            }

            @Override
            public void onError(String message, Exception e) {
                ToastUtils.showLong(message+e.getMessage());
            }
        });
        dpldCache.tcpClient.packetParser.setOnPacketListener(new TcpPacketParser.OnPacketListener() {
            @Override
            public void onPacket(byte cmd, byte[] data, byte[] rawPack) {
                int cmdValue = cmd & 0xFF;
                // superLogUtil.d("原始数据 = " +TcpClient. bytesToHex(rawPack));
                // 根据命令处理
                switch (cmdValue) {
                    case CMD.CMD_CONFIG:
                        ToastUtils.showLong("配置成功");
                        //dpldCache.tcpClient.send(TcpClient.sendFrame(CMD.CMD_GET_PACK_DATA,null));
                        break;
                    default:
                        break;
                }
            }

            @Override
            public void onCrcError(byte[] errorPacket) {
                ToastUtils.showLong(errorPacket.toString());
            }
        });
        dpldCache.tcpClient.connect();
        btnSaveConfig.setOnClickListener(v -> {
            try {
                FeedbackUtil.getInstance().doFeedback();
                GXA4002DaqConfig newConfig = readConfigFromView();
                saveConfig(newConfig);
                Toast.makeText(this, "配置已保存", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnBuildBytes.setOnClickListener(v -> {
            FeedbackUtil.getInstance().doFeedback();
            try {
                GXA4002DaqConfig config_send = readConfigFromView();

                //   byte[] data = config1.toByteArray();
                config_send.DdsFreq = (long) ((4294967296.0/2000000)* config_send.DdsFreq);
                config_send.ConfigCrc = 0;

                // 转成字节数组
                byte[] data_temp = config_send.toByteArray();

                // 对前108字节计算CRC
                int crc = Crc16.calc(data_temp, 0, 108);

                Log.d("CRC", "crc dec = " + crc);
                Log.d("CRC", "crc hex = " + String.format("%04X", crc));

                // 写回配置
                config_send.ConfigCrc = crc & 0xFFFF;
                byte[] data_send = config_send.toByteArray();
                dpldCache.tcpClient.send(TcpClient.sendFrame(203,data_send));
                Log.d(TAG, "配置字节长度：" + data_send.length);
                Log.d(TAG, "配置HEX：" + bytesToHex(data_send));
               // Toast.makeText(this, "已生成字节数组，长度：" + data_send.length, Toast.LENGTH_SHORT).show();
                // TcpClient.send(data_send);
                /*
                 * 这里可以继续调用你的TCP发送方法，例如：
                 *
                 * tcpClient.send(data);
                 */

            } catch (Exception e) {
                Toast.makeText(this, "生成失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            dpldCache.tcpClient.disconnect();
        } catch (Exception ex) {
            ToastUtils.showLong(ex.getLocalizedMessage());
        }
    }
    private void initViews() {
        spAmp = findViewById(R.id.spAmp);
        spDaqMode = findViewById(R.id.spDaqMode);
        spDataProcessMethod = findViewById(R.id.spDataProcessMethod);
        spDdsPhase = findViewById(R.id.spDdsPhase);

        edtPreTriggerPoints = findViewById(R.id.edtPreTriggerPoints);
        edtDaqTimes = findViewById(R.id.edtDaqTimes);
        edtDaqLength = findViewById(R.id.edtDaqLength);
        edtFrequence = findViewById(R.id.edtFrequence);
        edtTriggerVoltage = findViewById(R.id.edtTriggerVoltage);
        edtDelayPoints = findViewById(R.id.edtDelayPoints);
        edtDdsFreq = findViewById(R.id.edtDdsFreq);
        edtDdsPoints = findViewById(R.id.edtDdsPoints);
        edtDdsAmp = findViewById(R.id.edtDdsAmp);
        edtSendInterval = findViewById(R.id.edtSendInterval);
        edtAmpOffset = findViewById(R.id.edtAmpOffset);
        edtDcOffset = findViewById(R.id.edtDcOffset);
        edtSensitivity = findViewById(R.id.edtSensitivity);
        edtConfigCrc = findViewById(R.id.edtConfigCrc);

        rgUsedChn = findViewById(R.id.rgUsedChn);
        rbCh1 = findViewById(R.id.rbCh1);
        rbCh2 = findViewById(R.id.rbCh2);

        btnSaveConfig = findViewById(R.id.btnSaveConfig);
        btnBuildBytes = findViewById(R.id.btnBuildBytes);
    }

    private void initSpinners() {
        String[] ampItems = {
                "0x00 - 1倍",
                "0x01 - 10倍",
                "0x02 - 100倍",
                "0x03 - 1000倍",
                "0x04 - 10000倍"
        };

        String[] daqModeItems = {
                "0x00 - 自由采样",
                "0x01 - 定长采样",
                "0x02 - 触发并自由采样",
                "0x03 - 触发并定长采样",
                "0x04 - 恒流同步触发采样",
                "0x05 - CH1触发采样",
                "0x06 - CH2触发采样"
        };
        String[] processItems = {
                "0x00 - 两次相加后平均",
                "0x01 - 其他算法"
        };
        String[] ddsPhaseItems = {
                "0 - 正弦波",
                "1 - 脉冲波"
        };
        setSpinnerAdapter(spAmp, ampItems);
        setSpinnerAdapter(spDaqMode, daqModeItems);
        setSpinnerAdapter(spDataProcessMethod, processItems);
        setSpinnerAdapter(spDdsPhase, ddsPhaseItems);
    }

    private void setSpinnerAdapter(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                items
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private GXA4002DaqConfig loadConfig() {
        SharedPreferences sp = getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_CONFIG, null);
        if (json == null || json.trim().isEmpty()) {
            return createDefaultConfig();
        }
        try {
            GXA4002DaqConfig config = gson.fromJson(json, GXA4002DaqConfig.class);
            if (config.AmpOffset == null || config.AmpOffset.length != 6) {
                config.AmpOffset = new float[6];
            }
            if (config.DcOffset == null || config.DcOffset.length != 8) {
                config.DcOffset = new float[8];
            }
            if (config.Sensitivity == null || config.Sensitivity.length != 2) {
                config.Sensitivity = new float[]{1.0f, 1.0f};
            }
            return config;
        } catch (Exception e) {
            return createDefaultConfig();
        }
    }

    private void saveConfig(GXA4002DaqConfig config) {
        String json = gson.toJson(config);
        getSharedPreferences(SP_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CONFIG, json)
                .apply();
    }

    private GXA4002DaqConfig createDefaultConfig() {
        GXA4002DaqConfig config = new GXA4002DaqConfig();
        config.Amp = 0x00;
        config.PreTrigerPoints = 50;
        config.DaqMode = 0x01;
        config.DataProcessMethod = 0x00;
        config.DaqTimes = 1;
        config.DaqLength = 1024;
        config.Frequence = 1000000;
        config.TrigerVoltage = 100.0f;
        config.DelayPoints = 0;
        config.DdsFreq = 1000;
        config.DdsPhase = 1;
        config.DdsPoints = 20;
        config.DdsAmp = 50000;
        config.UsedChn = 1;
        config.SendInterval = 5;
        config.rev2 = 0;
        config.rev3 = 0;
        config.AmpOffset = new float[]{0, 0, 0, 0, 0, 0};
        config.DcOffset = new float[]{0, 0, 0, 0, 0, 0, 0, 0};
        config.Sensitivity = new float[]{0, 0};
        config.ConfigCrc = 0;
        return config;
    }

    private void showConfig(GXA4002DaqConfig config) {
        spAmp.setSelection(safeSpinnerIndex(config.Amp, 0, 3));
        spDaqMode.setSelection(safeSpinnerIndex(config.DaqMode, 0, 6));
        spDataProcessMethod.setSelection(safeSpinnerIndex(config.DataProcessMethod, 0, 1));
        spDdsPhase.setSelection(config.DdsPhase == 1 ? 1 : 0);
        edtPreTriggerPoints.setText(String.valueOf(config.PreTrigerPoints));
        edtDaqTimes.setText(String.valueOf(config.DaqTimes));
        edtDaqLength.setText(String.valueOf(config.DaqLength));
        edtFrequence.setText(String.valueOf(config.Frequence));
        edtTriggerVoltage.setText(String.valueOf(config.TrigerVoltage));
        edtDelayPoints.setText(String.valueOf(config.DelayPoints));
        edtDdsFreq.setText(String.valueOf(config.DdsFreq));
        edtDdsPoints.setText(String.valueOf(config.DdsPoints));
        edtDdsAmp.setText(String.valueOf(config.DdsAmp));
        edtSendInterval.setText(String.valueOf(config.SendInterval));
        if (config.UsedChn == 1) {
            rbCh1.setChecked(true);
        } else {
            rbCh2.setChecked(true);
        }
        edtAmpOffset.setText(floatArrayToText(config.AmpOffset));
        edtDcOffset.setText(floatArrayToText(config.DcOffset));
        edtSensitivity.setText(floatArrayToText(config.Sensitivity));
        edtConfigCrc.setText(String.valueOf(config.ConfigCrc));
    }

    private int safeSpinnerIndex(int value, int min, int max) {
        if (value < min || value > max) {
            return min;
        }
        return value;
    }

    private float [] Amps = {1,10,100,1000,10000};
    private GXA4002DaqConfig readConfigFromView() {
        GXA4002DaqConfig config = new GXA4002DaqConfig();
        config.Amp = spAmp.getSelectedItemPosition();
        config.Amp_float =Amps[ spAmp.getSelectedItemPosition()];
        config.PreTrigerPoints = readInt(edtPreTriggerPoints, "预触发点数");
        config.DaqMode = spDaqMode.getSelectedItemPosition();
        config.DataProcessMethod = spDataProcessMethod.getSelectedItemPosition();
        config.DaqTimes = readInt(edtDaqTimes, "采集次数");
        config.DaqLength = readInt(edtDaqLength, "采样长度");
        if (config.DaqTimes < 1 || config.DaqTimes > 200) {
            throw new IllegalArgumentException("采集次数范围应为1~200");
        }
        if (config.DaqLength < 1 || config.DaqLength > 8192) {
            throw new IllegalArgumentException("采样长度范围应为1~8192");
        }
        config.Frequence = readLong(edtFrequence, "采样率");
        config.TrigerVoltage = readFloat(edtTriggerVoltage, "触发电压");
        config.DelayPoints = readLong(edtDelayPoints, "延迟点数");
        config.DdsFreq =readLong(edtDdsFreq, "DDS频率");// (UInt32)(4294967296.0 / 2000000 * UInt32.Parse(tb_ddsfreq.Text));
        config.DdsPhase = spDdsPhase.getSelectedItemPosition();
        config.DdsPoints = readLong(edtDdsPoints, "DDS点数");
        config.DdsAmp = readLong(edtDdsAmp, "DDS幅度");
        config.UsedChn = rbCh1.isChecked() ? 1 : 2;
        config.SendInterval = readInt(edtSendInterval, "发送间隔");
        config.rev2 = 0;
        config.rev3 = 0;
        config.AmpOffset = readFloatArray(edtAmpOffset, 6, "AmpOffset");
        config.DcOffset = readFloatArray(edtDcOffset, 8, "DcOffset");
        config.Sensitivity = readFloatArray(edtSensitivity, 2, "Sensitivity");
        config.ConfigCrc = readLong(edtConfigCrc, "ConfigCrc");
        return config;
    }

    private int readInt(EditText editText, String name) {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(name + "不能为空");
        }
        return Integer.parseInt(text);
    }

    private long readLong(EditText editText, String name) {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(name + "不能为空");
        }
        return Long.parseLong(text);
    }

    private float readFloat(EditText editText, String name) {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(name + "不能为空");
        }
        return Float.parseFloat(text);
    }

    private float[] readFloatArray(EditText editText, int size, String name) {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(name + "不能为空");
        }
        String[] parts = text.split(",");
        if (parts.length != size) {
            throw new IllegalArgumentException(name + "必须填写" + size + "个数值");
        }
        float[] values = new float[size];
        for (int i = 0; i < size; i++) {
            values[i] = Float.parseFloat(parts[i].trim());
        }
        return values;
    }

    private String floatArrayToText(float[] array) {
        if (array == null || array.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(",");
            }
        }
        return sb.toString();
    }

    private String bytesToHex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }
}