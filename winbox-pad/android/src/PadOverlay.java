package io.github.jeffreyrijnsburger.winboxpad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/** No window manager overlay or input outside this foreground Activity. */
final class PadOverlay extends View {
    private static final int[] FACE={0xff5fe6ac,0xffff817c,0xff75b9ff,0xffffd66b};
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Controls c=new Controls();
    private final float density;
    private final boolean ps;
    private float scale=1,ox,oy;
    private Pad pad;
    PadOverlay(Context ctx){
        super(ctx);
        ps=ctx.getSharedPreferences("private-pad",0).getBoolean("ps",false);
        density=getResources().getDisplayMetrics().density;
        brush.setTypeface(Typeface.DEFAULT_BOLD);
        brush.setTextAlign(Paint.Align.CENTER);
        setContentDescription(ps?ctx.getString(R.string.ps_controls):ctx.getString(R.string.xbox_controls));
        setFilterTouchesWhenObscured(true);
    }
    void attach(Pad sender){pad=sender;sender.connect(c,this::postInvalidateOnAnimation);}
    void detach(){release();pad=null;}
    void release(){
        c.reset();
        if(pad!=null)pad.changed();
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        boolean portrait=w*1.1f<h;
        float designWidth=portrait?348:680, designHeight=portrait?452:286;
        scale=Math.max(.01f,Math.min(1.35f*density,Math.min(w/designWidth,h/designHeight)));
        float width=Math.min(w/scale,portrait?438:1024);
        ox=(w-width*scale)/2;
        oy=h-designHeight*scale;
        c.layout(width,portrait);
        if(pad!=null)pad.changed();
    }
    @Override public boolean onFilterTouchEventForSecurity(MotionEvent e){
        boolean allowed=super.onFilterTouchEventForSecurity(e);
        if(!allowed)release();
        return allowed;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(pad==null)return false;
        int action=e.getActionMasked(),idx=e.getActionIndex();
        if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){
            release();return true;
        }
        if(action==MotionEvent.ACTION_DOWN)c.reset();
        for(int i=0;i<e.getPointerCount();i++){
            int id=e.getPointerId(i);
            float x=(e.getX(i)-ox)/scale, y=(e.getY(i)-oy)/scale;
            if(i==idx && (action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN))c.down(id,x,y);
            else if(i==idx && action==MotionEvent.ACTION_POINTER_UP)c.up(id);
            else c.move(id,x,y);
        }
        pad.changed();return true;
    }
    private void paint(int color,float stroke){
        brush.setColor(color);
        brush.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);
        brush.setStrokeWidth(stroke);
    }
    private void face(Canvas canvas,int i){
        float x=c.x[i],y=c.y[i],r=c.radius[i];
        boolean pill=Controls.pill(i);
        int accent=i<4?FACE[i]:0xff70ead6;
        boolean on=i<15 && (pad.buttons()&(1<<i))!=0;
        float amount=i<15?0:(pad.axis(i==Controls.LT?4:5)+32768f)/65535f;
        on|=amount>.05f;
        for(int layer=0;layer<2;layer++){
            paint(layer==0?(on?accent:0xc61a1d37):(on?0xffffffff:i<4?accent:0xbdb9beee),layer==0?0:2);
            if(pill)canvas.drawRoundRect(x-36,y-r,x+36,y+r,15,15,brush);
            else canvas.drawCircle(x,y,r,brush);
        }
        paint(on?0xff081323:i<4?accent:0xfff0f7ff,0);
        if(amount>0)canvas.drawRoundRect(x-27,y+13,x-27+54*amount,y+16,2,2,brush);
        if(ps&&i<4){
            brush.setStyle(Paint.Style.STROKE);
            brush.setStrokeWidth(2.8f);
            if(i==0){
                canvas.drawLine(x-8,y-8,x+8,y+8,brush);
                canvas.drawLine(x+8,y-8,x-8,y+8,brush);
            }else if(i==1)canvas.drawCircle(x,y,10,brush);
            else if(i==2)canvas.drawRect(x-9,y-9,x+9,y+9,brush);
            else{
                canvas.drawLine(x,y-11,x-11,y+8,brush);
                canvas.drawLine(x,y-11,x+11,y+8,brush);
                canvas.drawLine(x-12,y+8,x+12,y+8,brush);
            }
            return;
        }
        brush.setTextSize(i<4?22:ps&&(i==4||i==6)?12:14);
        canvas.drawText(PadLabels.name(i,ps),x,y-(brush.ascent()+brush.descent())/2,brush);
    }
    private void stick(Canvas canvas,int id,int axis){
        float x=c.x[id],y=c.y[id],dx=pad.axis(axis)/32768f,dy=pad.axis(axis+1)/32768f;
        float gain=38f/Math.max(1f,(float)Math.hypot(dx,dy));
        paint(0x70081524,0);canvas.drawCircle(x,y,61,brush);
        paint(0x9edceafa,2);canvas.drawCircle(x,y,61,brush);
        canvas.drawLine(x-48,y,x+48,y,brush);canvas.drawLine(x,y-48,x,y+48,brush);
        x+=dx*gain;y+=dy*gain;
        paint(dx*dx+dy*dy>.01f?0xff70ead6:0xd9dceafa,0);
        canvas.drawCircle(x,y,23,brush);paint(0xff081323,0);
        brush.setTextSize(15);canvas.drawText(Controls.NAMES[id],x,y+5,brush);
    }
    @Override protected void onDraw(Canvas canvas){
        if(pad==null)return;
        canvas.save();canvas.translate(ox,oy);canvas.scale(scale,scale);
        for(int i=0;i<=Controls.RT;i++)if(i!=5)face(canvas,i);
        stick(canvas,Controls.LS,0);stick(canvas,Controls.RS,2);
        canvas.restore();
    }
}
