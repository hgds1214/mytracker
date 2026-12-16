package com.zeus.tec.ui.GPR;


import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * GPR波列B扫显示控件。
 *
 * 每次addTrace(float[])添加一道完整波形。
 * 波列从左向右增加，超过maxTraceCount后自动向左滚动。
 */
public class GprWaveStackView extends View {

    /**
     * 波列缓存。
     *
     * 队首：最旧波列，位于最左侧。
     * 队尾：最新波列，位于最右侧。
     */
    private final Deque<float[]> traceQueue = new ArrayDeque<>();

    private final Object dataLock = new Object();

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint positivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint negativePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint positiveFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint negativeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /**
     * 临时绘制路径。
     */
    private final Path linePath = new Path();
    private final Path positiveFillPath = new Path();
    private final Path negativeFillPath = new Path();

    /**
     * 最大显示波列数。
     */
    private int maxTraceCount = 100;

    /**
     * 波形显示增益。
     */
    private float displayGain = 1.0f;

    /**
     * 每道波列占据本道间距的比例。
     *
     * 0.4：较窄
     * 0.8：紧密
     * 1.2：波列可能互相覆盖
     */
    private float traceWidthRatio = 0.75f;

    /**
     * 是否按每道最大绝对值自动归一化。
     */
    private boolean autoNormalize = true;

    /**
     * 固定幅值量程。
     *
     * autoNormalize=false时使用。
     */
    private float fixedAmplitudeRange = 32768f;

    /**
     * 是否填充正半波。
     */
    private boolean fillPositive = true;

    /**
     * 是否填充负半波。
     */
    private boolean fillNegative = false;

    /**
     * 是否显示网格。
     */
    private boolean showGrid = true;

    /**
     * 是否显示当前道数信息。
     */
    private boolean showTraceInfo = true;

    /**
     * 绘图边距。
     */
    private float plotLeft;
    private float plotTop;
    private float plotRight;
    private float plotBottom;

    private float density;

    public GprWaveStackView(Context context) {
        super(context);
        init();
    }

    /**
     * XML加载时调用。
     */
    public GprWaveStackView(
            Context context,
            @Nullable AttributeSet attrs
    ) {
        super(context, attrs);
        init();
    }

