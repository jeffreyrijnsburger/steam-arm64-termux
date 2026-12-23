package io.github.jeffreyrijnsburger.winboxpad;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Read-only controller monitor for Setup. No touch input or animation timer. */
final class PadPreview extends View {
    private static final int INK=0xff12152a, MINT=0xff71f0d1, VIOLET=0xffb3a5ff;
    private static final int[] FX={185,201,169,185}, FY={57,41,41,25};
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shell=new Path();
    private final LinearGradient finish=new LinearGradient(0,12,0,110,
        0xff555782,0xff292e51,Shader.TileMode.CLAMP);
    private final short[] axes=new short[6];
    private int keys;
    private boolean ps;

    PadPreview(Context context){
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        brush.setTypeface(Typeface.DEFAULT_BOLD);
        brush.setTextAlign(Paint.Align.CENTER);
        brush.setTextSize(12);
        shell.moveTo(55,12);
        shell.cubicTo(32,12,25,31,20,58);
        shell.cubicTo(9,115,26,124,52,94);
        shell.lineTo(65,80);
        shell.quadTo(120,85,175,80);
        shell.lineTo(188,94);
        shell.cubicTo(214,124,231,115,220,58);
        shell.cubicTo(215,31,208,12,185,12);
        shell.quadTo(120,19,55,12);
        shell.close();
    }

    void symbols(boolean value){ps=value;invalidate();}

    void update(Pad pad){
        if(!isShown())return;
        int next=pad.buttons();
        boolean changed=keys!=next;
        keys=next;
        for(int i=0;i<axes.length;i++){
            short value=pad.axis(i);
            changed|=value!=axes[i];
            axes[i]=value;
        }
        if(changed)postInvalidateOnAnimation();
    }

    private boolean down(int i){return (keys&(1<<i))!=0;}
    private void pill(Canvas c,float x,float y,float w,float h,int color){
        brush.setColor(color);
        c.drawRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,Math.min(w,h)/3,Math.min(w,h)/3,brush);
    }
    private void dot(Canvas c,float x,float y,float radius,int color){
        brush.setColor(color);c.drawCircle(x,y,radius,brush);
    }
    private void stick(Canvas c,int i,float x){
        float dx=axes[i*2]/4096f,dy=axes[i*2+1]/4096f;
        boolean pressed=down(7+i);
        dot(c,x,68,18,INK);
        dot(c,x+dx,68+dy,12,pressed||dx*dx+dy*dy>1?MINT:VIOLET);
        dot(c,x+dx,68+dy,10,pressed?MINT:0xff363956);
    }
    @Override protected void onDraw(Canvas c){
        float scale=Math.min(getWidth()/240f,getHeight()/120f);
        c.translate((getWidth()-240*scale)/2,(getHeight()-120*scale)/2);
        c.scale(scale,scale);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(1);
        brush.setColor(0x356e7ebb);
        for(int r=84;r<=180;r+=24)c.drawCircle(120,60,r,brush);
        brush.setStyle(Paint.Style.FILL);
        for(int i=0;i<2;i++){
            int x=i==0?55:185;
            pill(c,x,10,26,9,axes[4+i]>-26000?MINT:0xff716db3);
            pill(c,x,15,37,10,down(9+i)?MINT:VIOLET);
        }
        brush.setShader(finish);
        c.drawPath(shell,brush);
        brush.setShader(null);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(1.5f);brush.setColor(0xff898ac4);c.drawPath(shell,brush);
        brush.setStyle(Paint.Style.FILL);
        pill(c,120,31,44,19,INK);
        pill(c,120,36,23,2,down(5)?Color.WHITE:MINT);
        for(int i=0;i<3;i++)dot(c,89+31*i,i==1?56:30,i==1?6:4,down(4+i)?MINT:INK);
        stick(c,0,85);stick(c,1,155);
        pill(c,55,41,36,12,INK);pill(c,55,41,12,36,INK);
        for(int i=0;i<4;i++){
            dot(c,55+(i==2?-12:i==3?12:0),41+(i==0?-12:i==1?12:0),3,down(11+i)?MINT:0xff737697);
            dot(c,FX[i],FY[i],10,down(i)?MINT:INK);
            brush.setColor(down(i)?INK:i%2==0?MINT:VIOLET);
            c.drawText(PadLabels.name(i,ps),FX[i],FY[i]+4,brush);
        }
    }
}
