package com.zeus.tec.ui.GPR;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.zeus.tec.R; // 如工程 namespace 不同，请修改此处。
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** minSdk 21，Java 8。布局使用原生控件，文件分享使用 AndroidX Core。 */
public class GprProjectManagerActivity extends Activity {
    public static final String EXTRA_ROOT_PATH = "gpr_root_path";
    public static final String EXTRA_FILE_PATH = "filePath";
    public static final String EXTRA_PROJECT_PATH = "projectPath";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<GprProjectStore.Project> all = new ArrayList<>();
    private final List<GprProjectStore.Project> shown = new ArrayList<>();
    private GprProjectStore store;
    private ProjectAdapter adapter;
    private EditText search;
    private TextView summary, empty;
    private ProgressBar progress;
    private Button refresh;
    private boolean busy;
    private final SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gpr_project_manager);
        search = findViewById(R.id.gprSearch);
        summary = findViewById(R.id.gprSummary);
        empty = findViewById(R.id.gprEmpty);
        progress = findViewById(R.id.gprProgress);
        refresh = findViewById(R.id.gprRefresh);
        ListView list = findViewById(R.id.gprProjectList);
        list.setEmptyView(empty);
        adapter = new ProjectAdapter(); list.setAdapter(adapter);
        refresh.setOnClickListener(v -> reload());
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            public void afterTextChanged(Editable e) { }
        });
        try {
            String customRoot = getIntent().getStringExtra(EXTRA_ROOT_PATH);
            File root;
            if (customRoot != null && !customRoot.trim().isEmpty()) root = new File(customRoot);
            else {
                File external = getExternalFilesDir(null);
                if (external == null) throw new IOException("外部存储暂不可用");
                root = new File(external, "GPRData");
            }
            store = new GprProjectStore(root);
        } catch (Exception e) {
            error(e); refresh.setEnabled(false); empty.setText("数据目录不可用");
        }
    }
    @Override protected void onResume() { super.onResume(); if (store != null && !busy) reload(); }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
    private boolean alive() { return !isFinishing() && !isDestroyed(); }
    private void setBusy(boolean value, String text) {
        busy = value; progress.setVisibility(value ? View.VISIBLE : View.GONE);
        refresh.setEnabled(!value && store != null);
        if (text != null) summary.setText(text);
        adapter.notifyDataSetChanged();
    }
    private void reload() {
        if (busy || store == null) return;
        setBusy(true, "正在读取项目文件夹…"); empty.setText("正在读取…");
        worker.execute(() -> {
            try {
                List<GprProjectStore.Project> result = store.scan();
                runOnUiThread(() -> {
                    if (!alive()) return;
                    all.clear(); all.addAll(result); setBusy(false, null); filter();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!alive()) return;
                    setBusy(false, "读取失败，请检查数据目录后刷新");
                    empty.setText("无法读取项目目录"); error(e);
                });
            }
        });
    }
    private void filter() {
        String key = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        shown.clear();
        long bytes = 0; int files = 0;
        for (GprProjectStore.Project p : all) {
            if ((p.name + " " + p.folder.getName() + " " + p.location + " " + p.operator)
                    .toLowerCase(Locale.ROOT).contains(key)) {
                shown.add(p); bytes += p.bytes; files += p.dztFiles.size();
            }
        }
        if (!busy) summary.setText(String.format(Locale.CHINA,
                "%d 个项目  ·  %d 个DZT文件  ·  %s", shown.size(), files, size(bytes)));
        empty.setText(all.isEmpty() ? "暂无项目\n将项目文件夹保存到数据目录后点击刷新" : "没有匹配的项目");
        adapter.notifyDataSetChanged();
    }
    private void share(GprProjectStore.Project p) {
        if (busy) return;
        setBusy(true, "正在打包：" + p.name);
        worker.execute(() -> {
            try {
                File zip = store.zip(p, new File(getCacheDir(), "gpr_share"));
                runOnUiThread(() -> {
                    if (!alive()) return;
                    setBusy(false, null); filter();
                    try {
                        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".gpr.files", zip);
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("application/zip");
                        send.putExtra(Intent.EXTRA_STREAM, uri);
                        send.putExtra(Intent.EXTRA_SUBJECT, p.name);
                        send.setClipData(ClipData.newRawUri(p.name, uri));
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(send, "分享项目：" + p.name));
                    } catch (Exception e) { error(e); }
                });
            } catch (Exception e) { finishFailure(e); }
        });
    }
    private void analyze(GprProjectStore.Project p) {
        if (busy) return;
        if (p.dztFiles.isEmpty()) { toast("该项目没有DZT文件"); return; }
        if (p.dztFiles.size() == 1) { openAnalysis(p, p.dztFiles.get(0)); return; }
        String[] items = new String[p.dztFiles.size()];
        for (int i = 0; i < items.length; i++)
            items[i] = GprProjectStore.relativeUnchecked(p.folder, p.dztFiles.get(i));
        new AlertDialog.Builder(this).setTitle("选择分析数据 · " + p.name)
                .setItems(items, (dialog, which) -> openAnalysis(p, p.dztFiles.get(which)))
                .setNegativeButton("取消", null).show();
    }
    /** 唯一的分析入口；这里对接已有 DZT 回放/分析 Activity。 */
    protected void openAnalysis(GprProjectStore.Project p, File dzt) {
        if (!dzt.isFile()) { toast("数据文件已不存在，请刷新"); return; }
        Intent intent = new Intent();
        intent.setClass(this, com.zeus.tec.ui.GPR.analysis.GprAnalysisActivity.class);
        intent.putExtra(EXTRA_FILE_PATH, dzt.getAbsolutePath());
        intent.putExtra(EXTRA_PROJECT_PATH, p.folder.getAbsolutePath());
        intent.putExtra("projectName", p.name);
        try { startActivity(intent); }
        catch (android.content.ActivityNotFoundException e) {
            new AlertDialog.Builder(this).setTitle("需要接入分析页面")
                    .setMessage("请在 openAnalysis() 中设置已有分析 Activity，并注册到 Manifest。传入参数为 filePath 和 projectPath。")
                    .setPositiveButton("知道了", null).show();
        }
    }
    private void confirmDelete(GprProjectStore.Project p) {
        if (busy) return;
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("删除项目？")
                .setMessage(p.name + "\n文件夹：" + p.folder.getName() + "\n共 " + p.dztFiles.size()
                        + " 个DZT文件，" + size(p.bytes) + "\n\n将永久删除整个项目文件夹及其中全部文件，无法恢复。请先停止该项目采集。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除项目", (d, w) -> delete(p)).create();
        dialog.show(); dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xffc83e42);
    }
    private void delete(GprProjectStore.Project p) {
        if (busy) return;
        setBusy(true, "正在删除：" + p.name);
        worker.execute(() -> {
            try {
                store.delete(p);
                runOnUiThread(() -> { if (alive()) { setBusy(false, null); toast("项目已删除"); reload(); } });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!alive()) return;
                    setBusy(false, null);
                    new AlertDialog.Builder(this).setTitle("删除未完成")
                            .setMessage("部分文件可能已删除。\n" + e.getMessage())
                            .setPositiveButton("确定", null).show();
                    reload();
                });
            }
        });
    }
    private void finishFailure(Exception e) {
        runOnUiThread(() -> { if (alive()) { setBusy(false, null); filter(); error(e); } });
    }
    private void error(Exception e) { toast(e.getMessage() == null ? "操作失败" : e.getMessage()); }
    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    private static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024L * 1024) return String.format(Locale.CHINA, "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.CHINA, "%.1f MB", bytes / 1048576.0);
        return String.format(Locale.CHINA, "%.2f GB", bytes / 1073741824.0);
    }
    private class ProjectAdapter extends BaseAdapter {
        public int getCount() { return shown.size(); }
        public GprProjectStore.Project getItem(int position) { return shown.get(position); }
        public long getItemId(int position) { return position; }
        public View getView(int position, View convertView, ViewGroup parent) {
            Holder h;
            if (convertView == null) {
                convertView = getLayoutInflater().inflate(R.layout.item_gpr_project, parent, false);
                h = new Holder(convertView); convertView.setTag(h);
            } else h = (Holder) convertView.getTag();
            GprProjectStore.Project p = getItem(position);
            h.title.setText(p.name);
            h.location.setText(p.location.isEmpty() ? "文件夹：" + p.folder.getName() : p.location);
            h.stats.setText(String.format(Locale.CHINA, "%d 个钻孔目录    %d 个DZT文件    %s",
                    p.boreholes, p.dztFiles.size(), size(p.bytes)));
            h.time.setText("更新于 " + date.format(new Date(p.modified))
                    + (p.operator.isEmpty() ? "" : "   ·   " + p.operator));
            h.note.setText(p.note); h.note.setVisibility(p.note.isEmpty() ? View.GONE : View.VISIBLE);
            h.share.setEnabled(!busy); h.analyze.setEnabled(!busy); h.delete.setEnabled(!busy);
            h.share.setOnClickListener(v -> share(p));
            h.analyze.setOnClickListener(v -> analyze(p));
            h.delete.setOnClickListener(v -> confirmDelete(p));
            return convertView;
        }
    }
    private static class Holder {
        TextView title, location, stats, time, note;
        Button share, analyze, delete;
        Holder(View v) {
            title = v.findViewById(R.id.gprProjectName); location = v.findViewById(R.id.gprProjectLocation);
            stats = v.findViewById(R.id.gprProjectStats); time = v.findViewById(R.id.gprProjectTime);
            note = v.findViewById(R.id.gprProjectNote); share = v.findViewById(R.id.gprShare);
            analyze = v.findViewById(R.id.gprAnalyze); delete = v.findViewById(R.id.gprDelete);
        }
    }
}
