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

    public TopXAxisRenderer(ViewPortHandler viewPortHandler,
                            XAxis xAxis,
                            Transformer trans) {
        super(viewPortHandler, xAxis, trans);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(26f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    public void renderAxisLabels(Canvas c) {
        super.renderAxisLabels(c);
        if (!mXAxis.isEnabled()) return;

        Transformer trans = mTrans;

        float[] entries = mXAxis.mEntries;

        for (int i = 0; i < entries.length; i++) {

            float xVal = entries[i];

            MPPointD point = trans.getPixelForValues(xVal, 0f);

            float px = (float) point.x;

            // ====== 时间 → 距离 ======
            float timeMs = xVal * 0.01f;
            float distance = 2.56f * timeMs;

            String label = String.format("%.2f m", distance);

            c.drawText(
                    label,
                    px,
                    mViewPortHandler.contentTop() +20,
                    textPaint
            );
        }
    }
}
