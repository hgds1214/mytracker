package com.zeus.tec.ui.dpld.utils;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.ProjectGroup;

public class DataRecordAdapter extends RecyclerView.Adapter<DataRecordAdapter.Holder> {

    public interface OnRecordActionListener {

        // 钻孔操作
        void onView(DataRecord record);

        void onUpload(DataRecord record);

        void onDelete(DataRecord record);

    }

    private final List<DataRecord> dataList = new ArrayList<>();
    private OnRecordActionListener listener;

    public void setOnRecordActionListener(OnRecordActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<DataRecord> list) {
        dataList.clear();

        if (list != null) {
            dataList.addAll(list);
        }

        notifyDataSetChanged();
    }

    public List<DataRecord> getDataList() {
        return dataList;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dpld_data_record, parent, false);

        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {

        try {
            DataRecord record = dataList.get(position);

            h.tvProjectName.setText(record.projectName);
            h.tvBoreholeNo.setText("钻孔编号：" + record.boreholeNo);
            h.tvCollectTime.setText("采集时间：" + record.collectTime);
            h.tvGps.setText("GPS：" + record.gpsText);

            h.tvRawSize.setText(
                    record.hasRawData
                            ? "rawdata.dat：" + record.getSizeText()
                            : "rawdata.dat：缺失"
            );

            h.tvInfoState.setText(
                    record.hasProjectInfo
                            ? "projectInfo.json"
                            : "信息文件缺失"
            );

            boolean complete = record.hasRawData && record.hasProjectInfo;

            h.tvStatus.setText(complete ? "完整" : "缺失");
            h.tvStatus.setTextColor(
                    complete
                            ? Color.parseColor("#16A34A")
                            : Color.parseColor("#E53935")
            );

            h.btnView.setOnClickListener(v -> {
                if (listener != null) listener.onView(record);
            });

            h.btnUpload.setOnClickListener(v -> {
                if (listener != null) listener.onUpload(record);
            });

            h.btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onDelete(record);
            });
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }

    @Override
    public int getItemCount() {
        return dataList.size();
    }

    static class Holder extends RecyclerView.ViewHolder {

        TextView tvProjectName;
        TextView tvStatus;
        TextView tvBoreholeNo;
        TextView tvCollectTime;
        TextView tvGps;
        TextView tvRawSize;
        TextView tvInfoState;

        TextView btnView;
        TextView btnUpload;
        TextView btnDelete;

        public Holder(@NonNull View itemView) {
            super(itemView);

            tvProjectName = itemView.findViewById(R.id.tvProjectName);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvBoreholeNo = itemView.findViewById(R.id.tvBoreholeNo);
            tvCollectTime = itemView.findViewById(R.id.tvCollectTime);
            tvGps = itemView.findViewById(R.id.tvGps);
            tvRawSize = itemView.findViewById(R.id.tvRawSize);
            tvInfoState = itemView.findViewById(R.id.tvInfoState);

            btnView = itemView.findViewById(R.id.btnView);
            btnUpload = itemView.findViewById(R.id.btnUpload);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
