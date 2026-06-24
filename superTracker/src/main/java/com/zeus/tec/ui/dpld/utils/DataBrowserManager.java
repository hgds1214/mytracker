package com.zeus.tec.ui.dpld.utils;

import android.os.Build;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.blankj.utilcode.util.ToastUtils;
import com.google.gson.Gson;
import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.DpldProjectInfo;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.ui.leida.util.IOtool;

public class DataBrowserManager {

    /**
     * 扫描数据目录
     *
     * @param rootDir 根目录，例如 /storage/emulated/0/YourAppData
     */
    public static List<DataRecord> scan(File rootDir) {

        List<DataRecord> result = new ArrayList<>();

        try {
            if (rootDir == null || !rootDir.exists() || !rootDir.isDirectory()) {
                return result;
            }

            File[] projectDirs = rootDir.listFiles();

            if (projectDirs == null) {
                return result;
            }

            for (File projectDir : projectDirs) {

                if (!projectDir.isDirectory()) {
                    continue;
                }

                String projectName = projectDir.getName();

                File[] boreholeDirs = projectDir.listFiles();

                if (boreholeDirs == null) {
                    continue;
                }

                for (File boreholeDir : boreholeDirs) {

                    if (!boreholeDir.isDirectory()) {
                        continue;
                    }

                    String boreholeNo = boreholeDir.getName();

                    File rawFile = new File(boreholeDir, "rawData.csv");
                    File infoFile = new File(boreholeDir, "projectInfo.json");

                    if (!rawFile.exists() && !infoFile.exists()) {
                        continue;
                    }

                    DataRecord record = new DataRecord();

                    record.projectName = projectName;
                    record.boreholeNo = boreholeNo;

                    record.rawDataPath = rawFile.getAbsolutePath();
                    record.projectInfoPath = infoFile.getAbsolutePath();

                    record.hasRawData = rawFile.exists();
                    record.hasProjectInfo = infoFile.exists();

                    if (rawFile.exists()) {
                        record.rawDataSize = rawFile.length();
                        record.lastModified = rawFile.lastModified();
                    } else {
                        record.lastModified = infoFile.lastModified();
                    }

                    parseProjectInfo(record, infoFile);

                    if (TextUtils.isEmpty(record.collectTime)) {
                        record.collectTime = formatTime(record.lastModified);
                    }

                    result.add(record);
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                result.sort((a, b) -> Long.compare(b.lastModified, a.lastModified));
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }

        return result;
    }


    private static void parseProjectInfo(DataRecord record, File infoFile) {
        try {
            if (infoFile == null || !infoFile.exists()) {
                return;
            }
            Gson gson = new Gson();
            var pathInfo = IOtool.ReadLine(infoFile.getPath());
            DpldProjectInfo projectInfo = gson.fromJson(pathInfo.get(0), DpldProjectInfo.class);
            record.projectInfo =projectInfo;
            String json = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                json = new String(
                        Files.readAllBytes(infoFile.toPath()),
                        StandardCharsets.UTF_8
                );
            }
            JSONObject obj = new JSONObject(json);

            if (obj.has("projectName")) {
                record.projectName = obj.optString("projectName", record.projectName);
            }

            if (obj.has("boreholeNo")) {
                record.boreholeNo = obj.optString("boreholeNo", record.boreholeNo);
            }

            record.collectTime = obj.optString("collectTime", "");

            double lon = obj.optDouble("longitude", Double.NaN);
            double lat = obj.optDouble("latitude", Double.NaN);

            if (!Double.isNaN(lon) && !Double.isNaN(lat)) {
                record.gpsText = formatDMS(lon, false) + "  " + formatDMS(lat, true);
            } else {
                record.gpsText = "无GPS信息";
            }

        } catch (Exception e) {
            record.gpsText = "项目信息解析失败";
        }
    }

    private static String formatTime(long time) {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
        ).format(new Date(time));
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
                Locale.getDefault(),
                "%d°%02d'%05.2f\"%s",
                degree,
                minute,
                second,
                direction
        );
    }
}
