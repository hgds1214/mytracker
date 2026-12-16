package com.zeus.tec.model.dpld;

public class CardItem {
    public static final int TYPE_DEVICE = 0;
    public static final int TYPE_GPS = 1;
    public static final int TYPE_SENSOR = 2;
    public static final int TYPE_COLLECT = 3;

    public int type;

    public CardItem(int type) {
        this.type = type;
    }
}