    public GprWaveStackView(
            Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        try {
            density = getResources()
                    .getDisplayMetrics()
                    .density;

            setBackgroundColor(Color.rgb(255, 250, 205));
            // setBackgroundColor(Color.WHITE);

            backgroundPaint.setColor(Color.rgb(255, 250, 205));
            backgroundPaint.setStyle(Paint.Style.FILL);

            gridPaint.setColor(Color.argb(70, 80, 80, 80));
            gridPaint.setStrokeWidth(0.7f * density);
            gridPaint.setStyle(Paint.Style.STROKE);

            axisPaint.setColor(Color.rgb(70, 70, 70));
            axisPaint.setStrokeWidth(1.0f * density);
            axisPaint.setStyle(Paint.Style.STROKE);

            /*
             * 正半波线条。
             */
            positivePaint.setColor(Color.rgb(220, 40, 30));
            positivePaint.setStrokeWidth(1.0f * density);
            positivePaint.setStyle(Paint.Style.STROKE);
            positivePaint.setStrokeJoin(Paint.Join.ROUND);
            positivePaint.setStrokeCap(Paint.Cap.ROUND);

            /*
             * 负半波线条。
             */
            negativePaint.setColor(Color.rgb(35, 35, 35));
            negativePaint.setStrokeWidth(1.0f * density);
            negativePaint.setStyle(Paint.Style.STROKE);
            negativePaint.setStrokeJoin(Paint.Join.ROUND);
            negativePaint.setStrokeCap(Paint.Cap.ROUND);

            positiveFillPaint.setColor(
                    Color.argb(150, 230, 45, 25)
            );
            positiveFillPaint.setStyle(Paint.Style.FILL);

            negativeFillPaint.setColor(
                    Color.argb(120, 20, 20, 20)
            );
            negativeFillPaint.setStyle(Paint.Style.FILL);

            textPaint.setColor(Color.rgb(60, 60, 60));
            textPaint.setTextSize(11f * density);
            textPaint.setStyle(Paint.Style.FILL);

            setBackgroundDisplayColor(
                    Color.WHITE
            );
            /*
             * 软件绘制对Path填充兼容更稳定。
             * 显示道数不太大时性能足够。
             */
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);

            /// /////////坐标轴参数
            axisTextPaint.setColor(Color.DKGRAY);

            axisTextPaint.setTextSize(28);


            cursorPaint.setColor(Color.RED);

            cursorPaint.setStrokeWidth(2);
            Initscalex();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 添加一道完整GPR波形。
     *
     * @param trace SampleBean.Sample
     */
    public void addTrace(@Nullable float[] trace) {
        if (trace == null || trace.length == 0) {
            return;
        }

        /*
         * 必须复制数组。
         *
         * 防止UDP接收线程后面复用或修改原数组，
         * 导致界面中的历史波列一起变化。
         */
        float[] traceCopy = Arrays.copyOf(
                trace,
                trace.length
        );

        synchronized (dataLock) {
            traceQueue.addLast(traceCopy);

            while (traceQueue.size() > maxTraceCount) {
                traceQueue.removeFirst();
            }
        }

        postInvalidateOnAnimation();
    }

    /**
     * 批量增加波列。
     *
     * UI一次刷新期间可能积累多道数据，
     * 应全部加入，不能只取最后一道。
     */
    public void addTraces(Iterable<float[]> traces) {
        if (traces == null) {
            return;
        }

        synchronized (dataLock) {
            for (float[] trace : traces) {
                if (trace == null || trace.length == 0) {
                    continue;
                }

                traceQueue.addLast(
                        Arrays.copyOf(trace, trace.length)
                );
            }

            while (traceQueue.size() > maxTraceCount) {
                traceQueue.removeFirst();
            }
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

        canvas.drawRect(0, 0, width, height, backgroundPaint);

        calculatePlotArea(width, height);

        if (showGrid) {
            drawGrid(canvas);
        }

        drawAxes(canvas);

        float[][] traces;

        synchronized (dataLock) {
            if (traceQueue.isEmpty()) {
                drawEmptyText(canvas);
                return;
            }

            traces = traceQueue.toArray(new float[0][]);
        }

        drawTraceStack(canvas, traces);

        if (showTraceInfo) {
            drawTraceInfo(canvas, traces.length);
        }
        drawTraceAxis(canvas);

        drawTimeAxis(canvas);

       // drawCursor(canvas);
    }

    private void calculatePlotArea(
            int width,
            int height
    ) {
        plotLeft = 42f * density;
        plotTop = 18f * density;
        plotRight = width - 12f * density;
        plotBottom = height - 28f * density;

        if (plotRight <= plotLeft) {
            plotRight = width;
        }

        if (plotBottom <= plotTop) {
            plotBottom = height;
        }
    }

    private void drawGrid(Canvas canvas) {
        int horizontalCount = 10;
        int verticalCount = 10;

        float plotWidth = plotRight - plotLeft;
        float plotHeight = plotBottom - plotTop;

        for (int i = 0; i <= horizontalCount; i++) {
            float x = plotLeft
                    + plotWidth * i / horizontalCount;

            canvas.drawLine(
                    x,
                    plotTop,
                    x,
                    plotBottom,
                    gridPaint
            );
        }

        for (int i = 0; i <= verticalCount; i++) {
            float y = plotTop
                    + plotHeight * i / verticalCount;

            canvas.drawLine(
                    plotLeft,
                    y,
                    plotRight,
                    y,
                    gridPaint
            );
        }
    }

    private void drawAxes(Canvas canvas) {
        canvas.drawLine(
                plotLeft,
                plotTop,
                plotLeft,
                plotBottom,
                axisPaint
        );

        canvas.drawLine(
                plotLeft,
                plotBottom,
                plotRight,
                plotBottom,
                axisPaint
        );

        canvas.drawText(
                "采样深度",
                0f * density,
                plotTop-5f + 0f * density,
                textPaint
        );

        String horizontalTitle = "波列方向 →";

        canvas.drawText(
                horizontalTitle,
                plotRight
                        - textPaint.measureText(horizontalTitle),
                getHeight() - 7f * density,
                textPaint
        );
    }

    private void drawTraceStack(Canvas canvas, float[][] traces) {
        int traceCount = traces.length;

        if (traceCount == 0) {
            return;
        }

        float plotWidth = plotRight - plotLeft;
        float plotHeight = plotBottom - plotTop;

        /*
         * 始终按照maxTraceCount计算道间距。
         *
         * 这样刚开始只有少量波列时，数据从左侧向右增加，
         * 不会自动均匀铺满整个屏幕。
         */
        float traceSpacing = plotWidth / Math.max(maxTraceCount, 1)*scaleX;

        float amplitudeWidth =
                traceSpacing * traceWidthRatio;

        canvas.save();
        canvas.clipRect(
                plotLeft,
                plotTop,
                plotRight,
                plotBottom
        );

        for (int traceIndex = 0;
             traceIndex < traceCount;
             traceIndex++) {

            float[] trace = traces[traceIndex];

            if (trace == null || trace.length == 0) {
                continue;
            }

            /*
             * 每道波列基线。
             *
             * 第一列在左侧，最新波列逐渐向右增加。
             */
            float baseX = plotLeft
                    + traceSpacing * traceIndex
                    + traceSpacing * 0.5f;

            float amplitudeRange;

            if (autoNormalize) {
                amplitudeRange = findMaxAbsolute(trace);
            } else {
                amplitudeRange = fixedAmplitudeRange;
            }

            if (!Float.isFinite(amplitudeRange)
                    || amplitudeRange < 1.0e-6f) {
                amplitudeRange = 1f;
            }

            /*
             * 绘制本道垂直基线。
             */
            canvas.drawLine(
                    baseX,
                    plotTop,
                    baseX,
                    plotBottom,
                    gridPaint
            );

            drawSingleTrace(
                    canvas,
                    trace,
                    baseX,
                    amplitudeWidth,
                    amplitudeRange,
                    plotHeight
            );
        }

        canvas.restore();
    }

    /**
     * 绘制单道竖向波列。
     */
    private void drawSingleTrace(
            Canvas canvas,
            float[] trace,
            float baseX,
            float amplitudeWidth,
            float amplitudeRange,
            float plotHeight
    ) {
        linePath.reset();

        boolean hasStarted = false;

        for (int i = 0; i < trace.length; i++) {
            float value = trace[i];

            if (!Float.isFinite(value)) {
                value = 0f;
            }

            float normalized =
                    value / amplitudeRange;

            normalized *= displayGain;

            /*
             * 避免波列无限越界。
             * 放宽到1.5，使相邻波列允许有少量重叠。
             */
            normalized = Math.max(
                    -1.5f,
                    Math.min(1.5f, normalized)
            );

            float x = baseX
                    + normalized * amplitudeWidth;

            float y;

            if (trace.length == 1) {
                y = plotTop;
            } else {
                y = plotTop
                        + i * plotHeight
                        / (trace.length - 1f);
            }

            if (!hasStarted) {
                linePath.moveTo(x, y);
                hasStarted = true;
            } else {
                linePath.lineTo(x, y);
            }
        }

        /*
         * 半波填充应先绘制，再绘制波形线。
         */
        if (fillPositive) {
            buildHalfWaveFillPath(
                    trace,
                    baseX,
                    amplitudeWidth,
                    amplitudeRange,
                    plotHeight,
                    true,
                    positiveFillPath
            );

            canvas.drawPath(
                    positiveFillPath,
                    positiveFillPaint
            );
        }

        if (fillNegative) {
            buildHalfWaveFillPath(
                    trace,
                    baseX,
                    amplitudeWidth,
                    amplitudeRange,
                    plotHeight,
                    false,
                    negativeFillPath
            );

            canvas.drawPath(
                    negativeFillPath,
                    negativeFillPaint
            );
        }

        /*
         * 先画整体黑色轮廓。
         */
        canvas.drawPath(linePath, negativePaint);

        /*
         * 再画正半波红色线段。
         */
        drawPositiveSegments(
                canvas,
                trace,
                baseX,
                amplitudeWidth,
                amplitudeRange,
                plotHeight
        );
    }

    /**
     * 绘制正半波红色线段。
     */
    private void drawPositiveSegments(
            Canvas canvas,
            float[] trace,
            float baseX,
            float amplitudeWidth,
            float amplitudeRange,
            float plotHeight
    ) {
        Path positivePath = new Path();
        boolean drawing = false;

        for (int i = 0; i < trace.length; i++) {
            float value = trace[i];

            if (!Float.isFinite(value)) {
                value = 0f;
            }

            float normalized =
                    value / amplitudeRange
                            * displayGain;

            normalized = Math.max(
                    -1.5f,
                    Math.min(1.5f, normalized)
            );

            float x = baseX
                    + normalized * amplitudeWidth;

            float y = trace.length == 1
                    ? plotTop
                    : plotTop
                    + i * plotHeight
                    / (trace.length - 1f);

            if (value >= 0f) {
                if (!drawing) {
                    positivePath.moveTo(x, y);
                    drawing = true;
                } else {
                    positivePath.lineTo(x, y);
                }
            } else {
                if (drawing) {
                    canvas.drawPath(
                            positivePath,
                            positivePaint
                    );

                    positivePath.reset();
                    drawing = false;
                }
            }
        }

        if (drawing) {
            canvas.drawPath(
                    positivePath,
                    positivePaint
            );
        }
    }

    /**
     * 构造正半波或负半波填充区域。
     */
    private void buildHalfWaveFillPath(
            float[] trace,
            float baseX,
            float amplitudeWidth,
            float amplitudeRange,
            float plotHeight,
            boolean positive,
            Path outputPath
    ) {
        outputPath.reset();

        boolean segmentStarted = false;
        float segmentStartY = 0f;
        float previousY = 0f;

        for (int i = 0; i < trace.length; i++) {
            float value = trace[i];

            if (!Float.isFinite(value)) {
                value = 0f;
            }

            boolean matches = positive
                    ? value >= 0f
                    : value <= 0f;

            float normalized =
                    value / amplitudeRange
                            * displayGain;

            normalized = Math.max(
                    -1.5f,
                    Math.min(1.5f, normalized)
            );

            float x = baseX
                    + normalized * amplitudeWidth;

            float y = trace.length == 1
                    ? plotTop
                    : plotTop
                    + i * plotHeight
                    / (trace.length - 1f);

            if (matches) {
                if (!segmentStarted) {
                    outputPath.moveTo(baseX, y);
                    outputPath.lineTo(x, y);

                    segmentStartY = y;
                    segmentStarted = true;
                } else {
                    outputPath.lineTo(x, y);
                }

                previousY = y;
            } else if (segmentStarted) {
                outputPath.lineTo(baseX, previousY);
                outputPath.lineTo(baseX, segmentStartY);
                outputPath.close();

                segmentStarted = false;
            }
        }

        if (segmentStarted) {
            outputPath.lineTo(baseX, previousY);
            outputPath.lineTo(baseX, segmentStartY);
            outputPath.close();
        }
    }

    private float findMaxAbsolute(float[] trace) {
        float maxAbs = 0f;

        for (float value : trace) {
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

    private void drawEmptyText(Canvas canvas) {
        String text = "等待波列数据";

        float x = (plotLeft + plotRight) * 0.5f
                - textPaint.measureText(text) * 0.5f;

        float y = (plotTop + plotBottom) * 0.5f
                - textPaint.ascent() * 0.5f;

        canvas.drawText(text, x, y, textPaint);
    }

    private void drawTraceInfo(Canvas canvas, int currentCount
    ) {
        String info = "当前显示：" + currentCount + " / " + maxTraceCount + " 道";
        canvas.drawText(info, plotRight - 100f * density, plotTop - 4f * density, textPaint);
    }

    public void clear() {
        synchronized (dataLock) {
            traceQueue.clear();
        }

        postInvalidateOnAnimation();
    }

    /**
     * 设置最大显示道数。
     *
     * 例如：
     * 50：波列较宽
     * 100：中等
     * 200：较密集
     */
    public void setMaxTraceCount(int count) {
        maxTraceCount = Math.max(1, count);

        synchronized (dataLock) {
            while (traceQueue.size() > maxTraceCount) {
                traceQueue.removeFirst();
            }
        }

        postInvalidateOnAnimation();
    }

    public int getMaxTraceCount() {
        return maxTraceCount;
    }

    public int getCurrentTraceCount() {
        synchronized (dataLock) {
            return traceQueue.size();
        }
    }

    public void setDisplayGain(float gain) {
        displayGain = Math.max(0.01f, gain);
        postInvalidateOnAnimation();
    }

    public float getDisplayGain() {
        return displayGain;
    }

    public void setTraceWidthRatio(float ratio) {
        traceWidthRatio = Math.max(
                0.05f,
                Math.min(2.5f, ratio)
        );

        postInvalidateOnAnimation();
    }

    public void setAutoNormalize(boolean enabled) {
        autoNormalize = enabled;
        postInvalidateOnAnimation();
    }

    public void setFixedAmplitudeRange(float range) {
        fixedAmplitudeRange = Math.max(1.0e-6f, range);
        postInvalidateOnAnimation();
    }

    public void setFillPositive(boolean enabled) {
        fillPositive = enabled;
        postInvalidateOnAnimation();
    }

    public void setFillNegative(boolean enabled) {
        fillNegative = enabled;
        postInvalidateOnAnimation();
    }

    public void setShowGrid(boolean enabled) {
        showGrid = enabled;
        postInvalidateOnAnimation();
    }

    public void setShowTraceInfo(boolean enabled) {
        showTraceInfo = enabled;
        postInvalidateOnAnimation();
    }

    public void setBackgroundDisplayColor(int color) {
        backgroundPaint.setColor(color);
        setBackgroundColor(color);
        postInvalidateOnAnimation();
    }

    public void setPositiveColor(int color) {
        positivePaint.setColor(color);
        postInvalidateOnAnimation();
    }

    public void setNegativeColor(int color) {
        negativePaint.setColor(color);
        postInvalidateOnAnimation();
    }

    public void setPositiveFillColor(int color) {
        positiveFillPaint.setColor(color);
        postInvalidateOnAnimation();
    }

    public void setNegativeFillColor(int color) {
        negativeFillPaint.setColor(color);
        postInvalidateOnAnimation();
    }

    //========================
// 坐标参数
//========================

    private float sampleInterval = 1f;// ns/采样点1000Mhz 1000*1000*1000

    private float velocity = 0.1f;// m/ns，例如混凝土/土体 5120

    private boolean showDepthAxis = true;

    private Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);


    private Paint cursorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private void drawTraceAxis(Canvas canvas){
        int count = traceQueue.size();
        if(count==0)
            return;
        float width = plotRight-plotLeft;
        float spacing = width / maxTraceCount;
        for(int i=0;i<count;i+=20){
            float x = plotLeft+ i*spacing;
            canvas.drawLine(x, plotBottom+15, x, plotBottom, axisPaint);
            canvas.drawText(String.valueOf(i), x+5, plotBottom+43, axisTextPaint);
        }
    }

    private void drawTimeAxis(Canvas canvas){
        if(traceQueue.isEmpty())
            return;
        float height = plotBottom-plotTop;
        float maxTime = traceQueue.peekLast().length * sampleInterval;
        for(int i=0;i<=5;i++){
            float y = plotTop+ height*i/5;
            float time = maxTime*i/5;
           // canvas.drawText(String.format("%.1fns", time), 5, y, axisTextPaint);
            if(showDepthAxis){
                float depth = time*velocity/2;
                canvas.drawText(String.format("%.1fm", depth), 5, y+25, axisTextPaint);
            }
        }
    }
/// ///增加缩放和拖动
private float scaleX=1.0f;
    private float scaleY=1.0f;
    private float offsetX=0;
    private float offsetY=0;
    private ScaleGestureDetector scaleDetector;
    private float lastX;
    private float lastY;
    private void Initscalex ()
    {
        scaleDetector =
                new ScaleGestureDetector(
                        getContext(),
                        new ScaleGestureDetector.SimpleOnScaleGestureListener(){
                            @Override
                            public boolean onScale(ScaleGestureDetector detector){

                                scaleX*=detector.getScaleFactor();
                                scaleX=Math.max(0.5f, Math.min(5, scaleX));
                                invalidate();
                                return true;
                            }
                        });
    }
/**
 *
 * 触摸事件
 * */
    @Override
    public boolean onTouchEvent(MotionEvent event){
        scaleDetector.onTouchEvent(event);
        switch(event.getAction()){
            case MotionEvent.ACTION_DOWN:
                lastX=event.getX();
                lastY=event.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                if(event.getPointerCount()==1){
                    float dx = event.getX()-lastX;
                    float dy = event.getY()-lastY;
                    offsetX+=dx;
                    offsetY+=dy;
                    invalidate();
                    lastX= event.getX();
                    lastY= event.getY();
                }
                break;
        }
        return true;

    }

    private float cursorX=-1;

    private int cursorTrace=-1;





}
