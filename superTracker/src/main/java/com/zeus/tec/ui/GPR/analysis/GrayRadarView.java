package com.zeus.tec.ui.GPR.analysis;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.Locale;

/** Draw-only view: no file reads on UI thread. X=trace, Y=two-way time. */
public final class GrayRadarView extends View {
    public interface WindowListener {void changed(int start,int count);}
    private final Paint paint=new Paint(3);
    private final RectF area=new RectF();
    private Bitmap bitmap;
    private int first,count=1,total=1,samples=2,selected=-1;
    private double range=1;
    private float downX,downY,lastX;
    private boolean moved;
    private final ScaleGestureDetector scale;
    private WindowListener listener;
    private String message="正在打开数据…";
    public GrayRadarView(Context c){super(c);
        scale=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector d){
                int next=Math.max(1,Math.min(total,Math.round(count/d.getScaleFactor())));
                float anchor=Math.max(0,Math.min(1,(d.getFocusX()-area.left)/Math.max(1,area.width())));
                setWindow(first+Math.round((count-next)*anchor),next,true);return true;
            }});
    }
    private float dp(float x){return x*getResources().getDisplayMetrics().density;}
    public void bind(TraceFile f){total=f.traces;samples=f.samples;range=f.rangeNs;first=0;count=total;selected=-1;invalidate();}
    public void setListener(WindowListener l){listener=l;}
    public void showBitmap(Bitmap b,int start,int size){bitmap=b;message="";invalidate();}
    public void message(String s){message=s;invalidate();}
    public int first(){return first;} public int count(){return count;}
    public void setWindow(int start,int size,boolean notify){
        count=Math.max(1,Math.min(total,size));first=Math.max(0,Math.min(total-count,start));
        bitmap=null;message="正在绘制…";invalidate();if(notify&&listener!=null)listener.changed(first,count);
    }
    public void zoom(float factor){int n=Math.max(1,Math.min(total,Math.round(count/factor)));setWindow(first+(count-n)/2,n,true);}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);c.drawColor(0xff101820);
        area.set(dp(62),dp(28),getWidth()-dp(30),getHeight()-dp(46));
        if(area.width()<1||area.height()<1)return;
        paint.setColor(0xff1c2731);c.drawRect(area,paint);
        if(bitmap!=null){paint.setFilterBitmap(true);c.drawBitmap(bitmap,null,area,paint);}
        paint.setTextSize(dp(10));paint.setStrokeWidth(dp(1));
        for(int i=0;i<=4;i++){
            float x=area.left+area.width()*i/4,y=area.top+area.height()*i/4;
            paint.setColor(0x244b6476);c.drawLine(area.left,y,area.right,y,paint);c.drawLine(x,area.top,x,area.bottom,paint);
            paint.setColor(0xff91a6b5);paint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(String.format(Locale.US,"%.1f",range*i/4),area.left-dp(9),y+dp(4),paint);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(String.valueOf(first+1+Math.round((count-1)*i/4f)),x,area.bottom+dp(19),paint);
        }
        paint.setColor(0xffbed0dc);paint.setTextAlign(Paint.Align.LEFT);c.drawText("时间 ns",dp(9),dp(16),paint);
        paint.setTextAlign(Paint.Align.RIGHT);c.drawText("雷达道",area.right,area.bottom+dp(36),paint);
        if(selected>=first&&selected<first+count){float x=area.left+((selected-first+.5f)/count)*area.width();
            paint.setColor(0xff36d8c1);c.drawLine(x,area.top,x,area.bottom,paint);
            paint.setTextAlign(Paint.Align.LEFT);c.drawText("道 "+(selected+1),area.left+dp(8),area.top+dp(18),paint);}
        // Diverging grayscale key, zero at midgray.
        for(int i=0;i<128;i++){int g=i*255/127;paint.setColor(Color.rgb(g,g,g));
            float top=area.top+area.height()*i/128;c.drawRect(area.right+dp(10),top,area.right+dp(17),top+area.height()/128+1,paint);}
        if(!message.isEmpty()){paint.setColor(0xffbed0dc);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(dp(14));c.drawText(message,area.centerX(),area.centerY(),paint);}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        scale.onTouchEvent(e);
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){downX=lastX=e.getX();downY=e.getY();moved=false;return true;}
        if(e.getPointerCount()>1){moved=true;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&!scale.isInProgress()){
            if(Math.abs(e.getX()-downX)>dp(6))moved=true;
            float dx=e.getX()-lastX;int shift=Math.round(-dx*count/Math.max(1,area.width()));
            if(moved&&shift!=0){setWindow(first+shift,count,true);lastX=e.getX();}return true;
        }
        if(e.getActionMasked()==MotionEvent.ACTION_UP){if(!moved&&area.contains(e.getX(),e.getY())){
            selected=Math.min(total-1,first+(int)((e.getX()-area.left)/area.width()*count));invalidate();performClick();}return true;}
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
