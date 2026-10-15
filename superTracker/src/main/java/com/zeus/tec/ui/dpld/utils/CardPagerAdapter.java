package com.zeus.tec.ui.dpld.utils;

import android.location.Location;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.blankj.utilcode.util.ThreadUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.R;
import com.zeus.tec.model.dpld.CardItem;
import com.zeus.tec.model.dpld.DpldDetectInfo;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;


public class CardPagerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int GPS_CARD_POSITION = 1;
    private static final int DEVICE_CARD_POSITION = 0;
    private final List<CardItem> items;
    private GpsInfo gpsInfo = new GpsInfo();
    private Location location ;

    private DpldDetectInfo dpldDetectInfo;
    public DpldCache dpldCache;
    public CardPagerAdapter(List<CardItem> items) {
        this.items = items;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }
    public static class GpsInfo {

        public double latitude =0;
        public double longitude=0;
        public double altitude=0;
        public long time =0;
        public float accuracy = 0;

        public String mode = "定位获取失败";
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        dpldCache = DpldCache.newInstance();
        try {
            if (viewType == CardItem.TYPE_DEVICE) {
//                View view = inflater.inflate(R.layout.card_dpld_device, parent, false);
//                return new DeviceHolder(view);
                try {

                    View view = inflater.inflate(
                            R.layout.card_dpld_device,
                            parent,
                            false);

                    return new DeviceHolder(view);

                } catch (Exception e) {

                    Log.e("CARD", "inflate error", e);

                    throw e;
                }
            } else if (viewType == CardItem.TYPE_GPS) {
                View view = inflater.inflate(R.layout.card_dpld_gps, parent, false);
                return new GpsHolder(view);
            } else if (viewType == CardItem.TYPE_SENSOR) {
                View view = inflater.inflate(R.layout.card_dpld_hardware, parent, false);
                return new SensorHolder(view);
            }
        }catch (Exception exception){
            ToastUtils.showLong(exception.getMessage());
        }

        return null;
    }

    public void updateGps(Location locationInput){
        try{
            location = locationInput;
            ThreadUtils.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    notifyItemChanged(GPS_CARD_POSITION);
                }
            });

        }catch (Exception ex){
            ToastUtils.showLong(ex.getMessage());
        }

    }
    public void updateStatus (DpldDetectInfo dpldDetectInfo1){
        try {
            dpldDetectInfo = dpldDetectInfo1;
            ThreadUtils.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    notifyItemChanged(DEVICE_CARD_POSITION);
                }
            });

        }catch (Exception ex){
            ToastUtils.showLong(ex.getMessage());
        }

    }
    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        try {
            CardItem item = items.get(position);
            Log.e("CARD", "bind-start" + position);
            if(getItemViewType(position)== CardItem.TYPE_GPS){
                if (location==null){
                    return;
                }
                ((GpsHolder) holder).tvLatitude.setText(GpsLocationHelper.  formatDMS(location.getLatitude(), true));
                ((GpsHolder) holder).tvLongitude.setText(GpsLocationHelper.formatDMS(location.getLongitude(), false));
                ((GpsHolder) holder).tvAccuracy.setText(String.format("%.2f m",location.getAccuracy()));
                ((GpsHolder) holder).tvAltitude.setText(String.format("%.2f m",location.getAltitude()));
                ((GpsHolder) holder).tvMode.setText(location.getProvider());
                ((GpsHolder) holder).tvGpsTime.setText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault() ).format(new Date(location.getTime())));
            }
            if(getItemViewType(position)== CardItem.TYPE_DEVICE){
                if (dpldDetectInfo==null){
                    return;
                }
                ((DeviceHolder) holder).designDrillDepthTx.setText(String.format("%.2f m",dpldDetectInfo.designDrillDepth) );
                ((DeviceHolder) holder).groundHeightTxl.setText(String.format("%.2f m",dpldDetectInfo.groundHeight));
                ((DeviceHolder) holder).sampleLengthTx.setText(String.valueOf(dpldCache.dpldProjectInfo.drillHoleId));
                ((DeviceHolder) holder).speedWaveTx.setText(String.format("%.1f m/s",dpldDetectInfo.drillWaveSpeed-5000));
                ((DeviceHolder) holder).connectStatusTxb.setText(dpldDetectInfo.isConnect? "已连接":"未连接");
                ((DeviceHolder) holder).connectStatusLy.setBackgroundResource(dpldDetectInfo.isConnect? R.drawable.bg_status_normal:R.drawable.bg_error_status);
                ((DeviceHolder) holder).connectImg.setImageResource(dpldDetectInfo.isConnect? R.mipmap.connect2:R.mipmap.disconnection);
                ((DeviceHolder) holder).deviceElectricTxb.setText(String.format("%.2f V",dpldDetectInfo.electric));
            }
            if (holder instanceof DeviceHolder) {

                // 绑定设备状态
            } else if (holder instanceof GpsHolder) {

                // 绑定GPS信息
            } else if (holder instanceof SensorHolder) {

                // 绑定传感器参数
            } else if (holder instanceof CollectHolder) {
                // 绑定采集按钮
            }
            Log.e("CARD", "bind-end " + position);
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DeviceHolder extends RecyclerView.ViewHolder {
        TextView designDrillDepthTx;
        TextView groundHeightTxl;
        TextView sampleLengthTx;
        TextView speedWaveTx;
        ImageView connectImg;
        TextView connectStatusTxb;
        LinearLayout connectStatusLy ;

        ImageView elecImg;
        TextView deviceElectricTxb;
        public DeviceHolder(View itemView) {
            super(itemView);
            designDrillDepthTx = itemView.findViewById(R.id.designDrillDepthTx);
            groundHeightTxl = itemView.findViewById(R.id.groundHeightTx);
            sampleLengthTx = itemView.findViewById(R.id.sampleLengthTx);
            speedWaveTx = itemView.findViewById(R.id.speedWaveTx);
            connectImg = itemView.findViewById(R.id.connectImg);
            connectStatusTxb = itemView.findViewById(R.id.connectStatusTxb);
            connectStatusLy = itemView.findViewById(R.id.connetStatusLy);
            elecImg = itemView.findViewById(R.id.elecImg);
            deviceElectricTxb = itemView.findViewById(R.id.deviceElectricTxb);
        }
    }

    static class GpsHolder extends RecyclerView.ViewHolder {
        TextView tvLongitude;
        TextView tvLatitude;
        TextView tvAccuracy;
        TextView tvMode;
        TextView tvAltitude;
        TextView tvGpsTime;
        public GpsHolder(View itemView) {
            super(itemView);
            tvLongitude = itemView.findViewById(R.id.tvLongitude);
            tvLatitude = itemView.findViewById(R.id.tvLatitude);
            tvAccuracy = itemView.findViewById(R.id.tvAccuracy);
            tvMode = itemView.findViewById(R.id.tvMode);
            tvAltitude = itemView.findViewById(R.id.tvAltitude);
            tvGpsTime = itemView.findViewById(R.id.tvGpsTime);
        }

//        public void update(Location location) {
//
//            tvLongitude.setText(GpsLocationHelper.formatDMS(location.getLongitude(), false));
//
//            tvLatitude.setText(GpsLocationHelper.formatDMS(location.getLatitude(), true));
//
//
//            tvAccuracy.setText(
//                    String.format("%.2f m",
//                            location.getAccuracy()));
//            tvAltitude.setText(
//                    String.format("%.2f m",
//                            location.getAltitude()));
//            tvMode.setText(location.getProvider());
//            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault() ).format(new Date(location.getTime()));
//            tvGpsTime.setText(time);
//        }
    }

    static class SensorHolder extends RecyclerView.ViewHolder {
        public SensorHolder(View itemView) {
            super(itemView);
        }
    }

    static class CollectHolder extends RecyclerView.ViewHolder {
        public CollectHolder(View itemView) {
            super(itemView);
        }
    }
}