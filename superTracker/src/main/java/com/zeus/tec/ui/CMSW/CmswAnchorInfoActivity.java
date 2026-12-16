package com.zeus.tec.ui.CMSW;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ThreadUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityCmswAnchorInfoBinding;
import com.zeus.tec.model.cmsw.CmswAnchorInfo;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.ProjectGroup;
import com.zeus.tec.ui.CMSW.util.CmswCache;
import com.zeus.tec.ui.base.BaseActivity;
import com.zeus.tec.ui.dpld.utils.DataBrowserManager;
import com.zeus.tec.ui.dpld.utils.ProjectGroupAdapter;

import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CmswAnchorInfoActivity extends BaseActivity {

    private static final String SP_NAME = "cmsw_params";
    private static final String KEY_ANCHOR_INFO_PREFIX = "anchor_info_type_";

    private TextView tvTitle;
    private TextView tvSubtitle;

    private TextView txAdhesionRegion;
    private Spinner spRockType;

    private EditText etAdhesion;
    private EditText etAnchorDiameter;
    private EditText etDrillDiameter;
    private EditText etAgentLength;
    private EditText etAgentDiameter;
    private EditText etRodSpeedWave;
    private EditText etAnchorSpeedWave;

    private EditText etExposedLength ;
    private EditText etDesignLength;
    private AnchorModelView anchorModelView;
    private Button btnSave;

    private CmswAnchorInfo anchorInfo = new CmswAnchorInfo();

    private final String[] rockTypeNames = new String[]{
            "煤层",
            "岩层"
    };

    // 对应 CmswAnchorInfo.rockFormationType
    private final int[] rockTypeValues = new int[]{
            0,
            1
    };

    CmswCache cmswCache;
    Context context ;
    ActivityCmswAnchorInfoBinding binding ;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCmswAnchorInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        bindViews();
        cmswCache = CmswCache.newInstance();
        context =this;
        initSpinner();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.parseColor("#101B2D"));
        }
        int projectAnchorType = getIntent().getIntExtra("anchorType", 0);
        int realAnchorType = convertProjectAnchorType(projectAnchorType);

        anchorInfo = loadAnchorInfo(realAnchorType);
        anchorInfo.anchorType = realAnchorType;

        updateTitle(realAnchorType);
        showAnchorInfo(anchorInfo);
        updateAnchorModel();
        initAnchorModelTextWatcher();
        btnSave.setOnClickListener(v -> saveAnchorInfo());
    }

    private void bindViews() {
        tvTitle = findViewById(R.id.tv_anchor_title);
        tvSubtitle = findViewById(R.id.tv_anchor_subtitle);
        spRockType = findViewById(R.id.sp_rock_type);
        txAdhesionRegion = findViewById(R.id.tx_adhesion_region);
        etAdhesion = findViewById(R.id.et_adhesion);
        etAnchorDiameter = findViewById(R.id.et_anchor_diameter);
        etDrillDiameter = findViewById(R.id.et_drill_diameter);
        etAgentLength = findViewById(R.id.et_agent_length);
        etAgentDiameter = findViewById(R.id.et_agent_diameter);
        etRodSpeedWave = findViewById(R.id.et_rod_speed_wave);
        etAnchorSpeedWave = findViewById(R.id.et_anchor_speed_wave);
        etExposedLength = findViewById(R.id.et_exposed_length);
        etDesignLength = findViewById(R.id.et_design_length);
        btnSave = findViewById(R.id.btn_save_anchor);
        anchorModelView = findViewById(R.id.anchor_model_view);
    }
    private void updateAnchorModel() {
        float totalLength = getEditFloat(etDesignLength, 2300f);

        // 暂时默认外露长度 150mm
        float exposedLength = getEditFloat(etExposedLength,50);

        // 如果你暂时没有锚固长度字段，可以先用锚固剂长度代替锚固长度
        float anchoringLength = cmswCache.calculateAnchorLength(
                getEditFloat(etAnchorDiameter,22),
                getEditFloat(etAgentLength, 800f),
                getEditFloat(etAgentDiameter, 23f),
                getEditFloat(etDrillDiameter, 28f)
                ) ;

        float freeLength = totalLength - exposedLength - anchoringLength;
        if (freeLength < 0) {
            freeLength = 0;
        }
        anchorInfo.calculateAnchorLength = anchoringLength;
        anchorModelView.setLengths(
                exposedLength,
                totalLength,
                freeLength,
                anchoringLength
        );
    }
    private void initAnchorModelTextWatcher() {
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateAnchorModel();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        };
        etDesignLength.addTextChangedListener(watcher);
        etAgentLength.addTextChangedListener(watcher);
        etExposedLength.addTextChangedListener(watcher);
        etDrillDiameter.addTextChangedListener(watcher);
        etAgentDiameter.addTextChangedListener(watcher);
        etAnchorDiameter.addTextChangedListener(watcher);
    }
    private float getEditFloat(EditText editText, float defaultValue) {
        try {
            String text = editText.getText().toString().trim();
            if (text.length() == 0) {
                return defaultValue;
            }
            return Float.parseFloat(text);
        } catch (Exception e) {
            return defaultValue;
        }
    }
    private void initSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                rockTypeNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRockType.setAdapter(adapter);
        spRockType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                if (i==0){
                    etAdhesion.setText("2.57");
                    txAdhesionRegion.setText("建议范围：1.5 - 3.5");
                }
                else {
                    etAdhesion.setText("4.78");
                    txAdhesionRegion.setText("建议范围：4.0 - 5.5");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });

    }

    private void updateTitle(int anchorType) {
        if (anchorType == 1) {
            tvTitle.setText("锚索参数设置");
            tvSubtitle.setText("当前检测类型：锚索");
        } else {
            tvTitle.setText("锚杆参数设置");
            tvSubtitle.setText("当前检测类型：锚杆");
        }
    }

    private void showAnchorInfo(CmswAnchorInfo info) {
        spRockType.setSelection(getRockTypePosition(info.rockFormationType));
        etAdhesion.setText(formatFloat(info.Adhesion));
        etAnchorDiameter.setText(formatFloat(info.anchorDiameter));
        etDrillDiameter.setText(formatFloat(info.drillDiameter));
        etAgentLength.setText(formatFloat(info.anchoringAgentLength));
        etAgentDiameter.setText(formatFloat(info.anchoringAgentDiameter));
        etRodSpeedWave.setText(formatFloat(info.rodSpeedWave));
        etAnchorSpeedWave.setText(formatFloat(info.anchorSpeedWave));
        etExposedLength.setText(formatFloat(info.exposedLength));
        etDesignLength.setText(formatFloat(info.designLength));
    }

    private void saveAnchorInfo() {
        int rockPosition = spRockType.getSelectedItemPosition();
        anchorInfo.rockFormationType = rockTypeValues[rockPosition];
        Float adhesion ;
        if (rockPosition==0){
            adhesion = getFloatInRange(etAdhesion, "粘结力", 1.5f, 3.5f);
            if (adhesion == null) return;
        }
        else {
            adhesion = getFloatInRange(etAdhesion, "粘结力", 4.0f, 5.5f);
            if (adhesion == null) return;
        }


        Float anchorDiameter = getFloatInRange(etAnchorDiameter, "锚杆直径", 1f, 100f);
        if (anchorDiameter == null) return;

        Float drillDiameter = getFloatInRange(etDrillDiameter, "钻孔直径", 1f, 300f);
        if (drillDiameter == null) return;

        Float agentLength = getFloatInRange(etAgentLength, "锚固剂长度", 1f, 9999f);
        if (agentLength == null) return;

        Float agentDiameter = getFloatInRange(etAgentDiameter, "锚固剂直径", 1f, 100f);
        if (agentDiameter == null) return;

        Float rodSpeedWave = getFloatInRange(etRodSpeedWave, "杆体波速", 1f, 9999f);
        if (rodSpeedWave == null) return;

        Float anchorSpeedWave = getFloatInRange(etAnchorSpeedWave, "锚固波速", 1f, 9999f);
        if (anchorSpeedWave == null) return;

        Float exposedLength = getFloatInRange(etExposedLength, "外露长度", 0f, 1000f);
        if (exposedLength == null) return;

        Float designLength = getFloatInRange(etDesignLength, "设计长度", 1f, 99999f);
        if (designLength == null) return;

        if (isShowLoading()) return;
        showLoading();
        ThreadUtils.executeByCached(new ThreadUtils.SimpleTask<CmswAnchorInfo>() {
            @Override
            public CmswAnchorInfo doInBackground() throws Throwable {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd-HHmmss");
                    String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "cmsw";
                    if (!FileUtils.createOrExistsDir(rootPath)) {
                        LogUtils.e("创建文件失败：" + rootPath);
                        ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                        return null;
                    }
                    String projectName = cmswCache.cmswProjectInfo.projectName;
                    // String projectRoot = rootPath + File.separator + sdf.format(new Date(System.currentTimeMillis()));
                    String projectRoot = rootPath + File.separator + projectName;
                    if (!FileUtils.createOrExistsDir(projectRoot)) {
                        LogUtils.e("创建文件失败：" + projectRoot);
                        ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                        return null;
                    }
                    cmswCache.cmswProjectFilePath = projectRoot;
                    anchorInfo.Adhesion = adhesion;
                    anchorInfo.anchorDiameter = anchorDiameter;
                    anchorInfo.drillDiameter = drillDiameter;
                    anchorInfo.anchoringAgentLength = agentLength;
                    anchorInfo.anchoringAgentDiameter = agentDiameter;
                    anchorInfo.rodSpeedWave = rodSpeedWave;
                    anchorInfo.anchorSpeedWave = anchorSpeedWave;
                    anchorInfo.exposedLength = exposedLength;
                    anchorInfo.designLength = designLength;
                    return anchorInfo;
                }catch (Exception e) {
                    e.printStackTrace();
                    ToastUtils.showLong("保存信息失败，请重试!");
                }
                return null;
            }
            @Override
            public void onSuccess(CmswAnchorInfo result) {
                // hideLoading();
                if (result != null) {
                    //进入虚拟采集
                    //saveLastInfo(result );
                    saveAnchorInfoToSp(result);
                    cmswCache.cmswAnchorInfo = result;

                   // String jsonDpldProjectInfo = gson.toJson(result);
                   // IOtool.saveText( dpldCache.dpldDrillFilePath+File.separator + "projectInfo.json",jsonDpldProjectInfo);
                    Intent intentBefore = getIntent();
                    if (intentBefore.getBooleanExtra("isSystem",false))
                    {
                        finish();
                    }
                    else {
                        Intent intent  = new Intent(context, CmswCollectActivity.class);
                        finish();
                        startActivity(intent);
                    }

                }
            }
        });
        Toast.makeText(this, "参数已保存", Toast.LENGTH_SHORT).show();
        Intent result = new Intent(this, CmswCollectActivity.class);
        result.putExtra("anchorType", anchorInfo.anchorType);
        setResult(RESULT_OK, result);
        finish();
    }

    private CmswAnchorInfo loadAnchorInfo(int anchorType) {
        SharedPreferences sp = getSharedPreferences(SP_NAME, MODE_PRIVATE);
        String json = sp.getString(getAnchorInfoKey(anchorType), "");
        CmswAnchorInfo info = new CmswAnchorInfo();
        info.anchorType = anchorType;
        if (TextUtils.isEmpty(json)) {
            return info;
        }
        try {
            JSONObject obj = new JSONObject(json);
            info.anchorType = obj.optInt("anchorType", anchorType);
            info.rockFormationType = obj.optInt("rockFormationType", 0);
            info.Adhesion = (float) obj.optDouble("Adhesion", 2.57);
            info.anchorDiameter = (float) obj.optDouble("anchorDiameter", 22);
            info.drillDiameter = (float) obj.optDouble("drillDiameter",28);
            info.anchoringAgentLength = (float) obj.optDouble("anchoringAgentLength", 800);
            info.anchoringAgentDiameter = (float) obj.optDouble("anchoringAgentDiameter", 23);
            info.rodSpeedWave = (float) obj.optDouble("rodSpeedWave", 5120);
            info.anchorSpeedWave = (float) obj.optDouble("anchorSpeedWave", 3800);
            info.exposedLength = (float) obj.optDouble("exposedLength",50);
            info.designLength = (float) obj.optDouble("designLength", 2300);
        } catch (Exception e)
        {
            e.printStackTrace();
        }
        return info;
    }

    private void saveAnchorInfoToSp(CmswAnchorInfo info)
    {
        try {
            JSONObject obj = new JSONObject();
            obj.put("anchorType", info.anchorType);
            obj.put("rockFormationType", info.rockFormationType);
            obj.put("Adhesion", info.Adhesion);
            obj.put("anchorDiameter", info.anchorDiameter);
            obj.put("drillDiameter",info.drillDiameter);
            obj.put("anchoringAgentLength", info.anchoringAgentLength);
            obj.put("anchoringAgentDiameter", info.anchoringAgentDiameter);
            obj.put("rodSpeedWave", info.rodSpeedWave);
            obj.put("anchorSpeedWave", info.anchorSpeedWave);
            obj.put("exposedLength",info.exposedLength);
            obj.put("designLength", info.designLength);
            getSharedPreferences(SP_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(getAnchorInfoKey(info.anchorType), obj.toString())
                    .apply();
        }
        catch (Exception e)
        {
            e.printStackTrace();
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    private String getAnchorInfoKey(int anchorType) {
        return KEY_ANCHOR_INFO_PREFIX + anchorType;
    }

    /**
     * CmswProjectInfo.anchorType:
     * 0 = 锚杆
     * 2 = 锚索
     *
     * CmswAnchorInfo.anchorType:
     * 0 = 锚杆
     * 1 = 锚索
     */
    private int convertProjectAnchorType(int projectAnchorType) {
        return projectAnchorType == 2 ? 1 : 0;
    }

    private int getRockTypePosition(int rockType) {
        for (int i = 0; i < rockTypeValues.length; i++) {
            if (rockTypeValues[i] == rockType) {
                return i;
            }
        }
        return 0;
    }

    private Float getFloatInRange(EditText editText, String name, float min, float max) {
        String text = editText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "请输入" + name, Toast.LENGTH_SHORT).show();
            editText.requestFocus();
            return null;
        }
        try {
            float value = Float.parseFloat(text);
            if (value < min || value > max) {
                Toast.makeText(
                        this,
                        name + "范围应为 " + formatFloat(min) + " - " + formatFloat(max),
                        Toast.LENGTH_SHORT
                ).show();
                editText.requestFocus();
                return null;
            }
            return value;
        } catch (Exception e) {
            Toast.makeText(this, name + "格式不正确", Toast.LENGTH_SHORT).show();
            editText.requestFocus();
            return null;
        }
    }

    private String formatFloat(float value) {
        if (value == (int) value) {
            return String.format(Locale.US, "%d", (int) value);
        }
        return String.format(Locale.US, "%.2f", value);
    }

    ///





}