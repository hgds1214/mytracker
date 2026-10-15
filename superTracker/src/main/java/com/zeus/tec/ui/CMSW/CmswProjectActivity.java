package com.zeus.tec.ui.CMSW;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.model.cmsw.CmswAnchorInfo;
import com.zeus.tec.model.cmsw.CmswProjectInfo;
import com.zeus.tec.ui.CMSW.util.CmswCache;
import com.zeus.tec.ui.leida.util.IOtool;

import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CmswProjectActivity extends Activity {

    private static final String SP_NAME = "cmsw_params";
    private static final String KEY_PROJECT_INFO = "project_info";

    private EditText etProjectName;
    private EditText etDetectLocation;
    private EditText etDetectCompany;
    private EditText etDetector;
    private Spinner spAnchorType;
    private Button btnSave;

    CmswCache cmswCache ;

    Gson gson = new Gson();
    private CmswProjectInfo projectInfo = new CmswProjectInfo();

    private final String[] anchorTypeNames = new String[]{
            "锚杆检测",
            "锚索检测"
    };

    // 对应 CmswProjectInfo.anchorType
    private final int[] anchorTypeValues = new int[]{
            0,
            2
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cmsw_project);
        bindViews();
        initSpinner();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.parseColor("#101B2D"));
        }
        cmswCache = CmswCache.newInstance();
        projectInfo = loadProjectInfo();
        showProjectInfo(projectInfo);
        btnSave.setOnClickListener(v -> saveProjectInfo());
    }

    private void bindViews() {
        etProjectName = findViewById(R.id.et_project_name);
        etDetectLocation = findViewById(R.id.et_detect_location);
        etDetectCompany = findViewById(R.id.et_detect_company);
        etDetector = findViewById(R.id.et_detector);
        spAnchorType = findViewById(R.id.sp_anchor_type);
        btnSave = findViewById(R.id.btn_save_project);
    }

    private void initSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                anchorTypeNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spAnchorType.setAdapter(adapter);
    }

    private void showProjectInfo(CmswProjectInfo info) {
        etProjectName.setText(info.projectName);
        etDetectLocation.setText(info.detectLocation);
        etDetectCompany.setText(info.detectCompany);
        etDetector.setText(info.detector);
        spAnchorType.setSelection(getAnchorTypePosition(info.anchorType));
    }

    private void saveProjectInfo() {
        String projectName = getText(etProjectName);
        if (TextUtils.isEmpty(projectName)) {
            Toast.makeText(this, "请输入项目名称", Toast.LENGTH_SHORT).show();
            return;
        }

        String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "cmsw";
        if (!FileUtils.createOrExistsDir(rootPath)) {
            LogUtils.e("创建文件失败：" + rootPath);
            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
           // return null;
        }
        //String projectName = cmswCache.cmswProjectInfo.projectName;
        // String projectRoot = rootPath + File.separator + sdf.format(new Date(System.currentTimeMillis()));
        String projectRoot = rootPath + File.separator + projectName;
        if (!FileUtils.createOrExistsDir(projectRoot)) {
            LogUtils.e("创建文件失败：" + projectRoot);
            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
            return ;
        }

        projectInfo.projectName = projectName;
        projectInfo.detectLocation = getText(etDetectLocation);
        projectInfo.detectCompany = getText(etDetectCompany);
        projectInfo.detector = getText(etDetector);
        int position = spAnchorType.getSelectedItemPosition();
        projectInfo.anchorType = anchorTypeValues[position];
        // 创建日期不显示。首次创建时写入，后续编辑不覆盖。

            projectInfo.detectDate = getCurrentDateTime();

        saveProjectInfoToSp(projectInfo);

        cmswCache.cmswProjectInfo = projectInfo;
        Toast.makeText(this, "项目信息已保存", Toast.LENGTH_SHORT).show();
        Intent result = new Intent(this, CmswAnchorInfoActivity.class);
        result.putExtra("anchorType", projectInfo.anchorType);
        setResult(RESULT_OK, result);
        startActivity(result);
    }

    private CmswProjectInfo loadProjectInfo() {
        SharedPreferences sp = getSharedPreferences(SP_NAME, MODE_PRIVATE);
        String json = sp.getString(KEY_PROJECT_INFO, "");
        CmswProjectInfo info = new CmswProjectInfo();
        if (TextUtils.isEmpty(json)) {
            return info;
        }
        try {
            JSONObject obj = new JSONObject(json);
            info.projectName = obj.optString("projectName", "");
            info.detectLocation = obj.optString("detectLocation", "");
            info.detectCompany = obj.optString("detectCompany", "");
            info.detector = obj.optString("detector", "");
            info.detectDate = obj.optString("detectDate", "");
            info.anchorType = obj.optInt("anchorType", 0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return info;
    }

    private void saveProjectInfoToSp(CmswProjectInfo info) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("projectName", info.projectName);
            obj.put("detectLocation", info.detectLocation);
            obj.put("detectCompany", info.detectCompany);
            obj.put("detector", info.detector);
            obj.put("detectDate", info.detectDate);
            obj.put("anchorType", info.anchorType);

            getSharedPreferences(SP_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PROJECT_INFO, obj.toString())
                    .apply();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    private int getAnchorTypePosition(int anchorType) {
        for (int i = 0; i < anchorTypeValues.length; i++) {
            if (anchorTypeValues[i] == anchorType) {
                return i;
            }
        }
        return 0;
    }

    private String getText(EditText editText) {
        return editText.getText().toString().trim();
    }

    private String getCurrentDateTime() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
                .format(new Date());
    }
}