package com.zeus.tec.model.dpld;

import java.util.ArrayList;
import java.util.List;

public class ProjectGroup {

    private String projectName;
    private List<DataRecord> records = new ArrayList<>();
    private boolean expanded = false;

    public ProjectGroup(String projectName) {
        this.projectName = projectName;
    }

    public String getProjectName() {
        return projectName;
    }

    public List<DataRecord> getRecords() {
        return records;
    }

    public void setRecords(List<DataRecord> records) {
        this.records = records;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public long getTotalSize() {
        long total = 0;

        for (DataRecord record : records) {
            total += record.rawDataSize;
        }

        return total;
    }

    public int getCompleteCount() {
        int count = 0;

        for (DataRecord record : records) {
            if (record.hasRawData && record.hasProjectInfo) {
                count++;
            }
        }

        return count;
    }
}
