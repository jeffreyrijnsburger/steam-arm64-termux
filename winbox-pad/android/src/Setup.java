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
public class Setup extends Activity {
    private static final int CANVAS=0xff0d1020,CARD=0xff191e35,TEXT=0xfff4f6ff,
        SUB=0xffb5c1de,MINT=0xff72edd4,EDGE=0xff303959,LILAC=0xffc7bfff;
    private Pad pad;
    private TextView status,device,input;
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
        memory.setText(saved?"Code opgeslagen op dit toestel":"Eén keer koppelen");
        LinearLayout columns=new LinearLayout(this),left=stack(),right=stack();
        page.addView(columns);columns.addView(left);columns.addView(right);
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
        text(game,"GAMEVERBINDING",12,LILAC);
        status=text(game,"Verbinden…",23,MINT);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(game,"Open eerst je game. Houd daarna het bedieningspaneel actief op je telefoon of DeX.",15,SUB);
        Button start=action(game,"Controller starten",true);
        start.setOnClickListener(v->{
            if(Pairing.normalize(Pad.code(this)).isEmpty())return;
            startActivity(new Intent(this,PadPanel.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
        LinearLayout link=card(left);
        text(link,"KOPPELING",12,LILAC);
        Button change=action(link,"Andere code invoeren",false);
        change.setVisibility(saved?View.VISIBLE:View.GONE);
        LinearLayout form=stack();link.addView(form);
        form.setVisibility(saved?View.GONE:View.VISIBLE);
        text(form,"Kopieer de privécode uit WinBox. Spaties en streepjes mag je laten staan.",15,SUB);
        EditText code=new EditText(this);
        code.setHint("32 tekens");code.setContentDescription("Privécode van WinBox");
        code.setSingleLine(true);code.setSaveEnabled(false);
        code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        code.setFilterTouchesWhenObscured(true);code.setTextColor(TEXT);code.setHintTextColor(SUB);
        code.setMinHeight(dp(54));code.setPadding(dp(12),dp(10),dp(12),dp(10));
        code.setBackground(shape(CANVAS,12));form.addView(code);
        Button paste=action(form,"Code plakken",false);
        paste.setOnClickListener(v->{
            code.requestFocus();code.selectAll();
            if(!code.onTextContextMenuItem(android.R.id.pasteAsPlainText) || code.length()==0){
                code.setError("Geen tekst gevonden. Typ de code of plak hem in het veld.");
            }
        });
        Button save=action(form,saved?"Code vervangen":"Koppelen",true);
        change.setOnClickListener(v->{
            boolean opening=form.getVisibility()!=View.VISIBLE;
            code.setText("");code.setError(null);
            form.setVisibility(opening?View.VISIBLE:View.GONE);
            change.setText(opening?"Annuleren":"Andere code invoeren");
            if(opening)code.requestFocus();else hideKeyboard(code);
        });
        save.setOnClickListener(v->{
            String value=Pairing.normalize(code.getText());
            if(value.isEmpty()){
                code.setError("Gebruik 32 tekens van 0 t/m 9 en A t/m F.");
                return;
            }
            getSharedPreferences("private-pad",0).edit().putString("pairing",value).apply();
            code.setText("");code.setError(null);hideKeyboard(code);
            memory.setText("Code opgeslagen op dit toestel");
            form.setVisibility(View.GONE);
            save.setText("Code vervangen");change.setText("Andere code invoeren");
            game.setVisibility(View.VISIBLE);change.setVisibility(View.VISIBLE);
            startPad();
            scroll.post(()->scroll.fullScroll(View.FOCUS_UP));
        });
        LinearLayout controls=card(right);
        text(controls,"CONTROLLER",12,LILAC);
        device=text(controls,"Nog niet gekoppeld",19,TEXT);
        input=text(controls,"Koppel eerst met WinBox.",15,SUB);
        option(controls,"PlayStation-symbolen","ps");
        option(controls,"Controllertrilling","rumble");
        action(controls,"Trilling testen",false).setOnClickListener(v->{
            if(pad!=null)Toast.makeText(this,pad.testRumble(),Toast.LENGTH_LONG).show();
        });
        LinearLayout touch=card(right);
        text(touch,"AANRAAKBEDIENING",12,LILAC);
        text(touch,"Tik in het paneel op OSD om de knoppen te tonen. Met OSD uit blijft je controller actief.",15,SUB);
        if(Build.VERSION.SDK_INT>=33){
            action(touch,"Knop in snelle instellingen",false).setOnClickListener(v->{
                try{
                    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,PadTile.class),
                    "WinBox Pad 2",Icon.createWithResource(this,R.drawable.pad),getMainExecutor(),result->{
                        String msg=(result==1||result==2)?"Knop toegevoegd":"Voeg de knop handmatig toe.";
                        Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
                    });
                }catch(Exception e){Toast.makeText(this,"Voeg de knop handmatig toe.",Toast.LENGTH_LONG).show();}
            });
        }
        text(page,"Alleen lokale invoer  ·  WinBox Pad 2.4.0",13,SUB).setGravity(Gravity.CENTER);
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
