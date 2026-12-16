package com.zeus.tec.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class StepSliderView extends View {

    private int stepCount = 10;
    private int currentStep = 1;

    private Paint linePaint;
    private Paint circlePaint;
    private Paint activePaint;
    private Paint textPaint;

    public float radius = 15f;

    public float numberTextSize =20;
    private float animatedStep = 1;

    public int cof = 1;

    public StepSliderView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    private void init() {

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.GRAY);
        linePaint.setStrokeWidth(6f);

        circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor(Color.LTGRAY);

        activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        activePaint.setColor(Color.parseColor("#00E5FF"));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(numberTextSize);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }
    public void setCurrentStep(int step) {

        ValueAnimator animator = ValueAnimator.ofFloat(animatedStep, step);

        animator.setDuration(200);

        animator.addUpdateListener(valueAnimator -> {

            animatedStep = (float) valueAnimator.getAnimatedValue();

            invalidate();
        });

        animator.start();

        currentStep = step;
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();

        float startX = 80;
        float endX = width - 80;

        float stepGap = (endX - startX) / (stepCount - 1);

        float centerY = height / 2;
        //✔ 工业增强版（分段画）
        for (int i = 0; i < stepCount - 1; i++) {

            float x1 = startX + i * stepGap;
            float x2 = startX + (i + 1) * stepGap;

            Paint paint = (i < currentStep - 1)
                    ? activePaint   // 已完成
                    : linePaint;    // 未完成

            paint.setStrokeWidth(6f);

            canvas.drawLine(x1, centerY, x2, centerY, paint);
        }

        for (int i = 0; i < stepCount; i++) {

            float x = startX + i * stepGap;

            // 是否当前选中，选中放大
            boolean isActive = (i < animatedStep)&(i + 1 == currentStep);
            //boolean isActive = (i + 1 == currentStep);

            float r = isActive ? radius * 1.4f : radius;

            Paint paint = isActive ? activePaint : circlePaint;

            canvas.drawCircle(x, centerY, r, paint);
            //增加工业质感
            if (isActive) {
                paint.setShadowLayer(10, 0, 0, Color.CYAN);
            }
            // 数字
            canvas.drawText(String.valueOf(i*cof + 1),
                    x,
                    centerY + 10,
                    textPaint);
        }
    }
    private void vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);

            if (v != null && v.hasVibrator()) {

                VibrationEffect effect =
                        VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE);

                v.vibrate(effect);
            }
        } else {
            Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) {
                v.vibrate(10);
            }
        }
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {

        float x = event.getX();

        float startX = 80;
        float endX = getWidth() - 80;

        float stepGap = (endX - startX) / (stepCount - 1);

        int step = (int) Math.round((x - startX) / stepGap) + 1;

        step = Math.max(1, Math.min(step, stepCount));
        if (step!=currentStep){
            setCurrentStep(step);
            vibrate();
            if (listener != null) {
                listener.onStepChanged(currentStep);
            }
        }

        invalidate();

        return true;
    }
    public interface OnStepChangeListener {
        void onStepChanged(int step);
    }

    private OnStepChangeListener listener;

    public void setOnStepChangeListener(OnStepChangeListener l) {
        this.listener = l;
    }
}
