package com.zeus.tec.ui.dpld;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import com.zeus.tec.R;

import java.util.Locale;

public class BoreholeModelView extends View {

    private float standDepth = 0;
    private float drillRodLength = 0;
    private float coreTubeLength = 0;

    // 绘图
    private Paint paint;
    private Paint textPaint;
    private Paint dashedPaint;

    private Bitmap rigBitmap;

    private float density;

    public BoreholeModelView(Context context) {
        super(context);
        init(context);
    }

    public BoreholeModelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {

        density = getResources().getDisplayMetrics().density;

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setTypeface(Typeface.create(
                Typeface.DEFAULT,
                Typeface.BOLD
        ));

        dashedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 如果你有透明背景钻机图片
         rigBitmap = BitmapFactory.decodeResource(
                getResources(),
                R.mipmap.drilling_rig_front
         );
    }

    public void setData(float standDepth,float drillRodLength, float coreTubeLength) {

        this.standDepth = Math.max(0, standDepth);
        this.drillRodLength = Math.max(0, drillRodLength);
        this.coreTubeLength = Math.max(0, coreTubeLength);

        invalidate();
    }

    public float getHoleDepth() {

        return standDepth+ drillRodLength + coreTubeLength;
    }


    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float totalDepth = getHoleDepth();
        if (totalDepth <= 0) {
           // drawEmpty(canvas);
            return;
        }
        /*
         * ==========================
         * 整体布局
         * ==========================
         */

        // 模型中心轴稍微偏右
        float centerX = width * 0.5f;

        // 地表位置
        float surfaceY = dp(110);

        // 孔底
        float bottomY = height - dp(30);

        // 实际可绘制钻孔高度
        float usableHeight = bottomY - surfaceY;


        /*
         * ==========================
         * 三段高度计算
         * ==========================
         */

        float standH =
                usableHeight
                        * standDepth
                        / totalDepth;

        float rodH = usableHeight * drillRodLength / totalDepth;

        float coreH =
                usableHeight
                        * coreTubeLength
                        / totalDepth;


        /*
         * 小段保护：
         * 立杆或取芯管太短时，
         * 屏幕上至少保持可识别。
         */
        float minSegment = dp(20);

        if (standDepth > 0 && standH < minSegment) {
            standH = minSegment;
        }

        if (coreTubeLength > 0 && coreH < minSegment) {
            coreH = minSegment;
        }

        /*
         * 钻杆吸收剩余空间
         */
        rodH = usableHeight - standH - coreH;

        if (rodH < dp(40)) {
            rodH = dp(40);
        }


        float standBottom =
                surfaceY + standH;

        float rodBottom =
                standBottom + rodH;

        float coreBottom =
                bottomY;


        drawSurface(
                canvas,
                centerX,
                surfaceY
        );

        drawRig(
                canvas,
                centerX,
                surfaceY
        );

        drawBorehole(
                canvas,
                centerX,
                surfaceY,
                bottomY
        );

        drawStandSection(
                canvas,
                centerX,
                surfaceY,
                standBottom
        );

        drawRodSection(
                canvas,
                centerX,
                standBottom,
                rodBottom
        );

        drawCoreSection(
                canvas,
                centerX,
                rodBottom,
                coreBottom
        );

        drawTotalDimension(
                canvas,
                centerX,
                surfaceY,
                bottomY,
                totalDepth
        );

        drawSectionDimension(
                canvas,
                centerX,
                surfaceY,
                standBottom,
                "立杆进深",
                standDepth,
                0
        );

        drawSectionDimension(
                canvas,
                centerX,
                standBottom,
                rodBottom,
                "钻杆长度",
                drillRodLength,
                1
        );

        drawSectionDimension(
                canvas,
                centerX,
                rodBottom,
                coreBottom,
                "取芯管长度",
                coreTubeLength,
                2
        );

