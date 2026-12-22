package io.github.jeffreyrijnsburger.winboxpad;

import java.util.Arrays;

/** Input and layout shared by the Android view and the host-side tests. */
final class Controls {
    // Slots 0..14 are the existing WBP2 button order. Triggers are axes on the wire.
    static final int LT=15, RT=16, LS=17, RS=18, CROSS=19;
    static final String[] NAMES={"A","B","X","Y","View","Guide","Menu","L3","R3",
                                 "LB","RB","▲","▼","◀","▶","LT","RT","L","R"};
    final float[] x=new float[19], y=new float[19], radius=new float[19];
    private final int[] owner=new int[32], masks=new int[32];
    private final short[] sticks=new short[4];
    private float dpadX,dpadY;
    int mask;
    Controls(){reset();}
    void reset(){
        Arrays.fill(owner,-1);
        Arrays.fill(masks,0);
        Arrays.fill(sticks,(short)0);
        mask=0;
    }
    private void place(int id,float cx,float cy,float r){
        x[id]=cx;y[id]=cy;radius[id]=r;
    }
    void layout(float width,boolean portrait){
        reset();
        float left=portrait?86:82, top=portrait?137:133;
        float right=width-left;
        place(LS,left,top,61);
        place(RS,width-(portrait?86:211),portrait?318:207,61);
        place(0,right,top+51,24); place(1,right+51,top,24);
        place(2,right-51,top,24); place(3,right,top-51,24);
        place(LT,46,29,25); place(RT,width-46,29,25);
        place(9,124,29,25); place(10,width-124,29,25);
        float mid=width/2;
        place(4,mid-41,portrait?421:38,24);
        place(6,mid+41,portrait?421:38,24);
        place(7,portrait?mid-36:208,portrait?226:85,22);
        place(8,portrait?mid+36:width-208,portrait?226:85,22);
        dpadX=portrait?86:211; dpadY=portrait?318:207;
        place(11,dpadX,dpadY-43,21); place(12,dpadX,dpadY+43,21);
        place(13,dpadX-43,dpadY,21); place(14,dpadX+43,dpadY,21);
    }
    static boolean pill(int i){return i==4||i==6||i==9||i==10||i==LT||i==RT;}
    private int hit(float px,float py){
        for(int i=0;i<x.length;i++){
            if(radius[i]==0 || (i>=11&&i<=14))continue;
            float dx=px-x[i],dy=py-y[i],r=radius[i];
            if(pill(i)?Math.abs(dx)<=36&&Math.abs(dy)<=r:dx*dx+dy*dy<=r*r)return i;
        }
        float dx=px-dpadX,dy=py-dpadY;
        return dx*dx+dy*dy<=70*70 ? CROSS:-1;
    }
    void down(int id,float px,float py){
        if(id<0||id>=owner.length)return;
        up(id);
        int target=hit(px,py);
        if(target==LS||target==RS)for(int other:owner)if(other==target)return;
        owner[id]=target;
        move(id,px,py);
    }
    void move(int id,float px,float py){
        if(id<0||id>=owner.length)return;
        int target=owner[id];
        if(target<0)return;
        if(target==LS||target==RS){
            float dx=px-x[target],dy=py-y[target];
            float len=(float)Math.sqrt(dx*dx+dy*dy);
            float gain=len<6?0:32767f/Math.max(46f,len);
            int i=target==LS?0:2;
            sticks[i]=(short)Math.round(dx*gain);
            sticks[i+1]=(short)Math.round(dy*gain);
        }else if(target==CROSS){
            float dx=px-dpadX,dy=py-dpadY;
            float dead=Math.max(11f,Math.max(Math.abs(dx),Math.abs(dy))*.42f);
            masks[id]=(dx < -dead?8192:dx>dead?16384:0)|(dy < -dead?2048:dy>dead?4096:0);
        }else{
            int over=hit(px,py);
            masks[id]=over>=0&&over<=RT?1<<over:0;
        }
        merge();
    }
    void up(int id){
        if(id<0||id>=owner.length)return;
        if(owner[id]==LS)sticks[0]=sticks[1]=0;
        if(owner[id]==RS)sticks[2]=sticks[3]=0;
        owner[id]=-1;masks[id]=0;merge();
    }
    private void merge(){mask=0;for(int m:masks)mask|=m;}
    int buttons(int physical){return (physical|mask)&0x7fff;}
    short axis(int i,short physical){
        if(i>=4)return (short)((mask&(1<<(i==4?LT:RT)))!=0?32767:physical);
        int stick=i<2?LS:RS;
        for(int held:owner)if(held==stick)return sticks[i];
        return physical;
    }
}
