package io.github.jeffreyrijnsburger.winboxpad;

public class PadLabelsTest {
    private static void expect(String a,String b){
        if(!a.equals(b))throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args){
        short[] axes={0,0,0,0,-32768,-32768};
        expect(PadLabels.input(0,axes,true,"Left stick","Right stick"),"");
        expect(PadLabels.input(1|512,axes,true,"Left stick","Right stick"),"× + L1");
        expect(PadLabels.input(1|512,axes,false,"Left stick","Right stick"),"A + LB");
        axes[5]=29000;
        expect(PadLabels.input(2,axes,true,"Left stick","Right stick"),"○ + R2");
        expect(PadLabels.input(4,axes,false,"Left stick","Right stick"),"X + RT");
        axes[5]=-32768;axes[0]=11000;
        expect(PadLabels.input(0,axes,true,"Left stick","Right stick"),"Left stick");
        expect(PadLabels.input(0,axes,true,"Linkerstick","Rechterstick"),"Linkerstick");
        axes[0]=0;axes[3]=-12000;
        expect(PadLabels.input(0,axes,false,"Left stick","Right stick"),"Right stick");
        expect(PadLabels.input(0,axes,false,"Linkerstick","Rechterstick"),"Rechterstick");
        for(int i=0;i<19;i++)expect(PadLabels.name(i,false),Controls.NAMES[i]);
        System.out.println("Xbox and PlayStation input legends OK");
    }
}
