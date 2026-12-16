package com.zeus.tec.util;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.appcompat.widget.AppCompatSeekBar;

import com.blankj.utilcode.util.ToastUtils;

public class VerticalSeekBar extends AppCompatSeekBar {

    private OnSeekBarChangeListener listener;

    public VerticalSeekBar(Context context) {
        super(context);
    }

    public VerticalSeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public VerticalSeekBar(Context context,
                           AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected synchronized void onMeasure(
            int widthMeasureSpec,
            int heightMeasureSpec) {
        super.onMeasure(heightMeasureSpec, widthMeasureSpec);
        setMeasuredDimension(
                getMeasuredHeight(),
                getMeasuredWidth()
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
       // canvas.save();
        canvas.rotate(-90f);
        canvas.translate( -getHeight(), 0 );
        super.onDraw(canvas);
      // canvas.restore();
    }

    @Override
    protected synchronized void onSizeChanged(
            int w,
            int h,
            int oldw,
            int oldh) {

        super.onSizeChanged(
                h,
                w,
                oldh,
                oldw
        );
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {


        try {

            if (!isEnabled()) {
                return false;
            }
            if (getParent() != null) {

                if (event.getAction()
                        == MotionEvent.ACTION_DOWN
                        || event.getAction()
                        == MotionEvent.ACTION_MOVE) {
                    getParent() .requestDisallowInterceptTouchEvent(true);
                } else if (event.getAction()
                        == MotionEvent.ACTION_UP
                        || event.getAction()
                        == MotionEvent.ACTION_CANCEL) {
                    getParent()
                            .requestDisallowInterceptTouchEvent(false);
                }
            }
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_UP:
                    int range = 0;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        range = getMax() - getMin();
                    }
                    float ratio =  1f - event.getY() / getHeight();
                    ratio = Math.max(  0f,  Math.min(1f, ratio) );
                    int progress =     0;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        progress = getMin()  + Math.round(range * ratio);
                    }

                    setProgress(progress);
                    if (listener != null) {
                        listener.onProgressChanged(this,
                                progress,
                                true
                        );
                        if (event.getAction()
                                == MotionEvent.ACTION_DOWN) {
                            listener.onStartTrackingTouch(this);
                        } else if (event.getAction()
                                == MotionEvent.ACTION_UP) {
                            listener.onStopTrackingTouch(this);
                        }
                    }
                    return true;
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }
        //return true;
        return handleTouch(event);
    }
    private boolean handleTouch(MotionEvent event) {

        try {
            if (!isEnabled()) {
                return false;
            }
            int range = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                range = getMax() - getMin();
            }
            float ratio =
                    1f - event.getY() / getHeight();
            ratio = Math.max(
                    0f,
                    Math.min(1f, ratio)
            );
            int progress =
                    0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                progress = getMin()
                        + Math.round(range * ratio);
            }
            setProgress(progress);
            if (listener != null) {

                listener.onProgressChanged(
                        this,
                        progress,
                        true
                );
            }
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
        }

        return true;
    }
    @Override
    public void setOnSeekBarChangeListener(
            OnSeekBarChangeListener listener) {

        this.listener = listener;
    }
}
