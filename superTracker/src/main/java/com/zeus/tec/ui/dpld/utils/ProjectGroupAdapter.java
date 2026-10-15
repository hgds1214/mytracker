package com.zeus.tec.ui.dpld.utils;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.zeus.tec.R;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.ProjectGroup;
import com.zeus.tec.model.leida.sampleTest.DataCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import androidx.appcompat.widget.PopupMenu;

public class ProjectGroupAdapter
        extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnRecordActionListener {
        void onView(DataRecord record);
        void onUpload(DataRecord record);
        void onDelete(DataRecord record);
        void  onShare (DataRecord record);
        // 项目操作
        void onProjectDetail(ProjectGroup group);

        void onProjectUpload(ProjectGroup group);

        void onProjectExport(ProjectGroup group);

        void onProjectDelete(ProjectGroup group);
    }

    private final List<ProjectGroup> groups = new ArrayList<>();
    private final List<BrowserListItem> displayItems = new ArrayList<>();

    private OnRecordActionListener listener;

    public void setOnRecordActionListener(
            OnRecordActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<ProjectGroup> newGroups) {

        groups.clear();

        if (newGroups != null) {
            groups.addAll(newGroups);
        }

        rebuildDisplayItems();
    }

    private void rebuildDisplayItems() {

        displayItems.clear();

        for (ProjectGroup group : groups) {

            displayItems.add(BrowserListItem.project(group));

            if (group.isExpanded()) {
                for (DataRecord record : group.getRecords()) {
                    displayItems.add(BrowserListItem.record(record));
                }
            }
        }

        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return displayItems.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        LayoutInflater inflater =
                LayoutInflater.from(parent.getContext());

        if (viewType == BrowserListItem.TYPE_PROJECT) {

            View view = inflater.inflate(
                    R.layout.item_project_header,
                    parent,
                    false
            );

            return new ProjectHolder(view);
        }

        View view = inflater.inflate(
                R.layout.item_dpld_data_record,
                parent,
                false
        );

        return new RecordHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull RecyclerView.ViewHolder holder,
            int position) {

        BrowserListItem item = displayItems.get(position);

        if (holder instanceof ProjectHolder) {

            bindProject(
                    (ProjectHolder) holder,
                    item.getProjectGroup()
            );

        } else if (holder instanceof RecordHolder) {

            bindRecord(
                    (RecordHolder) holder,
                    item.getDataRecord()
            );
        }
    }

    private void bindProject(
            ProjectHolder holder,
            ProjectGroup group) {

        holder.tvProjectName.setText(group.getProjectName());

        String summary = group.getRecords().size()
                + "个钻孔 · "
                + formatFileSize(group.getTotalSize())
                + " · 完整"
                + group.getCompleteCount()
                + "组";

        holder.tvProjectSummary.setText(summary);

        holder.tvExpandState.setText(
                group.isExpanded() ? "▲" : "▼"
        );

        // 单击：展开或收起
        holder.itemView.setOnClickListener(v -> {
            toggleProject(group);
        });

        // 单独点击右侧箭头
        holder.tvExpandState.setOnClickListener(v -> {
            toggleProject(group);
        });
        holder.btnProjectMore.setOnClickListener(v -> {
            showProjectMenu(v, group);
        });
        // 长按：弹出项目操作菜单
        holder.itemView.setOnLongClickListener(v -> {

            showProjectMenu(v, group);

            return true;
        });
    }
    private void toggleProject(ProjectGroup group) {

        group.setExpanded(!group.isExpanded());

        rebuildDisplayItems();
    }
    private void showProjectMenu(
            View anchorView,
            ProjectGroup group) {

        PopupMenu popupMenu = new PopupMenu(
                anchorView.getContext(),
                anchorView
        );

        popupMenu.getMenuInflater().inflate(
                R.menu.menu_project_actions,
                popupMenu.getMenu()
        );

        popupMenu.setOnMenuItemClickListener(item -> {

            int id = item.getItemId();

            if (id == R.id.action_project_detail) {

                if (listener != null) {
                    listener.onProjectDetail(group);
                }

                return true;

            } else if (id == R.id.action_project_upload) {

                if (listener != null) {
                    listener.onProjectUpload(group);
                }

                return true;

            } else if (id == R.id.action_project_export) {

                if (listener != null) {
                    listener.onProjectExport(group);
                }

                return true;

            } else if (id == R.id.action_project_expand_all) {

                group.setExpanded(true);
                rebuildDisplayItems();

                return true;

            } else if (id == R.id.action_project_collapse) {

                group.setExpanded(false);
                rebuildDisplayItems();

                return true;

            } else if (id == R.id.action_project_delete) {

                if (listener != null) {
                    listener.onProjectDelete(group);
                }

                return true;
            }

            return false;
        });

        popupMenu.show();
    }
    private void bindRecord(
            RecordHolder holder,
            DataRecord record) {

        holder.tvProjectName.setText(record.boreholeNo);

        holder.tvBoreholeNo.setText(
                "钻孔编号：" + record.boreholeNo
        );

        holder.tvCollectTime.setText(
                "采集时间：" + record.collectTime
        );

        holder.tvGps.setText(
                "GPS：" + record.gpsText
        );

        holder.tvRawSize.setText(
                record.hasRawData
                        ? "rawdata.dat：" + record.getSizeText()
                        : "rawdata.dat：缺失"
        );

        holder.tvInfoState.setText(
                record.hasProjectInfo
                        ? "项目信息完整"
                        : "信息文件缺失"
        );

        boolean complete =
                record.hasRawData && record.hasProjectInfo;

        holder.tvStatus.setText(
                complete ? "完整" : "缺失"
        );

        holder.tvStatus.setTextColor(
                complete
                        ? Color.parseColor("#16A34A")
                        : Color.parseColor("#EF4444")
        );

        holder.btnView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onView(record);
            }
        });
        holder.btnShare.setOnClickListener(view -> {
            if (listener != null) {
                listener.onShare(record);
            }
        });

        holder.btnUpload.setOnClickListener(v -> {
            if (listener != null) {
                listener.onUpload(record);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(record);
            }
        });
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

        return String.format(
                Locale.getDefault(),
                "%.2f MB",
                kb / 1024.0
        );
    }

    @Override
    public int getItemCount() {
        return displayItems.size();
    }

    static class ProjectHolder
            extends RecyclerView.ViewHolder {

        TextView tvProjectName;
        TextView tvProjectSummary;
        TextView tvExpandState;
        TextView btnProjectMore;
        public ProjectHolder(@NonNull View itemView) {
            super(itemView);

            tvProjectName =
                    itemView.findViewById(R.id.tvProjectName);

            tvProjectSummary =
                    itemView.findViewById(R.id.tvProjectSummary);

            tvExpandState =
                    itemView.findViewById(R.id.tvExpandState);

            btnProjectMore =
                    itemView.findViewById(R.id.btnProjectMore);
        }
    }

    static class RecordHolder
            extends RecyclerView.ViewHolder {

        TextView tvProjectName;
        TextView tvStatus;
        TextView tvBoreholeNo;
        TextView tvCollectTime;
        TextView tvGps;
        TextView tvRawSize;
        TextView tvInfoState;

        TextView btnView;
        TextView btnShare;
        TextView btnUpload;
        TextView btnDelete;

        public RecordHolder(@NonNull View itemView) {
            super(itemView);

            tvProjectName =
                    itemView.findViewById(R.id.tvProjectName);

            tvStatus =
                    itemView.findViewById(R.id.tvStatus);

            tvBoreholeNo =
                    itemView.findViewById(R.id.tvBoreholeNo);

            tvCollectTime =
                    itemView.findViewById(R.id.tvCollectTime);

            tvGps =
                    itemView.findViewById(R.id.tvGps);

            tvRawSize =
                    itemView.findViewById(R.id.tvRawSize);

            tvInfoState =
                    itemView.findViewById(R.id.tvInfoState);

            btnView =
                    itemView.findViewById(R.id.btnView);
            btnShare = itemView.findViewById(R.id.btnShare);

            btnUpload =
                    itemView.findViewById(R.id.btnUpload);

            btnDelete =
                    itemView.findViewById(R.id.btnDelete);
        }
    }
}
