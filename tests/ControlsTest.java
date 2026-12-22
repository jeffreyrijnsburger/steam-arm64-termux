package io.github.jeffreyrijnsburger.winboxpad;

public class ControlsTest {
    private static void check(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
    }
    private static void test(float width,boolean portrait){
        Controls c=new Controls();
        c.layout(width,portrait);
        for(int i=0;i<17;i++){
            if(i==5)continue;
            c.down(31,c.x[i],c.y[i]);
            check(c.mask==(1<<i),"hit "+i);
            check(c.buttons(0)==((1<<i)&32767),"ack flag");
            check(c.axis(4,(short)-32768)==(i==15?32767:-32768),"LT");
            check(c.axis(5,(short)-32768)==(i==16?32767:-32768),"RT");
            c.up(31);check(c.mask==0,"button released");
        }
        c.down(2,c.x[17],c.y[17]);c.down(12,c.x[18],c.y[18]);
        c.down(5,c.x[0],c.y[0]);c.down(8,c.x[16],c.y[16]);
        c.move(2,c.x[17]-200,c.y[17]);
        c.move(12,c.x[18],c.y[18]+80);
        check(c.axis(0,(short)123)==-32767&&c.axis(3,(short)0)==32767,"both sticks");
        check(c.buttons(4)==5&&c.axis(5,(short)0)==32767,"touch and physical input");
        c.down(7,c.x[17],c.y[17]);c.up(7);
        check(c.axis(0,(short)0)==-32767,"stick ownership");
        c.up(2);c.up(8);
        check(c.axis(0,(short)123)==123&&c.buttons(0)==1,"restore physical input");
        c.move(5,c.x[1],c.y[1]);check(c.buttons(0)==2,"slide A to B");
        c.down(1,c.x[1],c.y[1]);c.up(5);check(c.buttons(0)==2,"same button twice");
        c.reset();
        check(c.buttons(0)==0&&c.axis(3,(short)0)==0,"cancel neutral");
        c.down(0,c.x[11],c.y[11]);c.move(0,c.x[13],c.y[11]);
        check(c.buttons(0)==(2048|8192),"diagonal");
        c.layout(width,portrait);check(c.buttons(0)==0,"resize neutral");
        c.down(32,c.x[0],c.y[0]);c.up(-1);check(c.buttons(0)==0,"invalid pointer");
    }
    public static void main(String[] args){
        test(680,false);test(1024,false);test(348,true);test(438,true);
        System.out.println("Touch, physical input, cancellation and portrait/landscape controls OK");
    }
}
