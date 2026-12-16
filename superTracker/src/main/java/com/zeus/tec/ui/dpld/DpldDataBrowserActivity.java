package com.zeus.tec.ui.dpld;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.ProjectGroup;
import com.zeus.tec.ui.dpld.utils.BrowserListItem;
import com.zeus.tec.ui.dpld.utils.CMD;
import com.zeus.tec.ui.dpld.utils.DataBrowserManager;
import com.zeus.tec.ui.dpld.utils.DataRecordAdapter;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.ui.dpld.utils.ProjectGroupAdapter;
import com.zeus.tec.ui.dpld.utils.TcpClient;
import com.zeus.tec.ui.dpld.utils.ZipUtils;
import com.zeus.tec.ui.leida.util.IOtool;
import com.zeus.tec.util.ConfirmDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DpldDataBrowserActivity extends AppCompatActivity {

    private RecyclerView rvDataRecords;
    private EditText etSearch;
    private TextView tvRecordCount;

    //private DataRecordAdapter adapter;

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
        //adapter = new DataRecordAdapter();
        context = this;
        initRecyclerView();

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
    ///
    private ProjectGroupAdapter adapter;
    private List<ProjectGroup> allGroups = new ArrayList<>();

    private void initRecyclerView() {
        RecyclerView recyclerView =
                findViewById(R.id.rvDataRecords);
        adapter = new ProjectGroupAdapter();
        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );
        recyclerView.setAdapter(adapter);
        adapter.setOnRecordActionListener(
                new ProjectGroupAdapter.OnRecordActionListener() {

                    @Override
                    public void onView(DataRecord record) {
                        openRecord(record);
                    }

                    @Override
                    public void onUpload(DataRecord record) {
                        uploadRecord(record);
                    }
                    @Override
                    public void onShare(DataRecord record) {
                        shareData(record);
                    }


                    @Override
                    public void onDelete(DataRecord record) {
                        showDeleteRecordDialog(record);
                    }

                    @Override
                    public void onProjectDetail(ProjectGroup group) {
                        showProjectDetail(group);
                    }

                    @Override
                    public void onProjectUpload(ProjectGroup group) {
                        showUploadProjectDialog(group);
                    }

                    @Override
                    public void onProjectExport(ProjectGroup group) {
                        exportProject(group);
                    }

                    @Override
                    public void onProjectDelete(ProjectGroup group) {
                        showDeleteProjectDialog(group);
                    }
                }
        );
    }
    ///
    private List<BrowserListItem> buildDisplayList(
            List<ProjectGroup> groups) {
        List<BrowserListItem> displayItems = new ArrayList<>();
        for (ProjectGroup group : groups) {
            displayItems.add(BrowserListItem.project(group));
            if (group.isExpanded()) {
                for (DataRecord record : group.getRecords()) {
                    displayItems.add(BrowserListItem.record(record));
                }
            }
        }
        return displayItems;
    }

    private void loadData() {
        List<DataRecord> records =
                DataBrowserManager.scan(dataRootDir);
        allGroups =
                DataBrowserManager.groupByProject(records);
        adapter.setData(allGroups);
        int projectCount = allGroups.size();
        int recordCount = records.size();
        tvRecordCount.setText(
                projectCount + "个项目 · "
                        + recordCount + "组数据"
        );
    }

