package io.github.jeffreyrijnsburger.winboxpad;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

/** A small, focused Activity. Never collect input through a background service. */
public final class PadPanel extends Activity {
    private Pad pad;
    private TextView status;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        setFinishOnTouchOutside(false);
        Window w=getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                   WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setGravity(Gravity.TOP|Gravity.END);
        int u=(int)(8*getResources().getDisplayMetrics().density);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xe6202936);
        bg.setCornerRadius(u);
        status=new TextView(this);
        status.setBackground(bg);
        status.setPadding(u,u,u,u);
        status.setTextSize(12);
        status.setSingleLine(true);
        status.setContentDescription("Tik om de controller te stoppen");
        status.setOnClickListener(v->finish());
        setContentView(status);
        w.setLayout(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT);
    }

    @Override protected void onResume(){
        super.onResume();
        pad=new Pad(status);
        pad.start();
    }

    @Override protected void onPause(){
        if(pad!=null)pad.stop();
        pad=null;
        super.onPause();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e){
        return (pad!=null && pad.key(e)) || super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
        return (pad!=null && pad.motion(e)) || super.dispatchGenericMotionEvent(e);
    }
}
