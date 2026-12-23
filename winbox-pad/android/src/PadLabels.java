package io.github.jeffreyrijnsburger.winboxpad;

/** Only the displayed legend changes. Keep the WBP2 mask and axes identical. */
final class PadLabels {
    private static final String[] PS={"×","○","□","△","Create","PS","Options","L3","R3",
        "L1","R1","▲","▼","◀","▶","L2","R2","L","R"};
    static String name(int index,boolean playstation){
        return playstation?PS[index]:Controls.NAMES[index];
    }
    static String input(int mask,short[] axes,boolean ps,String leftStick,String rightStick){
        StringBuilder text=new StringBuilder();
        for(int i=0;i<17;i++){
            boolean down=i<15?(mask&(1<<i))!=0:axes[i-11]>-26000;
            if(down){
                if(text.length()>0)text.append(" + ");
                text.append(name(i,ps));
            }
        }
        if(text.length()>0)return text.toString();
        if(Math.hypot(axes[0],axes[1])>3500)return leftStick;
        if(Math.hypot(axes[2],axes[3])>3500)return rightStick;
        return "";
    }
}
