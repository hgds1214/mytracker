package com.zeus.tec.ui.dpld;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.blankj.utilcode.util.PathUtils;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.ui.dpld.utils.DataBrowserManager;
import com.zeus.tec.ui.dpld.utils.DataRecordAdapter;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.ui.leida.util.IOtool;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DpldDataBrowserActivity extends AppCompatActivity {

    private RecyclerView rvDataRecords;
    private EditText etSearch;
    private TextView tvRecordCount;

    private DataRecordAdapter adapter;

    private List<DataRecord> allRecords = new ArrayList<>();

    private File dataRootDir;

    private DpldCache dpldCache ;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dpld_data_browser);

        rvDataRecords = findViewById(R.id.rvDataRecords);
        etSearch = findViewById(R.id.etSearch);
        tvRecordCount = findViewById(R.id.tvRecordCount);
        dpldCache = DpldCache.newInstance();
        adapter = new DataRecordAdapter();

        rvDataRecords.setLayoutManager(new LinearLayoutManager(this));
        rvDataRecords.setAdapter(adapter);

        adapter.setOnRecordActionListener(new DataRecordAdapter.OnRecordActionListener() {
            @Override
            public void onView(DataRecord record) {
                openRecord(record);

            }

            @Override
            public void onUpload(DataRecord record) {
                uploadRecord(record);
            }

            @Override
            public void onDelete(DataRecord record) {
                deleteRecord(record);
            }
        });

        // 这里改成你的实际根目录

//        dataRootDir = new File(
//                Environment.getExternalStorageDirectory(),
//                "SuperTrackerData"
//        );

        dataRootDir = new File(PathUtils.getExternalAppFilesPath() + File.separator + "dpld");
        loadData();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterData(s.toString());
            }

            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadData() {

        allRecords = DataBrowserManager.scan(dataRootDir);

        adapter.setData(allRecords);

        tvRecordCount.setText(allRecords.size() + " 组数据");
    }

    private void filterData(String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            adapter.setData(allRecords);
            tvRecordCount.setText(allRecords.size() + " 组数据");
            return;
        }

        keyword = keyword.trim().toLowerCase();

        List<DataRecord> filtered = new ArrayList<>();

        for (DataRecord record : allRecords) {

            String project = record.projectName == null ? "" : record.projectName.toLowerCase();
            String borehole = record.boreholeNo == null ? "" : record.boreholeNo.toLowerCase();

            if (project.contains(keyword) || borehole.contains(keyword)) {
                filtered.add(record);
            }
        }

        adapter.setData(filtered);

        tvRecordCount.setText(filtered.size() + " 组数据");
    }

    private void openRecord(DataRecord record) {

        // 后续这里可以跳转到波形详情页
        Toast.makeText(
                this,
                "打开：" + record.projectName + " / " + record.boreholeNo,
                Toast.LENGTH_SHORT
        ).show();
        dpldCache.dpldProjectInfo = record.projectInfo;
        var rawDataStr = IOtool.ReadLine(record.rawDataPath);
        float [][] rawdata = new float[rawDataStr.size()][];
        for (int i = 0; i < rawDataStr.size(); i++) {
            var dataStr = rawDataStr.get(i).split(",");
            float [] ary = new float[dataStr.length];
            for (int j = 0; j < dataStr.length; j++) {
                ary[j] =Float.parseFloat(dataStr[j]);
            }
            rawdata[i] = ary;
        }
        dpldCache.rawDataArray = rawdata;
        Intent intent  = new Intent(this,DpldDataCollectActivity.class);
        intent.putExtra("rawDataPath", record.rawDataPath);
        finish();
        startActivity(intent);
        // 示例：
        // Intent intent = new Intent(this, WaveformDetailActivity.class);
        // intent.putExtra("rawDataPath", record.rawDataPath);
        // intent.putExtra("projectInfoPath", record.projectInfoPath);
        // startActivity(intent);
    }

    private void uploadRecord(DataRecord record) {

        if (!record.hasRawData || !record.hasProjectInfo) {
            Toast.makeText(this, "数据不完整，无法上传", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "准备上传：" + record.boreholeNo, Toast.LENGTH_SHORT).show();

        // 后续接你的云端上传逻辑：
        // 1. 上传 rawdata.dat 到 OSS
        // 2. 上传 projectInfo.json
        // 3. 保存项目记录到 SpringBoot
    }

    private void deleteRecord(DataRecord record) {

        File boreholeDir = new File(record.rawDataPath).getParentFile();

        if (boreholeDir == null || !boreholeDir.exists()) {
            Toast.makeText(this, "目录不存在", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success = deleteDir(boreholeDir);

        if (success) {
            Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();
            loadData();
        } else {
            Toast.makeText(this, "删除失败", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean deleteDir(File dir) {

        if (dir == null || !dir.exists()) {
            return true;
        }

        if (dir.isDirectory()) {

            File[] files = dir.listFiles();

            if (files != null) {
                for (File file : files) {
                    deleteDir(file);
                }
            }
        }

        return dir.delete();
    }
}