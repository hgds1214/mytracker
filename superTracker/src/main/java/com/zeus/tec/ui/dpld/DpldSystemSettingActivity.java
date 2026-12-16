package com.zeus.tec.ui.dpld;

import static com.zeus.tec.model.dpld.GXA4002DaqConfig.loadConfig;
import static com.zeus.tec.model.dpld.GXA4002DaqConfig.saveConfig;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityDpldSystemSettingBinding;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.util.SPUtil;

public class DpldSystemSettingActivity extends AppCompatActivity {

    ActivityDpldSystemSettingBinding binding;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
       // EdgeToEdge.enable(this);
        binding = ActivityDpldSystemSettingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
       // setContentView(R.layout.activity_dpld_system_setting);
        gxa4002DaqConfig = GXA4002DaqConfig.loadConfig(getSharedPreferences(GXA4002DaqConfig.SP_NAME, Context.MODE_PRIVATE));
        initView();
        showConfig(gxa4002DaqConfig);
        binding.btnSaveParams.setOnClickListener(v -> {
            try {
                FeedbackUtil.getInstance().doFeedback();
                readConfigFromView();
                saveConfig(gxa4002DaqConfig,getSharedPreferences(GXA4002DaqConfig.SP_NAME, Context.MODE_PRIVATE));
                Toast.makeText(this, "配置已保存", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.tv_system_title).setOnClickListener(v -> {
            clickNumb++;
            if (clickNumb > 4) {
                FeedbackUtil.getInstance().doFeedback();
                clickNumb = 0;
                Intent intent  = new Intent(DpldSystemSettingActivity.this,GXA4002ConfigActivity.class);
                startActivity(intent);
            }
        });
       // binding.btnSaveParams.setOnClickListener(view -> saveConfig(gxa4002DaqConfig,getSharedPreferences(GXA4002DaqConfig.SP_NAME, Context.MODE_PRIVATE)));
    }
    private int clickNumb = 0;
    private void readConfigFromView() {
        gxa4002DaqConfig.DaqMode =rockTypeValues[binding.spTriggerMode.getSelectedItemPosition()] ;
        gxa4002DaqConfig.TrigerVoltage =Float.parseFloat(String.valueOf(binding.etTriggerVoltage.getText())) ;
        gxa4002DaqConfig.Amp_float =Float.parseFloat(String.valueOf(binding.etAdhesion.getText())) ;
        gxa4002DaqConfig.RodSpeedWave =Float.parseFloat(String.valueOf(binding.etRodSpeedWave.getText())) ;
        if (gxa4002DaqConfig.DaqMode==5){
            gxa4002DaqConfig.PreTrigerPoints =5;
        }
    }
    private void initView (){
        initSpinner();
        binding.etTriggerVoltage.setText(String.valueOf( gxa4002DaqConfig.TrigerVoltage));
        binding.etAdhesion.setText(String.valueOf(gxa4002DaqConfig.Amp_float));
        binding.etRodSpeedWave.setText(String.valueOf(gxa4002DaqConfig.RodSpeedWave));
    }
    private void showConfig(GXA4002DaqConfig config) {

        binding.spTriggerMode.setSelection(getAnchorTypePosition(config.DaqMode));

    }
    private void initSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                rockTypeNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spTriggerMode.setAdapter(adapter);
    }

    private final String[] rockTypeNames = new String[]{
            "自动触发",
            "锤击触发"
    };

    // 对应 CmswAnchorInfo.rockFormationType
    private final int[] rockTypeValues = new int[]{
            1,
            5
    };
    private int getAnchorTypePosition(int anchorType) {
        for (int i = 0; i < rockTypeValues.length; i++) {
            if (rockTypeValues[i] == anchorType) {
                return i;
            }
        }
        return 0;
    }
    private int safeSpinnerIndex(int value, int min, int max) {
        if (value < min || value > max) {
            return min;
        }
        return value;
    }
    GXA4002DaqConfig gxa4002DaqConfig ;
}