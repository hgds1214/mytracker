package com.zeus.tec.ui.dpld.utils;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.renderer.XAxisRenderer;
import com.github.mikephil.charting.utils.MPPointD;
import com.github.mikephil.charting.utils.Transformer;
import com.github.mikephil.charting.utils.ViewPortHandler;

public class TopXAxisRenderer extends XAxisRenderer {

    private Paint textPaint;
    public int topXAxisType = 0; //0-dpld  1-cmsw
    public float anchorPickIndex = 1;

    public TopXAxisRenderer(ViewPortHandler viewPortHandler,
                            XAxis xAxis,
                            Transformer trans) {
        super(viewPortHandler, xAxis, trans);

        if (topXAxisType==0){
            speed = DpldCache.newInstance().currentVelocity/2000f;
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(26f);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }else if(topXAxisType==1){
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.GREEN);
            textPaint.setTextSize(20f);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

    }

    public TopXAxisRenderer(ViewPortHandler viewPortHandler,
                            XAxis xAxis,
                            Transformer trans,int type) {
        super(viewPortHandler, xAxis, trans);

        if (type==0){
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(26f);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }else if(type==1){
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.GREEN);
            textPaint.setTextSize(14f);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }
    }

    float speed = 2.56f;
    private void renderAxisLabels_cmsw (Canvas c){
        if (!mXAxis.isEnabled()) return;

        Transformer trans = mTrans;

        float[] entries = mXAxis.mEntries;

        for (int i = 0; i < entries.length; i++) {

            float xVal = entries[i];

            MPPointD point = trans.getPixelForValues(xVal, 0f);

            float px = (float) point.x;

            // ====== 时间 → 距离 ======
            float timeMs = xVal * 0.01f;
            float distance =0;
            if (xVal<=anchorPickIndex){
                distance= speed * timeMs;//
            }
            else {
                distance = anchorPickIndex*0.01f*speed+(xVal-anchorPickIndex)*0.01f*1.9f;
            }


            String label = String.format("%.2f m", distance);

            c.drawText(
                    label,
                    px,
                    mViewPortHandler.contentTop() +10,
                    textPaint
            );
        }
    }

    private void renderAxisLabels_dpld (Canvas c){
        if (!mXAxis.isEnabled()) return;

        Transformer trans = mTrans;
        speed = DpldCache.newInstance().currentVelocity/2000f;
        float[] entries = mXAxis.mEntries;

        for (int i = 0; i < entries.length; i++) {

            float xVal = entries[i];

            MPPointD point = trans.getPixelForValues(xVal, 0f);

            float px = (float) point.x;

            // ====== 时间 → 距离 ======
            float timeMs = xVal * 0.01f;
            float distance = speed * timeMs;//

            String label = String.format("%.2f m", distance);

            c.drawText(
                    label,
                    px,
                    mViewPortHandler.contentTop() +20,
                    textPaint
            );
        }
    }

    @Override
    public void renderAxisLabels(Canvas c) {
        super.renderAxisLabels(c);
        if (topXAxisType==0){
            renderAxisLabels_dpld(c);
        }
        else if (topXAxisType==1){
            renderAxisLabels_cmsw(c);
        }
    }

//    @Override
//    public void renderAxisLabels(Canvas c) {
//        super.renderAxisLabels(c);
//        if (!mXAxis.isEnabled()) return;
//
//        Transformer trans = mTrans;
//
//        float[] entries = mXAxis.mEntries;
//
//        for (int i = 0; i < entries.length; i++) {
//
//            float xVal = entries[i];
//
//            MPPointD point = trans.getPixelForValues(xVal, 0f);
//
//            float px = (float) point.x;
//
//            // ====== 时间 → 距离 ======
//            float timeMs = xVal * 0.01f;
//            float distance = 2.56f * timeMs;//
//
//            String label = String.format("%.2f m", distance);
//
//            c.drawText(
//                    label,
//                    px,
//                    mViewPortHandler.contentTop() +20,
//                    textPaint
//            );
//        }
//    }
}
