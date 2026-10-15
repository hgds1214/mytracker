package com.zeus.tec.ui.GPR;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.util.AttributeSet;
import androidx.annotation.Nullable;
import java.util.Arrays;
public class GprBScanView extends View {

    /**
     * B扫缓存图像。
     * 宽度对应显示的雷达道数，高度对应每道采样点数。
     */
    private Bitmap bScanBitmap;

    /**
     * 用于生成一整列像素，避免逐点调用 Bitmap.setPixel()。
     */
    private int[] tracePixels;

    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Rect srcRect = new Rect();
    private final Rect dstRect = new Rect();

    /**
     * 当前采样点数。
     */
    private int sampleLength;

    /**
     * 当前缓存宽度，即最多显示多少道。
     */
    private int traceCapacity;

    /**
     * 新增一道时横向占用的像素数。
     * 设为1表示每道一列像素。
     */
    private int tracePixelWidth = 5;

    /**
     * 灰度显示增益。
     */
    private float displayGain = 1.0f;

    /**
     * 是否采用每道独立归一化。
     */
    private boolean autoNormalize = true;

    /**
     * 黑白反转。
     */
    private boolean invertGray = false;

    private final Object bitmapLock = new Object();

    public GprBScanView(Context context) {
        super(context);
        init(context, null);
    }

    /**
     * XML加载自定义View时主要调用这个构造函数。
     */
    public GprBScanView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public GprBScanView(
            Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, @Nullable AttributeSet attrs) {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        bitmapPaint.setFilterBitmap(false);
        bitmapPaint.setDither(false);

        backgroundPaint.setColor(Color.BLACK);
        backgroundPaint.setStyle(Paint.Style.FILL);

        setBackgroundColor(Color.BLACK);
    }