//    private void loadData() {
//
//        allRecords = DataBrowserManager.scan(dataRootDir);
//        List<ProjectGroup> projectGroups =
//                DataBrowserManager.groupByProject(allRecords);
//        var a = buildDisplayList(projectGroups);
//        adapter.setData(allRecords);
//
//        tvRecordCount.setText(allRecords.size() + " 组数据");
//    }

    private void filterData(String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            adapter.setData(allGroups);
            return;
        }

        String key = keyword.trim().toLowerCase();

        List<ProjectGroup> filteredGroups = new ArrayList<>();

        for (ProjectGroup sourceGroup : allGroups) {

            boolean projectMatched =
                    sourceGroup.getProjectName()
                            .toLowerCase()
                            .contains(key);

            ProjectGroup targetGroup =
                    new ProjectGroup(sourceGroup.getProjectName());

            targetGroup.setExpanded(true);

            if (projectMatched) {

                targetGroup.getRecords()
                        .addAll(sourceGroup.getRecords());

            } else {

                for (DataRecord record :
                        sourceGroup.getRecords()) {

                    String borehole =
                            record.boreholeNo == null
                                    ? ""
                                    : record.boreholeNo.toLowerCase();

                    if (borehole.contains(key)) {
                        targetGroup.getRecords().add(record);
                    }
                }
            }

            if (!targetGroup.getRecords().isEmpty()) {
                filteredGroups.add(targetGroup);
            }
        }

        adapter.setData(filteredGroups);
    }


    private void openRecord(DataRecord record) {

        // 后续这里可以跳转到波形详情页
        Toast.makeText(
                this,
                "打开：" + record.projectName + " / " + record.boreholeNo,
                Toast.LENGTH_SHORT
        ).show();
        dpldCache.dpldProjectInfo = record.projectInfo;
        dpldCache.dpldDrillFilePath = record.projectInfoPath.replace(File.separator+"projectInfo.json","");
        var rawDataStr = IOtool.ReadLine(record.rawDataPath);
        int size = rawDataStr.size()>5?5:rawDataStr.size();
        float [][] rawdata = new float[size][];
        for (int i = 0; i < size; i++) {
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
       // finish();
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

    private void shareData (DataRecord record){

        File projectDir = new File( record.rawDataPath.replace("/rawData.csv",""));
        File exportDir = new File(
                getExternalFilesDir(null),
                "Export"
        );

        deleteAllFiles(exportDir.getPath());
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            Toast.makeText(this, "无法创建导出目录", Toast.LENGTH_SHORT).show();
            return;
        }
        File zipFile = new File(
                exportDir,
                safeFileName(record.projectName)
                        + "_"
                        + System.currentTimeMillis()
                        + ".zip"
        );
       // File zipFile = new File()
        new Thread(() -> {
            boolean success = ZipUtils.zipDirectory(
                    projectDir,
                    zipFile
            );
            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(
                            this,
                            "项目已导出：\n" + zipFile.getAbsolutePath(),
                            Toast.LENGTH_LONG
                    ).show();
                    try {
                        Uri uri ;
                        if (Build.VERSION.SDK_INT >= 24) {
                            uri = FileProvider.getUriForFile(this, "com.zeus.tec.fileprovider", zipFile);
                            grantUriPermission(getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                            LogUtils.e(uri);

                        } else {
                            uri = Uri.fromFile(zipFile);
                        }
                        Intent intent = new Intent();
                        intent.setAction(Intent.ACTION_SEND);
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        intent.setType("application/octet-stream");
                        startActivity(Intent.createChooser(intent, "分享到") );
                    }
                    catch (Exception ex)
                    {
                        ToastUtils.showLong(ex.getLocalizedMessage());
                    }

                } else {

                    Toast.makeText(
                            this,
                            "项目导出失败",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });

        }).start();
    }

    public static void deleteAllFiles(String directoryPath) {
        File dir = new File(directoryPath);
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        file.delete(); // 删除文件
                    } else if (file.isDirectory()) {
                        deleteAllFiles(file.getAbsolutePath()); // 递归删除子目录
                    }
                }
            }
        }
    }


    private void showProjectDetail(ProjectGroup group) {

        long totalSize = group.getTotalSize();

        int totalCount = group.getRecords().size();
        int completeCount = group.getCompleteCount();
        int incompleteCount = totalCount - completeCount;

        StringBuilder boreholes = new StringBuilder();

        for (DataRecord record : group.getRecords()) {

            boreholes.append("• ")
                    .append(record.boreholeNo)
                    .append("    ")
                    .append(record.getSizeText())
                    .append("\n");
        }

        String message =
                "项目名称：" + group.getProjectName() + "\n\n"
                        + "钻孔数量：" + totalCount + "\n"
                        + "完整数据：" + completeCount + "\n"
                        + "异常数据：" + incompleteCount + "\n"
                        + "数据总量：" + formatFileSize(totalSize) + "\n\n"
                        + "钻孔列表：\n"
                        + boreholes;

        new AlertDialog.Builder(this)
                .setTitle("项目概况")
                .setMessage(message)
                .setPositiveButton("确定", null)
                .show();
    }

    private String formatFileSize(long bytes) {

        if (bytes <= 0) {
            return "0 KB";
        }

        double kb = bytes / 1024.0;

        if (kb < 1024) {
            return String.format(
                    Locale.getDefault(),
                    "%.1f KB",
                    kb
            );
        }

        double mb = kb / 1024.0;

        if (mb < 1024) {
            return String.format(
                    Locale.getDefault(),
                    "%.2f MB",
                    mb
            );
        }

        return String.format(
                Locale.getDefault(),
                "%.2f GB",
                mb / 1024.0
        );
    }
    private void showUploadProjectDialog(ProjectGroup group) {

        int completeCount = group.getCompleteCount();

        new AlertDialog.Builder(this)
                .setTitle("上传项目")
                .setMessage(
                        "确定上传项目“"
                                + group.getProjectName()
                                + "”吗？\n\n"
                                + "将上传 "
                                + completeCount
                                + " 组完整钻孔数据。"
                )
                .setNegativeButton("取消", null)
                .setPositiveButton("开始上传", (dialog, which) -> {
                    uploadProject(group);
                })
                .show();
    }
    private void showDeleteProjectDialog(ProjectGroup group) {

        new AlertDialog.Builder(this)
                .setTitle("删除整个项目")
                .setMessage(
                        "即将删除项目“"
                                + group.getProjectName()
                                + "”及其 "
                                + group.getRecords().size()
                                + " 个钻孔的全部数据。\n\n"
                                + "此操作无法恢复，确定继续吗？"
                )
                .setNegativeButton("取消", null)
                .setPositiveButton("确认删除", (dialog, which) -> {
                    deleteProject(group);
                })
                .show();
    }
    private void deleteProject(ProjectGroup group) {
        if (group.getRecords().isEmpty()) {
            return;
        }
        DataRecord firstRecord = group.getRecords().get(0);
        File boreholeDir = null;
        if (firstRecord.rawDataPath != null) {
            boreholeDir = new File(firstRecord.rawDataPath).getParentFile();
        } else if (firstRecord.projectInfoPath != null) {
            boreholeDir = new File(firstRecord.projectInfoPath).getParentFile();
        }
        if (boreholeDir == null) {
            Toast.makeText(this, "无法确定项目目录", Toast.LENGTH_SHORT).show();
            return;
        }
        File projectDir = boreholeDir.getParentFile();
        if (projectDir == null || !projectDir.exists()) {
            Toast.makeText(this, "项目目录不存在", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean success = deleteDir(projectDir);
        if (success) {
            Toast.makeText(
                    this,
                    "项目删除成功",
                    Toast.LENGTH_SHORT
            ).show();
            loadData();
        } else {
            Toast.makeText(
                    this,
                    "部分文件删除失败",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void uploadProject(ProjectGroup group) {

        List<DataRecord> uploadRecords = new ArrayList<>();
        for (DataRecord record : group.getRecords()) {

            if (record.hasRawData && record.hasProjectInfo) {
                uploadRecords.add(record);
            }
        }
        if (uploadRecords.isEmpty()) {

            Toast.makeText(
                    this,
                    "该项目没有完整数据",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }
        Toast.makeText(
                this,
                "开始上传，共 " + uploadRecords.size() + " 组数据",
                Toast.LENGTH_SHORT
        ).show();
        /*
         * 后续建议交给 WorkManager：
         *
         * 1. 逐个上传 rawdata.dat
         * 2. 上传 projectInfo.json
         * 3. 上传现场照片
         * 4. 更新本地上传状态
         */
    }
    Context context;
    private void showDeleteRecordDialog(DataRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("删除钻孔数据")
                .setMessage(
                        "确定删除钻孔“"
                                + record.boreholeNo
                                + "”的全部本地数据吗？\n\n"
                                + "删除后无法恢复。"
                )
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    deleteRecord(record);
                })
                .show();
    }
    private void deleteRecord(DataRecord record) {
        ConfirmDialog.show(
                this,
                "提示信息",
                "确定要删除数据吗？",
                "确认后将删除原始数据。",
                new ConfirmDialog.Callback() {
                    @Override
                    public void onConfirm() {
                        File boreholeDir = new File(record.rawDataPath).getParentFile();
                        if (boreholeDir == null || !boreholeDir.exists()) {
                            Toast.makeText(context, "目录不存在", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        boolean success = deleteDir(boreholeDir);
                        if (success) {
                            Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show();
                            loadData();
                        } else {
                            Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onCancel() {
                        // 点击“否”
                    }
                }
        );
    }
    private boolean deleteDir(File file) {

        if (file == null || !file.exists()) {
            return true;
        }

        boolean success = true;

        if (file.isDirectory()) {

            File[] children = file.listFiles();

            if (children != null) {

                for (File child : children) {

                    if (!deleteDir(child)) {
                        success = false;
                    }
                }
            }
        }

        return file.delete() && success;
    }

    private void exportProject(ProjectGroup group) {

        if (group.getRecords().isEmpty()) {
            Toast.makeText(this, "项目没有数据", Toast.LENGTH_SHORT).show();
            return;
        }

        DataRecord firstRecord = group.getRecords().get(0);

        File boreholeDir =
                new File(firstRecord.rawDataPath).getParentFile();

        if (boreholeDir == null) {
            Toast.makeText(this, "无法找到项目目录", Toast.LENGTH_SHORT).show();
            return;
        }

        File projectDir = boreholeDir.getParentFile();

        if (projectDir == null || !projectDir.exists()) {
            Toast.makeText(this, "项目目录不存在", Toast.LENGTH_SHORT).show();
            return;
        }

        File exportDir = new File(
                getExternalFilesDir(null),
                "Export"
        );
        deleteAllFiles(exportDir.getPath());
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            Toast.makeText(this, "无法创建导出目录", Toast.LENGTH_SHORT).show();
            return;
        }

        File zipFile = new File(
                exportDir,
                safeFileName(group.getProjectName())
                        + "_"
                        + System.currentTimeMillis()
                        + ".zip"
        );

        new Thread(() -> {

            boolean success = ZipUtils.zipDirectory(
                    projectDir,
                    zipFile
            );

            runOnUiThread(() -> {

                if (success) {

                    Toast.makeText(
                            this,
                            "项目已导出：\n" + zipFile.getAbsolutePath(),
                            Toast.LENGTH_LONG
                    ).show();
                    try {
                        Uri uri ;
                        if (Build.VERSION.SDK_INT >= 24) {
                            uri = FileProvider.getUriForFile(this, "com.zeus.tec.fileprovider", zipFile);
                            grantUriPermission(getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                            LogUtils.e(uri);

                        } else {
                            uri = Uri.fromFile(zipFile);
                        }
                        Intent intent = new Intent();
                        intent.setAction(Intent.ACTION_SEND);
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        intent.setType("application/octet-stream");
                        startActivity(Intent.createChooser(intent, "分享到"));
                    }
                    catch (Exception ex)
                    {
                        ToastUtils.showLong(ex.getLocalizedMessage());
                    }

                } else {

                    Toast.makeText(
                            this,
                            "项目导出失败",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });

        }).start();
    }
    private String safeFileName(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            return "未命名项目";
        }

        return fileName.replaceAll(
                "[\\\\/:*?\"<>|]",
                "_"
        );
    }
//    private boolean deleteDir(File dir) {
//
//        if (dir == null || !dir.exists()) {
//            return true;
//        }
//
//        if (dir.isDirectory()) {
//
//            File[] files = dir.listFiles();
//
//            if (files != null) {
//                for (File file : files) {
//                    deleteDir(file);
//                }
//            }
//        }
//
//        return dir.delete();
//    }
}