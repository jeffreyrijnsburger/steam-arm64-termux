package io.github.jeffreyrijnsburger.winboxpad;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A user-resizable foreground panel, never a system-wide overlay. */
public final class PadPanel extends PadActivity {
    private Pad pad;
    private TextView status,toggle;
    private PadOverlay overlay;
    private boolean expanded;
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView chip(String title,int color){
        TextView view=new TextView(this);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setCornerRadius(dp(16));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),bg,null));
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(dp(9),0,dp(9),0);view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(48));view.setMinimumWidth(dp(54));
        view.setTextSize(13);view.setSingleLine(true);view.setTextColor(0xfff0f7ff);
        view.setText(title);view.setFilterTouchesWhenObscured(true);
        return view;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        setFinishOnTouchOutside(false);
        Window w=getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                   WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setGravity(Gravity.TOP|Gravity.END);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.END);
        root.setPadding(dp(5),dp(3),dp(5),dp(7));
        root.setMotionEventSplittingEnabled(true);
        root.setFitsSystemWindows(true);
        LinearLayout bar=new LinearLayout(this);
        bar.setMotionEventSplittingEnabled(true);
        status=chip("WinBox",0xeb171c33);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setMaxWidth(dp(145));
        toggle=chip("OSD",0xff37335d);
        toggle.setOnClickListener(v->showControls(!expanded));
        TextView stop=chip("Stop",0xff492538);
        stop.setTextColor(0xffffb9c9);
        stop.setOnClickListener(v->finish());
        bar.addView(status,new LinearLayout.LayoutParams(-2,-2,1));
        for(TextView view:new TextView[]{toggle,stop}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
            lp.setMarginStart(dp(5));bar.addView(view,lp);
        }
        root.addView(bar,new LinearLayout.LayoutParams(-2,-2));
        overlay=new PadOverlay(this);
        root.addView(overlay,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        showControls(state!=null&&state.getBoolean("expanded"));
    }
    private void showControls(boolean show){
        expanded=show;
        if(!show){
            overlay.release();
            if(pad!=null)pad.connect(null,null);
        }else if(pad!=null)overlay.attach(pad);
        overlay.setVisibility(show?View.VISIBLE:View.GONE);
        toggle.setText(show?getString(R.string.osd_off):"OSD");
        toggle.setSelected(show);
        toggle.setTextColor(show?0xff72edd4:0xffe3ddff);
        toggle.setContentDescription(show?getString(R.string.hide_buttons):getString(R.string.show_buttons));
        int size=show?WindowManager.LayoutParams.MATCH_PARENT:WindowManager.LayoutParams.WRAP_CONTENT;
        getWindow().setLayout(size,size);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("expanded",expanded);super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){
        super.onResume();
        pad=new Pad(status);
        if(expanded)overlay.attach(pad);
        pad.focus(hasWindowFocus());
        pad.start();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(pad!=null)pad.focus(focus);
    }
    @Override protected void onPause(){
        if(pad!=null){
            overlay.detach();
            pad.stop();
        }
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
