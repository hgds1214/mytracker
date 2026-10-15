package com.zeus.tec.ui.CMSW;


import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

public class AnchorModelView extends View {

    private Paint fillPaint;
    private Paint strokePaint;
    private Paint rodPaint;
    private Paint textPaint;
    private Paint smallTextPaint;
    private Paint warnPaint;

    private float exposedLength = 150f;     // 外露长度
    private float totalLength = 2300f;      // 锚杆长度
    private float freeLength = 1350f;       // 无锚固长度
    private float anchoringLength = 800f;   // 锚固长度

    private boolean lengthError = false;

    public AnchorModelView(Context context) {
        super(context);
        init();
    }

    public AnchorModelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AnchorModelView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);

        strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(2.2f));
        strokePaint.setColor(Color.parseColor("#111827"));
        strokePaint.setStrokeCap(Paint.Cap.SQUARE);

        rodPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rodPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#111827"));
        textPaint.setTextSize(sp(11));
        textPaint.setFakeBoldText(true);
        textPaint.setTextAlign(Paint.Align.CENTER);

        smallTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        smallTextPaint.setColor(Color.parseColor("#667085"));
        smallTextPaint.setTextSize(sp(11));
        smallTextPaint.setTextAlign(Paint.Align.CENTER);

        warnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        warnPaint.setColor(Color.parseColor("#D92D20"));
        warnPaint.setTextSize(sp(12));
        warnPaint.setFakeBoldText(true);
        warnPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setLengths(float exposedLength,
                           float totalLength,
                           float freeLength,
                           float anchoringLength) {

        this.exposedLength = Math.max(0, exposedLength);
        this.totalLength = Math.max(1, totalLength);
        this.freeLength = Math.max(0, freeLength);
        this.anchoringLength = Math.max(0, anchoringLength);

        float sum = this.exposedLength + this.freeLength + this.anchoringLength;
        lengthError = Math.abs(sum - this.totalLength) > 1.0f;

        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();

        drawBackground(canvas, w, h);

        float paddingLeft = dp(24);
        float paddingRight = dp(20);

        float modelTop = dp(24);
        float modelHeight = dp(40);
        float modelBottom = modelTop + modelHeight;
        float rodY = modelTop + modelHeight / 2f;

        float totalStartX = paddingLeft + dp(28);
        float totalEndX = w - paddingRight;

        float availableWidth = totalEndX - totalStartX;
        if (availableWidth <= 0) {
            return;
        }

        float scaleBase = totalLength;
        if (scaleBase <= 0) {
            scaleBase = exposedLength + freeLength + anchoringLength;
        }
        if (scaleBase <= 0) {
            scaleBase = 1;
        }

        float exposedPx = availableWidth * exposedLength / scaleBase;
        float freePx = availableWidth * freeLength / scaleBase;
        float anchorPx = availableWidth * anchoringLength / scaleBase;

        float minExposedPx = dp(42);
        if (exposedLength > 0 && exposedPx < minExposedPx) {
            exposedPx = minExposedPx;
        }

        float surfaceX = totalStartX + exposedPx;
        float anchorStartX = surfaceX + freePx;

        if (anchorStartX > totalEndX - dp(30)) {
            anchorStartX = totalEndX - dp(30);
        }

        drawAnchorBody(canvas, totalStartX, totalEndX, surfaceX, anchorStartX, modelTop, modelBottom, rodY);
        drawDimensionLines(canvas, totalStartX, totalEndX, surfaceX, anchorStartX, modelBottom);

        if (lengthError) {
            canvas.drawText(
                    "长度关系提示：锚杆长度 ≠ 外露长度 + 无锚固长度 + 锚固长度",
                    w / 2f,
                    h - dp(12),
                    warnPaint
            );
        }
    }

    private void drawBackground(Canvas canvas, int w, int h) {
        RectF rect = new RectF(dp(1), dp(1), w - dp(1), h - dp(1));

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setShader(new LinearGradient(
                0, 0, 0, h,
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#F3F6FA"),
                Shader.TileMode.CLAMP
        ));

        canvas.drawRoundRect(rect, dp(14), dp(14), bgPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
        borderPaint.setColor(Color.parseColor("#CBD6E2"));
        canvas.drawRoundRect(rect, dp(14), dp(14), borderPaint);
    }

    private void drawAnchorBody(Canvas canvas,
                                float totalStartX,
                                float totalEndX,
                                float surfaceX,
                                float anchorStartX,
                                float modelTop,
                                float modelBottom,
                                float rodY) {

        // 无锚固段白色区域
        RectF freeRect = new RectF(surfaceX, modelTop, anchorStartX, modelBottom);
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#FFFFFF"));
        canvas.drawRect(freeRect, fillPaint);

        // 锚固段灰色区域
        RectF anchorRect = new RectF(anchorStartX, modelTop, totalEndX, modelBottom);
        fillPaint.setShader(new LinearGradient(
                anchorStartX, modelTop,
                totalEndX, modelBottom,
                Color.parseColor("#A4A7AA"),
                Color.parseColor("#6F7378"),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(anchorRect, fillPaint);
        fillPaint.setShader(null);

        // 外框
        canvas.drawRect(new RectF(surfaceX, modelTop, totalEndX, modelBottom), strokePaint);

        // 锚固分界线
        canvas.drawLine(anchorStartX, modelTop, anchorStartX, modelBottom, strokePaint);

        // 杆体
        float rodHalfH = dp(5.5f);
        RectF rodRect = new RectF(totalStartX, rodY - rodHalfH, totalEndX - dp(4), rodY + rodHalfH);

        rodPaint.setShader(new LinearGradient(
                0, rodY - rodHalfH,
                0, rodY + rodHalfH,
                Color.parseColor("#8B747C"),
                Color.parseColor("#5E4A52"),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rodRect, dp(2), dp(2), rodPaint);
        rodPaint.setShader(null);

        Paint rodStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        rodStroke.setStyle(Paint.Style.STROKE);
        rodStroke.setStrokeWidth(dp(1.6f));
        rodStroke.setColor(Color.parseColor("#111827"));
        canvas.drawRoundRect(rodRect, dp(2), dp(2), rodStroke);

        // 托盘 / 垫板
        RectF plate = new RectF(surfaceX - dp(10), modelTop - dp(18), surfaceX - dp(2), modelBottom + dp(18));
        fillPaint.setColor(Color.parseColor("#2B2F36"));
        canvas.drawRoundRect(plate, dp(2), dp(2), fillPaint);
        canvas.drawRoundRect(plate, dp(2), dp(2), strokePaint);

        // 螺母和垫圈
        //drawNut(canvas, surfaceX - dp(44), rodY, dp(14));
        drawWasher(canvas, surfaceX - dp(20), rodY, dp(8), dp(26));

        // 左侧外露端头
        RectF endRod = new RectF(totalStartX - dp(10), rodY - rodHalfH, totalStartX + dp(8), rodY + rodHalfH);
        fillPaint.setColor(Color.parseColor("#8B747C"));
        canvas.drawRoundRect(endRod, dp(2), dp(2), fillPaint);
        canvas.drawRoundRect(endRod, dp(2), dp(2), rodStroke);
    }

    private void drawWasher(Canvas canvas, float centerX, float centerY, float width, float height) {
        RectF washer = new RectF(
                centerX - width,
                centerY - height / 2f,
                centerX + width,
                centerY + height / 2f
        );
        fillPaint.setColor(Color.parseColor("#5B6068"));
        canvas.drawRoundRect(washer, dp(2), dp(2), fillPaint);
        canvas.drawRoundRect(washer, dp(2), dp(2), strokePaint);
    }

    private void drawNut(Canvas canvas, float centerX, float centerY, float radius) {
        Path path = new Path();

        for (int i = 0; i < 6; i++) {
            double angle = Math.PI / 6 + i * Math.PI / 3;
            float x = centerX + (float) Math.cos(angle) * radius;
            float y = centerY + (float) Math.sin(angle) * radius;

            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        path.close();

        fillPaint.setColor(Color.parseColor("#3F444C"));
        canvas.drawPath(path, fillPaint);
        canvas.drawPath(path, strokePaint);
    }

    private void drawDimensionLines(Canvas canvas,
                                    float totalStartX,
                                    float totalEndX,
                                    float surfaceX,
                                    float anchorStartX,
                                    float modelBottom) {

        float dimY1 = modelBottom + dp(30);
        float dimY2 = modelBottom + dp(86);

        // 外露长度
        drawDimension(canvas,
                totalStartX,
                surfaceX,
                dimY1,
                "外露",
                exposedLength);

        // 无锚固长度
        drawDimension(canvas,
                surfaceX,
                anchorStartX,
                dimY1,
                "自由段长度",
                freeLength);

        // 锚固长度
        drawDimension(canvas,
                anchorStartX,
                totalEndX,
                dimY1,
                "锚固长度",
                anchoringLength);

        // 锚杆长度
        drawDimension(canvas,
                totalStartX,
                totalEndX,
                dimY2,
                "锚杆长度",
                totalLength);
    }

    private void drawDimension(Canvas canvas,
                               float startX,
                               float endX,
                               float y,
                               String label,
                               float value) {

        if (endX - startX < dp(10)) {
            return;
        }

        Paint linePaint = strokePaint;
        linePaint.setStrokeWidth(dp(1.6f));
        linePaint.setColor(Color.parseColor("#111827"));

        float tickTop = y - dp(22);
        float tickBottom = y + dp(20);

        canvas.drawLine(startX, tickTop, startX, tickBottom, linePaint);
        canvas.drawLine(endX, tickTop, endX, tickBottom, linePaint);

        canvas.drawLine(startX, y, endX, y, linePaint);

        drawArrow(canvas, startX, y, true);
        drawArrow(canvas, endX, y, false);

        String text = label + "  " + formatLength(value);
        drawTextWithBg(canvas, text, (startX + endX) / 2f, y + dp(28));
    }

    private void drawArrow(Canvas canvas, float x, float y, boolean left) {
        float arrow = dp(7);

        Path path = new Path();

        if (left) {
            path.moveTo(x, y);
            path.lineTo(x + arrow, y - arrow / 2f);
            path.lineTo(x + arrow, y + arrow / 2f);
        } else {
            path.moveTo(x, y);
            path.lineTo(x - arrow, y - arrow / 2f);
            path.lineTo(x - arrow, y + arrow / 2f);
        }

        path.close();

        fillPaint.setColor(Color.parseColor("#111827"));
        canvas.drawPath(path, fillPaint);
    }

    private void drawTextWithBg(Canvas canvas, String text, float centerX, float baselineY) {
        float textWidth = textPaint.measureText(text);
        Paint.FontMetrics fm = textPaint.getFontMetrics();

        RectF bg = new RectF(
                centerX - textWidth / 2f - dp(6),
                baselineY + fm.ascent - dp(3),
                centerX + textWidth / 2f + dp(6),
                baselineY + fm.descent + dp(3)
        );

        fillPaint.setColor(Color.parseColor("#F8FAFD"));
        canvas.drawRoundRect(bg, dp(5), dp(5), fillPaint);

        canvas.drawText(text, centerX, baselineY, textPaint);
    }
    public Bitmap createBitmapSafely(int defaultWidth, int defaultHeight) {
        int w = getWidth() > 0 ? getWidth() : defaultWidth;
        int h = getHeight() > 0 ? getHeight() : defaultHeight;

        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        if (getWidth() == 0 || getHeight() == 0) {
            measure(
                    MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
            );
            layout(0, 0, w, h);
        }

        draw(canvas);
        return bitmap;
    }
    private String formatLength(float value) {
        if (value == (int) value) {
            return String.format(Locale.CHINA, "%d mm", (int) value);
        }
        return String.format(Locale.CHINA, "%.1f mm", value);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}