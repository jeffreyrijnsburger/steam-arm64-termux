package io.github.jeffreyrijnsburger.winboxpad;
import android.app.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.service.quicksettings.*;
public class PadTile extends TileService {
    private Dialog panel;
    @Override public void onClick(){
        if(isLocked()) {unlockAndRun(this::open);return;}
        open();
    }
    private void open(){
        if(panel!=null&&panel.isShowing())return;
        TextView status=new TextView(this);
        Pad pad=new Pad(status);
        panel=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar){
            @Override public boolean dispatchKeyEvent(KeyEvent e){return pad.key(e)||super.dispatchKeyEvent(e);}
            @Override public boolean dispatchGenericMotionEvent(MotionEvent e){return pad.motion(e)||super.dispatchGenericMotionEvent(e);}
            @Override protected void onStart(){super.onStart();pad.start();}
            @Override protected void onStop(){pad.stop();super.onStop();}
        };
        Window w=panel.getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setGravity(Gravity.TOP|Gravity.END);
        float scale=getResources().getDisplayMetrics().density;
        int u=(int)(8*scale);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xe6202936);bg.setCornerRadius(u);
        status.setBackground(bg);status.setPadding(u,u,u,u);status.setTextSize(12);status.setSingleLine(true);
        status.setContentDescription("Tik om de controller te stoppen");
        status.setOnClickListener(v->panel.dismiss());
        panel.setCanceledOnTouchOutside(false);
        panel.setContentView(status);
        showDialog(panel);
        w.setLayout(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT);
    }
    @Override public void onDestroy(){if(panel!=null)panel.dismiss();super.onDestroy();}
}