        drawDepthTicks(
                canvas,
                centerX,
                surfaceY,
                bottomY,
                totalDepth
        );
    }

    private void drawSurface(Canvas canvas, float centerX, float y) {

        paint.setColor(
                Color.parseColor("#38566F")
        );

        paint.setStrokeWidth(dp(2));

        canvas.drawLine(
                dp(35),
                y,
                getWidth() - dp(35),
                y,
                paint
        );


        // 地表虚线
        dashedPaint.setColor(
                Color.parseColor("#2F536E")
        );

        dashedPaint.setStrokeWidth(dp(1));

        dashedPaint.setPathEffect(
                new DashPathEffect(
                        new float[]{dp(5), dp(5)},
                        0
                )
        );

        canvas.drawLine(
                dp(35),
                y + dp(5),
                getWidth() - dp(35),
                y + dp(5),
                dashedPaint
        );


        drawSmallText(
                canvas,
                "孔口 / 地表",
                dp(42),
                y - dp(10),
                "#7894AD"
        );
    }

    private void drawBorehole(Canvas canvas, float centerX, float top, float bottom) {

        float holeWidth = dp(34);


        // 孔壁背景
        paint.setStyle(Paint.Style.FILL);

        paint.setColor(
                Color.parseColor("#152B3D")
        );

        canvas.drawRect(
                centerX - holeWidth / 2,
                top,
                centerX + holeWidth / 2,
                bottom,
                paint
        );


        // 孔壁边界
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(
                Color.parseColor("#355A74")
        );

        canvas.drawRect(
                centerX - holeWidth / 2,
                top,
                centerX + holeWidth / 2,
                bottom,
//                dp(6),
//                dp(6),
                paint
        );

        paint.setStyle(Paint.Style.FILL);
    }

    private void drawStandSection(
            Canvas canvas,
            float centerX,
            float top,
            float bottom) {

        float width = dp(6);

        paint.setColor(
                Color.parseColor("#4789B8")
        );

        canvas.drawRect(
                centerX - width / 2,
                top,
                centerX + width / 2,
                bottom,
//                dp(3),
//                dp(3),
                paint
        );


        // 金属高光
        paint.setColor(
                Color.parseColor("#91C6E8")
        );

        canvas.drawRect(
                centerX - width / 2 + dp(2),
                top + dp(2),
                centerX - width / 2 + dp(4),
                bottom - dp(2),
                paint
        );
    }

    private void drawRodSection(
            Canvas canvas,
            float centerX,
            float top,
            float bottom) {

        float width = dp(6);

        // 主体
        paint.setColor(
                Color.parseColor("#A8B3BC")
        );

        canvas.drawRect(
                centerX - width / 2,
                top,
                centerX + width / 2,
                bottom,
                paint
        );


        // 高光
        paint.setColor(
                Color.parseColor("#E2E8ED")
        );

        canvas.drawRect(
                centerX - width / 2 + dp(2),
                top,
                centerX - width / 2 + dp(4),
                bottom,
                paint
        );


        // 暗面
        paint.setColor(
                Color.parseColor("#67757F")
        );

        canvas.drawRect(
                centerX + width / 2 - dp(3),
                top,
                centerX + width / 2,
                bottom,
                paint
        );


        /*
         * 钻杆接头示意
         * 视觉上更像一节一节钻杆
         */

        paint.setColor(
                Color.parseColor("#495963")
        );

        float spacing = dp(20);

        for (float y = top + spacing;
             y < bottom;
             y += spacing) {

            canvas.drawRect(
                    centerX - width / 2 - dp(1),
                    y,
                    centerX + width / 2 + dp(1),
                    y + dp(2),
                    paint
            );
        }
    }

    private void drawCoreSection(
            Canvas canvas,
            float centerX,
            float top,
            float bottom) {

        float width = dp(10);


        paint.setColor(
                Color.parseColor("#E5AD18")
        );

        canvas.drawRect(
                centerX - width / 2,
                top,
                centerX + width / 2,
                bottom - dp(10),
//                dp(3),
//                dp(3),
                paint
        );


        // 高光
        paint.setColor(
                Color.parseColor("#FFD44A")
        );

        canvas.drawRect(
                centerX - width / 2 + dp(3),
                top + dp(3),
                centerX - width / 2 + dp(5),
                bottom - dp(12),
                paint
        );


        // 钻头
        Path bit = new Path();

        bit.moveTo(
                centerX - dp(11),
                bottom - dp(12)
        );

        bit.lineTo(
                centerX + dp(11),
                bottom - dp(12)
        );

        bit.lineTo(
                centerX + dp(7),
                bottom
        );

        bit.lineTo(
                centerX,
                bottom - dp(5)
        );

        bit.lineTo(
                centerX - dp(7),
                bottom
        );

        bit.close();


        paint.setColor(
                Color.parseColor("#FFCA28")
        );

        canvas.drawPath(
                bit,
                paint
        );
    }

    private void drawTotalDimension(
            Canvas canvas,
            float centerX,
            float top,
            float bottom,
            float depth) {

        float x = centerX - dp(85);

        paint.setColor(
                Color.parseColor("#37C4F5")
        );

        paint.setStrokeWidth(dp(1.5f));


        // 主线
        canvas.drawLine(
                x,
                top,
                x,
                bottom,
                paint
        );


        // 上横线
        canvas.drawLine(
                x - dp(8),
                top,
                x + dp(8),
                top,
                paint
        );


        // 下横线
        canvas.drawLine(
                x - dp(8),
                bottom,
                x + dp(8),
                bottom,
                paint
        );


// 箭头
//        drawArrowUp(
//                canvas,
//                x,
//                top
//        );

//        drawArrowDown(
//                canvas,
//                x,
//                bottom
//        );


        String text =
                String.format(
                        Locale.getDefault(),
                        "钻孔深度  %.2f m",
                        depth
                );


        drawRotatedText(
                canvas,
                text,
                x - dp(16),
                (top + bottom) / 2
        );
    }

    private void drawSectionDimension(
            Canvas canvas,
            float centerX,
            float top,
            float bottom,
            String name,
            float value,
            int type) {

        float x = centerX + dp(42);


        int color;

        switch (type) {

            case 0:
                color = Color.parseColor("#58A7D8");
                break;

            case 1:
                color = Color.parseColor("#B7C4CC");
                break;

            default:
                color = Color.parseColor("#F3B91F");
                break;
        }


        paint.setColor(color);
        paint.setStrokeWidth(dp(1.3f));


        // 竖向尺寸线
        canvas.drawLine(
                x,
                top,
                x,
                bottom,
                paint
        );


        // 上下端
        canvas.drawLine(
                x - dp(6),
                top,
                x + dp(6),
                top,
                paint
        );

        canvas.drawLine(x - dp(6), bottom, x + dp(6), bottom, paint);

        // 中间引出线
        float cy = (top + bottom) / 2;

        canvas.drawLine(x, cy, x + dp(15), cy, paint);


        String text = String.format(Locale.getDefault(), "%s  %.2f m", name, value);


        drawLabel(canvas, text, x + dp(20), cy, color);
    }

    private void drawDepthTicks(Canvas canvas, float centerX, float top, float bottom, float totalDepth) {

        float axisX = centerX - dp(28);

        int tickCount = 5;

        paint.setStrokeWidth(dp(1));

        for (int i = 0; i <= tickCount; i++) {

            float ratio = i / (float) tickCount;

            float y = top + (bottom - top) * ratio;

            float depth = totalDepth * ratio;


            paint.setColor(
                    Color.parseColor("#385875")
            );

            canvas.drawLine(axisX, y, axisX + dp(10), y, paint
            );


            drawSmallText(
                    canvas,
                    String.format(
                            Locale.getDefault(),
                            "%.1f",
                            depth
                    ),
                    axisX - dp(10),
                    y + dp(10),
                    "#607E99"
            );
        }
    }

    private void drawRig(Canvas canvas, float centerX, float surfaceY) {

        if (rigBitmap == null) {
            return;
        }

        float targetH = dp(95);

        float ratio =
                targetH
                        / rigBitmap.getHeight();

        float targetW =
                rigBitmap.getWidth()
                        * ratio*2;


        RectF dst =
                new RectF(
                        centerX
                                - targetW * 0.5f,

                        surfaceY
                                - targetH,

                        centerX
                                - targetW * 0.5f
                                + targetW,

                        surfaceY
                );


        canvas.drawBitmap(rigBitmap, null, dst, paint
        );
    }

    private void drawLabel(Canvas canvas, String text, float x, float y, int color) {

        textPaint.setTextSize(dp(12));
        textPaint.setColor(color);
        textPaint.setTextAlign(Paint.Align.LEFT);

        Paint.FontMetrics fm = textPaint.getFontMetrics();

        float baseline = y - (fm.ascent + fm.descent) / 2;

        canvas.drawText(text, x, baseline, textPaint
        );
    }


    private void drawSmallText(Canvas canvas, String text, float x, float y, String color) {

        textPaint.setTextSize(dp(10));
        textPaint.setColor(
                Color.parseColor(color)
        );
        textPaint.setTextAlign(Paint.Align.LEFT);

        canvas.drawText(
                text,
                x,
                y,
                textPaint
        );
    }


    private void drawRotatedText(Canvas canvas, String text, float x, float y) {

        canvas.save();

        canvas.rotate(
                -90,
                x,
                y
        );

        textPaint.setColor(
                Color.parseColor("#37C4F5")
        );

        textPaint.setTextSize(dp(12));

        textPaint.setTextAlign(
                Paint.Align.CENTER
        );

        canvas.drawText(
                text,
                x,
                y,
                textPaint
        );

        canvas.restore();
    }
    private float dp(float value) {
        return value * density;
    }


}
