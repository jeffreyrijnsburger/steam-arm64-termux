package io.github.jeffreyrijnsburger.winboxpad;

import android.os.Build;
import android.os.CombinedVibration;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.InputDevice;

/** Foreground controller only. Never acquire the handset vibrator. */
final class Rumble {
    private interface Output {void play(int low,int high);void cancel();}
    private Output out;
    private int device=-1,previous;
    private long started;

    private static VibrationEffect pulse(Vibrator vibrator,int value){
        int amplitude=vibrator.hasAmplitudeControl()?Math.max(1,value*180/65535):VibrationEffect.DEFAULT_AMPLITUDE;
        return VibrationEffect.createOneShot(145,amplitude);
    }
    private static final class Single implements Output {
        private final Vibrator motor;
        Single(Vibrator v){motor=v;}
        public void play(int low,int high){motor.vibrate(pulse(motor,Math.max(low,high)));}
        public void cancel(){motor.cancel();}
    }
    private static final class Pair implements Output {
        private final VibratorManager manager;
        private final int a,b;
        Pair(VibratorManager vm,int first,int second){manager=vm;a=first;b=second;}
        public void play(int low,int high){
            CombinedVibration.ParallelCombination both=CombinedVibration.startParallel();
            if(low>0)both.addVibrator(a,pulse(manager.getVibrator(a),low));
            if(high>0)both.addVibrator(b,pulse(manager.getVibrator(b),high));
            manager.vibrate(both.combine());
        }
        public void cancel(){manager.cancel();}
        static Output get(InputDevice d){
            VibratorManager manager=d.getVibratorManager();
            int[] ids=manager.getVibratorIds();
            if(ids.length>=2)return new Pair(manager,ids[0],ids[1]);
            if(ids.length==1)return new Single(manager.getVibrator(ids[0]));
            return null;
        }
    }
    @SuppressWarnings("deprecation")
    boolean select(int id){
        if(device==id)return out!=null;
        stop();out=null;device=id;
        if(id<0)return false;
        try{
            InputDevice d=InputDevice.getDevice(id);
            if(!Pad.isPad(d))return false;
            if(Build.VERSION.SDK_INT>=31)out=Pair.get(d);
            else{
                Vibrator v=d.getVibrator();
                if(v!=null&&v.hasVibrator())out=new Single(v);
            }
        }catch(RuntimeException unavailable){out=null;}
        return out!=null;
    }
    void disconnect(){stop();out=null;device=-1;}
    void stop(){
        if(out!=null&&previous!=0)try{out.cancel();}catch(RuntimeException ignored){}
        previous=0;
    }
    boolean apply(int value){
        if(out==null)return false;
        if(value==0){stop();return true;}
        long now=SystemClock.elapsedRealtime();
        if(previous==value&&now-started<85)return true;
        try{
            out.play(value&65535,value>>>16);
            previous=value;started=now;return true;
        }catch(RuntimeException unavailable){
            stop();out=null;return false;
        }
    }
}
