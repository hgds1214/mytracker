package com.zeus.tec.ui.GPR;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.util.AttributeSet;
import androidx.annotation.Nullable;
import java.util.Arrays;

public class GprWaveView extends View {

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path wavePath = new Path();

    /**
     * 当前显示的一道雷达波形。
     */
    private float[] samples;

    /**
     * 是否自动按当前一道波形的最大绝对值缩放。
     */
    private boolean autoScale = true;

    /**
     * 手动显示增益。
     */
    private float displayGain = 1.0f;

    /**
     * 绘图区边距。
     */
    private float paddingLeft;
    private float paddingRight;
    private float paddingTop;
    private float paddingBottom;

    private final Object dataLock = new Object();

    public GprWaveView(Context context) {
        super(context);
        init(context, null);
    }

    /**
     * 从XML加载时主要调用这个构造函数。
     */
    public GprWaveView(
            Context context,
            @Nullable AttributeSet attrs
    ) {
        super(context, attrs);
        init(context, attrs);
    }

    public GprWaveView(
            Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(
            Context context,
            @Nullable AttributeSet attrs
    ) {
        setBackgroundColor(Color.rgb(13, 18, 23));

        float density = getResources()
                .getDisplayMetrics()
                .density;

        paddingLeft = 52f * density;
        paddingRight = 16f * density;
        paddingTop = 18f * density;
        paddingBottom = 34f * density;

        backgroundPaint.setColor(Color.rgb(13, 18, 23));
        backgroundPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(Color.rgb(45, 57, 68));
        gridPaint.setStrokeWidth(1f * density);
        gridPaint.setStyle(Paint.Style.STROKE);

        centerLinePaint.setColor(Color.rgb(100, 120, 135));
        centerLinePaint.setStrokeWidth(1.2f * density);
        centerLinePaint.setStyle(Paint.Style.STROKE);

        wavePaint.setColor(Color.rgb(30, 220, 180));
        wavePaint.setStrokeWidth(1.5f * density);
        wavePaint.setStyle(Paint.Style.STROKE);
        wavePaint.setStrokeJoin(Paint.Join.ROUND);
        wavePaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint.setColor(Color.rgb(185, 198, 208));
        textPaint.setTextSize(12f * density);
        textPaint.setStyle(Paint.Style.FILL);
    }

    /**
     * 更新一道完整波形。
     *
     * 使用副本，避免UDP线程继续修改原数组时，
     * UI绘制线程读到变化中的数据。
     */
    public void updateWave(@Nullable float[] data) {
        if (data == null || data.length == 0) {
            clear();
            return;
        }
        synchronized (dataLock) {
            samples = Arrays.copyOf(data, data.length);
        }
        /*
         * 即使从非UI线程调用也可以安全刷新。
         */
        postInvalidateOnAnimation();
    }

    public void clear() {
        synchronized (dataLock) {
            samples = null;
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        canvas.drawRect(
                0,
                0,
                width,
                height,
                backgroundPaint
        );
        float plotLeft = paddingLeft;
        float plotTop = paddingTop;
        float plotRight = width - paddingRight;
        float plotBottom = height - paddingBottom;
        if (plotRight <= plotLeft || plotBottom <= plotTop) {
            return;
        }
        drawGrid(
                canvas,
                plotLeft,
                plotTop,
                plotRight,
                plotBottom
        );
        drawAxes(
                canvas,
                plotLeft,
                plotTop,
                plotRight,
                plotBottom
        );
        float[] localSamples;
        synchronized (dataLock) {
            if (samples == null || samples.length == 0) {
                drawEmptyText(
                        canvas,
                        plotLeft,
                        plotTop,
                        plotRight,
                        plotBottom
                );
                return;
            }
            localSamples = Arrays.copyOf(
                    samples,
                    samples.length
            );
        }
        drawWave(
                canvas,
                localSamples,
                plotLeft,
                plotTop,
                plotRight,
                plotBottom
        );
    }

    private void drawGrid(
            Canvas canvas,
            float left,
            float top,
            float right,
            float bottom
    ) {
        int verticalGridCount = 10;
        int horizontalGridCount = 8;
        float plotWidth = right - left;
        float plotHeight = bottom - top;
        for (int i = 0; i <= verticalGridCount; i++) {
            float x = left
                    + plotWidth * i / verticalGridCount;

            canvas.drawLine(
                    x,
                    top,
                    x,
                    bottom,
                    gridPaint
            );
        }
        for (int i = 0; i <= horizontalGridCount; i++) {
            float y = top
                    + plotHeight * i / horizontalGridCount;
            canvas.drawLine(
                    left,
                    y,
                    right,
                    y,
                    gridPaint
            );
        }
    }

    private void drawAxes(
            Canvas canvas,
            float left,
            float top,
            float right,
            float bottom
    ) {
        float centerY = (top + bottom) * 0.5f;
        canvas.drawLine(
                left,
                centerY,
                right,
                centerY,
                centerLinePaint
        );
        canvas.drawLine(
                left,
                top,
                left,
                bottom,
                centerLinePaint
        );
        canvas.drawLine(
                left,
                bottom,
                right,
                bottom,
                centerLinePaint
        );
        canvas.drawText(
                "幅值",
                8f,
                top + textPaint.getTextSize(),
                textPaint
        );
        canvas.drawText(
                "采样点",
                right - textPaint.measureText("采样点"),
                getHeight() - 8f,
                textPaint
        );
        canvas.drawText(
                "0",
                left - textPaint.measureText("0") - 8f,
                centerY + textPaint.getTextSize() * 0.35f,
                textPaint
        );
    }

    private void drawWave(
            Canvas canvas,
            float[] data,
            float left,
            float top,
            float right,
            float bottom
    ) {
        if (data.length == 0) {
            return;
        }
        float centerY = (top + bottom) * 0.5f;
        float halfHeight = (bottom - top) * 0.46f;
        float plotWidth = right - left;
        float scaleReference;
        if (autoScale) {
            scaleReference = findMaxAbsolute(data);
        } else {
            /*
             * 固定量程需要结合你的原始数据范围修改。
             */
            scaleReference = 32768f;
        }
        if (!Float.isFinite(scaleReference)
                || scaleReference < 1.0e-6f) {
            scaleReference = 1f;
        }
        wavePath.reset();
        int count = data.length;
        for (int i = 0; i < count; i++) {
            float x;
            if (count == 1) {
                x = left;
            } else {
                x = left
                        + i * plotWidth / (count - 1f);
            }
            float value = data[i];
            if (!Float.isFinite(value)) {
                value = 0f;
            }
            float normalized =
                    value / scaleReference;

            normalized *= displayGain;
            /*
             * 防止增益过大后波形画出绘图区。
             */
            normalized = Math.max(
                    -1f,
                    Math.min(1f, normalized)
            );
            float y = centerY
                    - normalized * halfHeight;
            if (i == 0) {
                wavePath.moveTo(x, y);
            } else {
                wavePath.lineTo(x, y);
            }
        }
        canvas.save();
        canvas.clipRect(left, top, right, bottom);
        canvas.drawPath(wavePath, wavePaint);
        canvas.restore();
    }

    private float findMaxAbsolute(float[] data) {
        float maxAbs = 0f;
        for (float value : data) {
            if (!Float.isFinite(value)) {
                continue;
            }
            float abs = Math.abs(value);
            if (abs > maxAbs) {
                maxAbs = abs;
            }
        }
        return maxAbs;
    }

    private void drawEmptyText(
            Canvas canvas,
            float left,
            float top,
            float right,
            float bottom
    )
    {
        String text = "等待雷达数据";
        float x = (left + right) * 0.5f
                - textPaint.measureText(text) * 0.5f;
        float y = (top + bottom) * 0.5f
                - textPaint.ascent() * 0.5f;
        canvas.drawText(text, x, y, textPaint);
    }

    public void setDisplayGain(float gain) {
        displayGain = Math.max(0.01f, gain);
        postInvalidateOnAnimation();
    }

    public float getDisplayGain() {
        return displayGain;
    }

    public void setAutoScale(boolean autoScale) {
        this.autoScale = autoScale;
        postInvalidateOnAnimation();
    }

    public boolean isAutoScale() {
        return autoScale;
    }

    public void setWaveColor(int color) {
        wavePaint.setColor(color);
        postInvalidateOnAnimation();
    }

    public void setWaveWidth(float widthDp) {
        float density = getResources()
                .getDisplayMetrics()
                .density;
        wavePaint.setStrokeWidth(
                Math.max(0.5f, widthDp) * density
        );
        postInvalidateOnAnimation();
    }
}