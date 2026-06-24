package com.zeus.tec.ui.dpld.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;

import androidx.core.app.ActivityCompat;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GpsLocationHelper {

    private static final int REQUEST_LOCATION_PERMISSION = 1001;

    private final Activity activity;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private OnGpsLocationListener listener;

    public GpsLocationHelper(Activity activity) {
        this.activity = activity;
        this.locationManager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        df.setRoundingMode(java.math.RoundingMode.HALF_UP);
    }

    public void setOnGpsLocationListener(OnGpsLocationListener listener) {
        this.listener = listener;
    }

    /**
     * 开始定位
     */
    public void startLocation() {

        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        if (locationManager == null) {
            if (listener != null) {
                listener.onLocationError("LocationManager 初始化失败");
            }
            return;
        }

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            if (listener != null) {
                listener.onLocationError("GPS或网络定位未开启，请打开定位服务");
            }
            return;
        }

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (location != null && listener != null) {
                    listener.onLocationChanged(location);
                }
            }

            @Override
            public void onProviderEnabled(String provider) {
                if (listener != null) {
                    listener.onProviderEnabled(provider);
                }
            }

            @Override
            public void onProviderDisabled(String provider) {
                if (listener != null) {
                    listener.onProviderDisabled(provider);
                }
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
                // Android新版本中已废弃，可以不用处理
            }
        };

        try {
            /*
             * GPS_PROVIDER：
             * 精度高，适合室外，第一次定位可能较慢
             *
             * NETWORK_PROVIDER：
             * 速度快，精度较低，依赖基站/WiFi
             */

            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000,
                        0,
                        locationListener
                );
            }

            if (networkEnabled) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        1000,
                        0,
                        locationListener
                );
            }

            Location lastLocation = getLastKnownLocation();

            if (lastLocation != null && listener != null) {
                listener.onLocationChanged(lastLocation);
            }

        } catch (SecurityException e) {
            if (listener != null) {
                listener.onLocationError("定位权限异常：" + e.getMessage());
            }
        }
    }

    /**
     * 停止定位
     */
    public void stopLocation() {
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException ignored) {
            }
        }
    }

    /**
     * 获取上一次定位结果
     */
    private Location getLastKnownLocation() {
        if (!hasLocationPermission()) {
            return null;
        }

        Location gpsLocation = null;
        Location networkLocation = null;

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }

            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                networkLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (gpsLocation == null) {
                return networkLocation;
            }

            if (networkLocation == null) {
                return gpsLocation;
            }

            return gpsLocation.getTime() > networkLocation.getTime()
                    ? gpsLocation
                    : networkLocation;

        } catch (SecurityException e) {
            return null;
        }
    }

    /**
     * 判断是否有定位权限
     */
    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 请求定位权限
     */
    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(
                activity,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                REQUEST_LOCATION_PERMISSION
        );
    }

    /**
     * 权限申请结果处理
     */
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocation();
            } else {
                if (listener != null) {
                    listener.onLocationError("用户拒绝了定位权限");
                }
            }
        }
    }
    static DecimalFormat df = new DecimalFormat("#.###");
    // 设置舍入模式（可选）

    public static String [] locationInfo = new String [2];
    /**
     * 格式化定位信息
     */
    public static String [] locationToString(Location location) {
        if (location == null) {
            locationInfo[0] = "无定位信息";
            locationInfo[1] = "获取时间信息失败";
            return locationInfo;
        }

        String time = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
        ).format(new Date(location.getTime()));
        locationInfo[0] =  "经度：" +        df.format( location.getLongitude())
                + "\n纬度：" +   df.format( location.getLatitude())
                + "\n精度：" +   df.format( location.getAccuracy() )  + " m"
                + "\n高度：" +   df.format( location.getAltitude() )  + " m"
                + "\n定位方式：" + location.getProvider();
        locationInfo[1] = time;

        return locationInfo;
    }
    public static CardPagerAdapter.GpsInfo locationToGpsInfo (Location location){
        CardPagerAdapter.GpsInfo gpsInfo = new CardPagerAdapter.GpsInfo();
        if (location == null) {

            return gpsInfo;
        }
        gpsInfo.latitude = location.getLatitude();
        return gpsInfo;
    }
    public static String formatDMS(double value, boolean isLatitude) {

        String direction;

        if (isLatitude) {
            direction = value >= 0 ? "N" : "S";
        } else {
            direction = value >= 0 ? "E" : "W";
        }

        value = Math.abs(value);

        int degree = (int) value;

        double temp = (value - degree) * 60;

        int minute = (int) temp;

        double second = (temp - minute) * 60;

        return String.format(
                Locale.CHINA,
                "%d°%02d'%05.2f\"%s",
                degree,
                minute,
                second,
                direction
        );
    }
    public interface OnGpsLocationListener {

        /**
         * 定位成功或位置变化
         */
        void onLocationChanged(Location location);

        /**
         * 定位服务打开
         */
        void onProviderEnabled(String provider);

        /**
         * 定位服务关闭
         */
        void onProviderDisabled(String provider);

        /**
         * 定位错误
         */
        void onLocationError(String message);
    }
}
