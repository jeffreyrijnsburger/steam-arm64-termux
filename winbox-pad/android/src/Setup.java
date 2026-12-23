package io.github.jeffreyrijnsburger.winboxpad;

import android.app.*;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

/** Private pairing, controller diagnostics and entry to the in-game controls. */
public class Setup extends PadActivity {
    private static final int CANVAS=0xff0d1020,CARD=0xff191e35,TEXT=0xfff4f6ff,
        SUB=0xffb5c1de,MINT=0xff72edd4,EDGE=0xff303959,LILAC=0xffc7bfff;
    private Pad pad;
    private TextView status,device,input;
    private LinearLayout gameList;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    private LinearLayout stack(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private LinearLayout card(LinearLayout list){
        LinearLayout l=stack();l.setPadding(dp(18),dp(17),dp(18),dp(18));
        GradientDrawable bg=shape(CARD,22);bg.setStroke(dp(1),EDGE);l.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(14);
        list.addView(l,lp);return l;
    }
    private TextView text(LinearLayout list,String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setLineSpacing(0,1.08f);t.setPadding(0,0,0,dp(6));
        if(size>=18)t.setTypeface(Typeface.DEFAULT_BOLD);
        if(size==12){t.setLetterSpacing(.10f);t.setTypeface(Typeface.DEFAULT_BOLD);}
        list.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    private Button action(LinearLayout list,String title,boolean primary){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(title);b.setTextSize(16);
        b.setTextColor(primary?CANVAS:TEXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setFilterTouchesWhenObscured(true);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x404c4ba7),
            shape(primary?MINT:EDGE,15),null));
        b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setMinHeight(dp(primary?56:48));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(10);list.addView(b,lp);return b;
    }
    private Switch option(LinearLayout list,String title,String key){
        Switch sw=new Switch(this);
        sw.setText(title);sw.setTextSize(16);sw.setTextColor(TEXT);sw.setMinHeight(dp(52));
        sw.setSwitchPadding(dp(12));sw.setFilterTouchesWhenObscured(true);
        sw.setChecked(getSharedPreferences("private-pad",0).getBoolean(key,false));
        int[][] states={{android.R.attr.state_checked},{}};
        sw.setThumbTintList(new ColorStateList(states,new int[]{MINT,SUB}));
        sw.setTrackTintList(new ColorStateList(states,new int[]{0xff27685f,0xff444e6d}));
        sw.setOnCheckedChangeListener((button,checked)->{
            getSharedPreferences("private-pad",0).edit().putBoolean(key,checked).apply();
            if(pad!=null){
                if("rumble".equals(key))pad.enableRumble(checked);
                else pad.playstation(checked);
            }
        });
        list.addView(sw,new LinearLayout.LayoutParams(-1,-2));return sw;
    }
    private void languageBar(LinearLayout page){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(shape(CARD,16));
        row.setPadding(dp(4),dp(4),dp(4),dp(4));
        row.setContentDescription(getString(R.string.language));
        page.addView(row,new LinearLayout.LayoutParams(-1,-2));
        String active=language(this);
        for(String tag:new String[]{"en","nl"}){
            boolean selected=tag.equals(active);
            Button button=new Button(this);
            button.setAllCaps(false);
            button.setText(tag.equals("en")?"English":"Nederlands");
            button.setTextSize(15);
            button.setMinHeight(dp(48));
            button.setPadding(dp(4),dp(6),dp(4),dp(6));
            button.setSelected(selected);
            button.setTypeface(Typeface.DEFAULT_BOLD);
            button.setTextColor(selected?CANVAS:SUB);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x404c4ba7),
                shape(selected?MINT:CARD,13),null));
            button.setFilterTouchesWhenObscured(true);
            button.setOnClickListener(v->selectLanguage(tag));
            row.addView(button,new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    private void chooseController(){
        java.util.ArrayList<ControllerChoice> pads=Controllers.connected();
        ControllerChoice current=Controllers.resolve(this,pads,-1);
        boolean auto=Controllers.preferred(this).isEmpty();
        String[] items=new String[pads.size()+1];
        items[0]=getString(R.string.auto_controller);
        int checked=auto?0:-1;
        for(int i=0;i<pads.size();i++){
            ControllerChoice device=pads.get(i);
            items[i+1]=device.name+"  ·  #"+device.id;
            if(!auto && device==current)checked=i+1;
        }
        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle(pads.isEmpty()?R.string.no_controller:R.string.choose_controller)
            .setSingleChoiceItems(items,checked,(d,which)->{
                Controllers.choose(this,which==0?null:pads.get(which-1));
                if(pad!=null)pad.selectController();
                d.dismiss();
            })
            .setNegativeButton(android.R.string.cancel,null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getListView().setFilterTouchesWhenObscured(true);
        dialog.show();
    }
    private void games(LinearLayout page,boolean open){
        Button toggle=action(page,getString(R.string.games),false);
        LinearLayout details=card(page);
        text(details,getString(R.string.device),18,MINT);
        text(details,getString(R.string.runtime),14,LILAC);
        text(details,getString(R.string.games_intro),15,SUB);
        text(details,getString(R.string.dmc),18,TEXT).setPadding(0,dp(12),0,dp(6));
        text(details,getString(R.string.dmc_note),15,SUB);
        text(details,getString(R.string.dmc5),18,TEXT).setPadding(0,dp(12),0,dp(6));
        text(details,getString(R.string.dmc5_note),15,SUB);
        text(details,getString(R.string.elite),18,TEXT).setPadding(0,dp(12),0,dp(6));
        text(details,getString(R.string.elite_note),15,SUB);
        text(details,getString(R.string.rumble_report),14,MINT).setPadding(0,dp(8),0,0);
        gameList=details;
        showGames(toggle,open);
        toggle.setOnClickListener(v->showGames(toggle,details.getVisibility()!=View.VISIBLE));
    }
    private void showGames(Button toggle,boolean show){
        toggle.setText(getString(show?R.string.hide_games:R.string.games)+(show?"  ▴":"  ▾"));
        toggle.setSelected(show);
        gameList.setVisibility(show?View.VISIBLE:View.GONE);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("games",gameList.getVisibility()==View.VISIBLE);
        super.onSaveInstanceState(state);
    }
    private void startPad(){
        if(pad!=null)pad.stop();
        pad=new Pad(status);pad.details(device,input);
        pad.playstation(getSharedPreferences("private-pad",0).getBoolean("ps",false));
        pad.focus(hasWindowFocus());pad.start();
    }
    private void hideKeyboard(EditText code){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(code.getWindowToken(),0);
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        ScrollView scroll=new ScrollView(this);
        scroll.setFitsSystemWindows(true);scroll.setBackgroundColor(CANVAS);
        LinearLayout page=stack();
        scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(header);header.setPadding(0,0,0,dp(19));
        ImageView icon=new ImageView(this);
        icon.setImageResource(R.mipmap.launcher);
        header.addView(icon,dp(52),dp(52));
        LinearLayout brand=stack();brand.setPadding(dp(13),0,0,0);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        text(brand,"WinBox Pad 2",23,TEXT).setPadding(0,0,0,0);
        TextView memory=text(brand,"",14,SUB);memory.setPadding(0,0,0,0);
        boolean saved=!Pairing.normalize(Pad.code(this)).isEmpty();
        memory.setText(saved?getString(R.string.saved):getString(R.string.once));
        languageBar(page);
        games(page,b!=null&&b.getBoolean("games"));
        LinearLayout columns=new LinearLayout(this),left=stack(),right=stack();
        columns.setPadding(0,dp(14),0,0);page.addView(columns);columns.addView(left);columns.addView(right);
        scroll.addOnLayoutChangeListener((view,x,y,r,bottom,ox,oy,or,ob)->{
            int width=r-x;
            if(width<=0 || width==or-ox)return;
            boolean wide=width>=dp(740);
            int side=Math.max(dp(16),(width-dp(wide?940:500))/2);
            page.setPadding(side,dp(22),side,dp(24));
            columns.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0);
            lp.setMarginStart(wide?dp(16):0);right.setLayoutParams(lp);
        });
        LinearLayout game=card(left);
        game.setVisibility(saved?View.VISIBLE:View.GONE);
        text(game,getString(R.string.game_connection),12,LILAC);
        status=text(game,getString(R.string.connecting),23,MINT);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(game,getString(R.string.start_help),15,SUB);
        Button start=action(game,getString(R.string.start_pad),true);
        start.setOnClickListener(v->{
            if(Pairing.normalize(Pad.code(this)).isEmpty())return;
            startActivity(new Intent(this,PadPanel.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
        LinearLayout link=card(left);
        text(link,getString(R.string.pairing),12,LILAC);
        Button change=action(link,getString(R.string.change_code),false);
        change.setVisibility(saved?View.VISIBLE:View.GONE);
        LinearLayout form=stack();link.addView(form);
        form.setVisibility(saved?View.GONE:View.VISIBLE);
        text(form,getString(R.string.pair_help),15,SUB);
        EditText code=new EditText(this);
        code.setHint(getString(R.string.code_hint));code.setContentDescription(getString(R.string.code_label));
        code.setSingleLine(true);code.setSaveEnabled(false);
        code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        code.setFilterTouchesWhenObscured(true);code.setTextColor(TEXT);code.setHintTextColor(SUB);
        code.setMinHeight(dp(54));code.setPadding(dp(12),dp(10),dp(12),dp(10));
        code.setBackground(shape(CANVAS,12));form.addView(code);
        Button paste=action(form,getString(R.string.paste),false);
        paste.setOnClickListener(v->{
            code.requestFocus();code.selectAll();
            if(!code.onTextContextMenuItem(android.R.id.pasteAsPlainText) || code.length()==0){
                code.setError(getString(R.string.paste_failed));
            }
        });
        Button save=action(form,saved?getString(R.string.replace):getString(R.string.pair),true);
        change.setOnClickListener(v->{
            boolean opening=form.getVisibility()!=View.VISIBLE;
            code.setText("");code.setError(null);
            form.setVisibility(opening?View.VISIBLE:View.GONE);
            change.setText(opening?getString(R.string.cancel):getString(R.string.change_code));
            if(opening)code.requestFocus();else hideKeyboard(code);
        });
        save.setOnClickListener(v->{
            String value=Pairing.normalize(code.getText());
            if(value.isEmpty()){
                code.setError(getString(R.string.invalid));
                return;
            }
            getSharedPreferences("private-pad",0).edit().putString("pairing",value).apply();
            code.setText("");code.setError(null);hideKeyboard(code);
            memory.setText(getString(R.string.saved));
            form.setVisibility(View.GONE);
            save.setText(getString(R.string.replace));change.setText(getString(R.string.change_code));
            game.setVisibility(View.VISIBLE);change.setVisibility(View.VISIBLE);
            startPad();
            scroll.post(()->scroll.fullScroll(View.FOCUS_UP));
        });
        LinearLayout controls=card(right);
        text(controls,getString(R.string.controller),12,LILAC);
        device=text(controls,getString(R.string.not_paired),19,TEXT);
        input=text(controls,getString(R.string.pair_first),15,SUB);
        action(controls,getString(R.string.choose_controller),false).setOnClickListener(v->chooseController());
        option(controls,getString(R.string.ps_symbols),"ps");
        option(controls,getString(R.string.vibration),"rumble");
        action(controls,getString(R.string.test_vibration),false).setOnClickListener(v->{
            if(pad!=null)Toast.makeText(this,pad.testRumble(),Toast.LENGTH_LONG).show();
        });
        LinearLayout touch=card(right);
        text(touch,getString(R.string.touch_heading),12,LILAC);
        text(touch,getString(R.string.touch_help),15,SUB);
        if(Build.VERSION.SDK_INT>=33){
            action(touch,getString(R.string.add_tile),false).setOnClickListener(v->{
                try{
                    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,PadTile.class),
                    "WinBox Pad 2",Icon.createWithResource(this,R.drawable.pad),getMainExecutor(),result->{
                        String msg=(result==1||result==2)?getString(R.string.tile_added):getString(R.string.tile_manual);
                        Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
                    });
                }catch(Exception e){Toast.makeText(this,getString(R.string.tile_manual),Toast.LENGTH_LONG).show();}
            });
        }
        text(page,getString(R.string.local_input)+"  ·  WinBox Pad 2.6.0",13,SUB).setGravity(Gravity.CENTER);
        setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();startPad();}
    @Override protected void onPause(){if(pad!=null)pad.stop();pad=null;super.onPause();}
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(pad!=null)pad.focus(focus);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){return (pad!=null&&pad.key(e))||super.dispatchKeyEvent(e);}
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){return (pad!=null&&pad.motion(e))||super.dispatchGenericMotionEvent(e);}
}
