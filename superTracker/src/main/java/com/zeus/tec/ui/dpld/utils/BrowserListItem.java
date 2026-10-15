package com.zeus.tec.ui.dpld.utils;

import com.zeus.tec.model.dpld.DataRecord;
import com.zeus.tec.model.dpld.ProjectGroup;

public class BrowserListItem {

    public static final int TYPE_PROJECT = 0;
    public static final int TYPE_RECORD = 1;

    private int type;
    private ProjectGroup projectGroup;
    private DataRecord dataRecord;

    public static BrowserListItem project(ProjectGroup group) {
        BrowserListItem item = new BrowserListItem();
        item.type = TYPE_PROJECT;
        item.projectGroup = group;
        return item;
    }

    public static BrowserListItem record(DataRecord record) {
        BrowserListItem item = new BrowserListItem();
        item.type = TYPE_RECORD;
        item.dataRecord = record;
        return item;
    }

    public int getType() {
        return type;
    }

    public ProjectGroup getProjectGroup() {
        return projectGroup;
    }

    public DataRecord getDataRecord() {
        return dataRecord;
    }
}
