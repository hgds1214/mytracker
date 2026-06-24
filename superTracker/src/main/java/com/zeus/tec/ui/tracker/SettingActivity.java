package com.zeus.tec.ui.tracker;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;

import androidx.appcompat.widget.SwitchCompat;

import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.databinding.ActivitySettingBinding;
import com.zeus.tec.ui.base.BaseActivity;
import com.zeus.tec.ui.tracker.config.SystemConfig;
import com.zeus.tec.model.utils.FeedbackUtil;

public class SettingActivity extends BaseActivity {
    private ActivitySettingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivitySettingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.ivBack.setOnClickListener(v -> {
            FeedbackUtil.getInstance().doFeedback();
            finish();
        });

        binding.tvCancel.setOnClickListener( v->{
            FeedbackUtil.getInstance().doFeedback();
            finish();
        });
        binding.tvOk.setOnClickListener( v->{
            FeedbackUtil.getInstance().doFeedback();
            saveInfo();
        });
        SwitchCompat switchCompat = binding.oldProtocolSwitch;
        switchCompat.setOnClickListener(v -> {
            FeedbackUtil.getInstance().doFeedback();
            SharedPreferences sharedPreferences = getSharedPreferences("user",MODE_PRIVATE);
            SharedPreferences.Editor editor = sharedPreferences.edit();
            if (switchCompat.isChecked()){
                boolean isOldProtocol=false;
                editor.putBoolean("Old_Protocol",isOldProtocol);
            }else {
                boolean isOldProtocol=true;
                editor.putBoolean("Old_Protocol",isOldProtocol);
            }

        });
        binding.wireOrBleSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                FeedbackUtil.getInstance().doFeedback();
                SharedPreferences sharedPreferences = getSharedPreferences("user",MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putBoolean("isBLE",isChecked);
                editor.apply();
            }
        });
        binding.edtVol.setText(String.valueOf(SystemConfig.getVolThreshHold()));
        SharedPreferences sharedPreferences = getSharedPreferences("user",MODE_PRIVATE);
        isBLE = sharedPreferences.getBoolean("isBLE",false);
        binding.wireOrBleSwitch.setChecked(isBLE);
    }

    private boolean isBLE = false;
    private void saveInfo() {
        float vol = 0;
        try {
            vol = Float.parseFloat(binding.edtVol.getText().toString());
            if ( vol <= 0) {
                ToastUtils.showLong("请输入有效的数值");
                return;
            }
        }catch (Exception e) {
            ToastUtils.showLong("请输入有效的数值");
            return;
        }
        SystemConfig.setsVolThreashHold(vol);
        finish();
    }
}