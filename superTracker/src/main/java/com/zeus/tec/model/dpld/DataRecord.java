package com.zeus.tec.model.dpld;

public class DataRecord {

    public String projectName;
    public String boreholeNo;

    public String rawDataPath;
    public String projectInfoPath;

    public String rootPath;


    public long rawDataSize;
    public long lastModified;

    public String collectTime;
    public String gpsText;

    public boolean hasRawData;
    public boolean hasProjectInfo;

    public DpldProjectInfo projectInfo;

    public String getSizeText() {
        if (rawDataSize <= 0) return "--";

        double kb = rawDataSize / 1024.0;
        if (kb < 1024) {
            return String.format("%.1f KB", kb);
        }

        double mb = kb / 1024.0;
        return String.format("%.2f MB", mb);
    }
}