    /**
     * View尺寸确定后创建Bitmap。
     *
     * 不建议在构造函数中使用getWidth/getHeight，因为此时一般为0。
     */
    @Override
    protected void onSizeChanged(
            int width,
            int height,
            int oldWidth,
            int oldHeight
    ) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);

        if (width <= 0 || height <= 0) {
            return;
        }

        traceCapacity = width;

        /*
         * sampleLength尚未确定时，暂时以View高度创建。
         * 收到第一道数据后会根据实际SampleLength重新创建。
         */
        int bitmapHeight = sampleLength > 0 ? sampleLength : height;

        createBitmap(traceCapacity, bitmapHeight);
    }

    private void createBitmap(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        synchronized (bitmapLock) {
            if (bScanBitmap != null
                    && !bScanBitmap.isRecycled()
                    && bScanBitmap.getWidth() == width
                    && bScanBitmap.getHeight() == height) {
                return;
            }

            recycleBitmapLocked();

            bScanBitmap = Bitmap.createBitmap(
                    width,
                    height,
                    Bitmap.Config.ARGB_8888
            );

            bScanBitmap.eraseColor(Color.BLACK);

            tracePixels = new int[height];
        }

        postInvalidateOnAnimation();
    }

    /**
     * 增加一条完整雷达道。
     *
     * SampleBean中的Sample数组可直接传入：
     * bScanView.addTrace(bean.Sample);
     */
    public void addTrace(@Nullable float[] trace) {
        if (trace == null || trace.length == 0) {
            return;
        }

        /*
         * 第一次收到数据或者采样点数变化时，重建缓存。
         */
        if (sampleLength != trace.length) {
            sampleLength = trace.length;

            int width = getWidth() > 0 ? getWidth() : 1;
            traceCapacity = width;
            createBitmap(traceCapacity, sampleLength);
        }
        synchronized (bitmapLock) {
            if (bScanBitmap == null || bScanBitmap.isRecycled()) {
                return;
            }
            float min = Float.MAX_VALUE;
            float max = -Float.MAX_VALUE;
            if (autoNormalize) {
                for (float value : trace) {
                    if (!Float.isFinite(value)) {
                        continue;
                    }
                    if (value < min) {
                        min = value;
                    }
                    if (value > max) {
                        max = value;
                    }
                }
                if (min == Float.MAX_VALUE || max == -Float.MAX_VALUE) {
                    min = -1f;
                    max = 1f;
                }
            } else {
                /*
                 * 固定幅值范围可根据你的ADC量程调整。
                 */
                min = -32768f;
                max = 32767f;
            }
            float center = (max + min) * 0.5f;
            float halfRange = Math.max((max - min) * 0.5f, 1.0e-6f);
            int bitmapWidth = bScanBitmap.getWidth();
            int bitmapHeight = bScanBitmap.getHeight();
            Canvas bitmapCanvas = new Canvas(bScanBitmap);
            /*
             * 旧图向左移动，为最右侧新道腾出空间。
             */
            if (tracePixelWidth < bitmapWidth) {
                srcRect.set(
                        tracePixelWidth,
                        0,
                        bitmapWidth,
                        bitmapHeight
                );

                dstRect.set(
                        0,
                        0,
                        bitmapWidth - tracePixelWidth,
                        bitmapHeight
                );

                bitmapCanvas.drawBitmap(
                        bScanBitmap,
                        srcRect,
                        dstRect,
                        bitmapPaint
                );
            }
            Arrays.fill(tracePixels, Color.BLACK);
            for (int y = 0; y < bitmapHeight; y++) {
                /*
                 * Bitmap高度一般等于采样点数。
                 * 保留映射逻辑，避免后面尺寸变化时越界。
                 */
                int sampleIndex = Math.round(
                        y * (trace.length - 1f)
                                / Math.max(bitmapHeight - 1f, 1f)
                );

                sampleIndex = Math.max(
                        0,
                        Math.min(sampleIndex, trace.length - 1)
                );

                float value = trace[sampleIndex];

                if (!Float.isFinite(value)) {
                    value = center;
                }

                float normalized = (value - center) / halfRange;
                normalized *= displayGain;

                normalized = Math.max(-1f, Math.min(1f, normalized));

                /*
                 * 将[-1,1]映射到[0,255]。
                 * 保留正负振幅，比直接Math.abs更适合雷达灰度图。
                 */
                int gray = Math.round((normalized + 1f) * 127.5f);
                gray = Math.max(0, Math.min(255, gray));

                if (invertGray) {
                    gray = 255 - gray;
                }

                tracePixels[y] = Color.rgb(gray, gray, gray);
            }
            /*
             * 将新道写入最右侧。
             */
            for (int x = bitmapWidth - tracePixelWidth;
                 x < bitmapWidth;
                 x++) {
                if (x < 0) {
                    continue;
                }
                bScanBitmap.setPixels(
                        tracePixels,
                        0,
                        1,
                        x,
                        0,
                        1,
                        bitmapHeight
                );
            }
        }

        /*
         * addTrace可能由非UI线程调用，使用线程安全刷新方法。
         */
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.drawRect(
                0,
                0,
                getWidth(),
                getHeight(),
                backgroundPaint
        );

        synchronized (bitmapLock) {
            if (bScanBitmap == null || bScanBitmap.isRecycled()) {
                return;
            }

            srcRect.set(
                    0,
                    0,
                    bScanBitmap.getWidth(),
                    bScanBitmap.getHeight()
            );

            dstRect.set(
                    0,
                    0,
                    getWidth(),
                    getHeight()
            );

            canvas.drawBitmap(
                    bScanBitmap,
                    srcRect,
                    dstRect,
                    bitmapPaint
            );
        }
    }

    public void clear() {
        synchronized (bitmapLock) {
            if (bScanBitmap != null && !bScanBitmap.isRecycled()) {
                bScanBitmap.eraseColor(Color.BLACK);
            }
        }

        postInvalidateOnAnimation();
    }

    public void setDisplayGain(float gain) {
        displayGain = Math.max(0.01f, gain);
    }

    public float getDisplayGain() {
        return displayGain;
    }

    public void setAutoNormalize(boolean autoNormalize) {
        this.autoNormalize = autoNormalize;
    }

    public void setInvertGray(boolean invertGray) {
        this.invertGray = invertGray;
        postInvalidateOnAnimation();
    }

    public void setTracePixelWidth(int width) {
        tracePixelWidth = Math.max(1, width);
    }

    private void recycleBitmapLocked() {
        if (bScanBitmap != null && !bScanBitmap.isRecycled()) {
            bScanBitmap.recycle();
        }

        bScanBitmap = null;
        tracePixels = null;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        synchronized (bitmapLock) {
            recycleBitmapLocked();
        }
    }
}

