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
    private final PadPage[] tabs={PadPage.PLAY,PadPage.GAMES,PadPage.SETTINGS};
    private final Button[] buttons=new Button[tabs.length];
    private final LinearLayout[] columns=new LinearLayout[tabs.length];
    private LinearLayout root,nav,page,form;
    private ScrollView scroll;
    private PadPreview preview;
    private EditText code;
    private Button save,change,cancel,test;
    private TextView pairingTitle;
    private PadPage current=PadPage.PLAY;
    private boolean saved;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

    private GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    private LinearLayout stack(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private LinearLayout card(LinearLayout list){
        LinearLayout l=stack();l.setPadding(dp(18),dp(16),dp(18),dp(18));
        l.setBackground(shape(CARD,22));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);
        list.addView(l,lp);return l;
    }
    private TextView text(LinearLayout list,String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setLineSpacing(0,1.05f);t.setPadding(0,0,0,dp(6));
        if(size>=18||size==12){
            t.setTypeface(Typeface.DEFAULT_BOLD);
            if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        }
        if(size==12)t.setLetterSpacing(.10f);
        list.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    private Button button(String title){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(title);b.setTextSize(16);b.setTextColor(TEXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        b.setFilterTouchesWhenObscured(true);
        b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setMinHeight(dp(48));
        return b;
    }
    private RippleDrawable surface(int color){
        return new RippleDrawable(ColorStateList.valueOf(0x454c4ba7),shape(color,15),null);
    }
    private Button action(LinearLayout list,String title,boolean primary){
        Button b=button(title);
        b.setTextColor(primary?CANVAS:TEXT);
        b.setBackground(surface(primary?MINT:EDGE));
        b.setMinHeight(dp(primary?54:48));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(8);list.addView(b,lp);return b;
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
                else {pad.playstation(checked);preview.symbols(checked);}
            }
        });
        list.addView(sw,new LinearLayout.LayoutParams(-1,-2));return sw;
    }
    private void languageBar(LinearLayout page){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(shape(CANVAS,16));
        row.setPadding(dp(4),dp(4),dp(4),dp(4));
        row.setContentDescription(getString(R.string.language));
        page.addView(row,new LinearLayout.LayoutParams(-1,-2));
        String active=language(this);
        for(String tag:new String[]{"en","nl"}){
            boolean selected=tag.equals(active);
            Button button=button(tag.equals("en")?"English":"Nederlands");
            button.setTextSize(15);
            button.setMinHeight(dp(48));
            button.setPadding(dp(4),dp(6),dp(4),dp(6));
            button.setSelected(selected);
            button.setTypeface(Typeface.DEFAULT_BOLD);
            button.setTextColor(selected?MINT:SUB);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x404c4ba7),
                shape(selected?EDGE:CANVAS,13),null));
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
    private void buildNav(){
        nav=new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(0xff14182c);
        int[] names={R.string.play,R.string.games,R.string.settings};
        int[] icons={R.drawable.pad,R.drawable.library,R.drawable.sliders};
        for(int i=0;i<tabs.length;i++){
            PadPage target=tabs[i];
            Button b=button(getString(names[i]));
            b.setTextSize(13);b.setMinWidth(0);b.setMinimumWidth(0);
            b.setPadding(dp(2),dp(6),dp(2),dp(6));
            b.setCompoundDrawablesWithIntrinsicBounds(0,icons[i],0,0);
            b.setCompoundDrawablePadding(dp(2));
            b.setOnClickListener(v->{if(current!=target)show(target);});
            buttons[i]=b;
            nav.addView(b);
        }
    }

    private void show(PadPage next){
        if(code.hasFocus())hideKeyboard(code);
        code.clearFocus();code.setText("");code.setError(null);
        current=next;
        boolean pairing=next.showCode(saved);
        form.setVisibility(pairing?View.VISIBLE:View.GONE);
        pairingTitle.setText(saved?R.string.change_code:R.string.once);
        save.setText(saved?R.string.replace:R.string.pair);
        cancel.setVisibility(saved?View.VISIBLE:View.GONE);
        test.setVisibility(saved?View.VISIBLE:View.GONE);
        change.setText(saved?R.string.change_code:R.string.pair);
        for(int i=0;i<tabs.length;i++){
            Button b=buttons[i];
            boolean active=next.tab()==tabs[i];
            columns[i].setVisibility(active&&!pairing?View.VISIBLE:View.GONE);
            b.setSelected(active);
            b.setTextColor(active?MINT:SUB);
            b.setCompoundDrawableTintList(ColorStateList.valueOf(active?MINT:SUB));
            b.setBackground(surface(active?0xff213d43:0xff14182c));
        }
        if(next==PadPage.PLAY&&pad!=null)preview.update(pad);
        scroll.scrollTo(0,0);
    }

    private void fit(int width,int height){
        boolean wide=width>=dp(800);
        boolean rail=wide && height>=dp(340) && getResources().getConfiguration().fontScale<=1.4f;
        int railWidth=dp(116);
        int available=width-(rail?railWidth:0);
        int side=Math.max(dp(14),(available-dp(wide?908:520))/2);
        page.setPadding(side,dp(16),side,dp(10));
        root.setOrientation(rail?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        nav.setOrientation(rail?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        nav.setPadding(dp(6),dp(6),dp(6),dp(6));
        if((root.indexOfChild(nav)==0)!=rail){
            root.removeView(nav);
            root.addView(nav,rail?0:1);
        }
        scroll.setLayoutParams(new LinearLayout.LayoutParams(rail?0:-1,rail?-1:0,1));
        nav.setLayoutParams(new LinearLayout.LayoutParams(rail?railWidth:-1,rail?-1:-2));
        for(Button b:buttons){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(rail?-1:0,-2,rail?0:1);
            if(rail)lp.topMargin=dp(6);
            b.setLayoutParams(lp);
        }
        for(LinearLayout pair:columns){
            pair.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            for(int i=0;i<2;i++){
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0);
                if(wide&&i==1)lp.setMarginStart(dp(14));
                pair.getChildAt(i).setLayoutParams(lp);
            }
        }
        int inset=Math.max(0,(available-2*side-dp(460))/2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(inset,0,inset,0);form.setLayoutParams(lp);
        preview.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(height<dp(540)?74:110)));
    }

    private void play(LinearLayout left,LinearLayout right){
        LinearLayout game=card(left);
        GradientDrawable glow=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff30365c,0xff1d2541,0xff182b37});
        glow.setCornerRadius(dp(22));game.setBackground(glow);
        text(game,getString(R.string.game_connection),12,LILAC);
        status=text(game,getString(R.string.connecting),24,MINT);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(game,getString(R.string.start_help),15,SUB);
        Button start=action(game,getString(R.string.start_pad),true);
        start.setOnClickListener(v->{
            if(Pairing.normalize(Pad.code(this)).isEmpty())return;
            startActivity(new Intent(this,PadPanel.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });

        LinearLayout controls=card(right);
        text(controls,getString(R.string.controller),12,LILAC);
        device=text(controls,getString(R.string.no_controller),19,TEXT);
        preview=new PadPreview(this);
        preview.setBackground(shape(0xff141930,15));
        controls.addView(preview);
        input=text(controls,"",15,SUB);
        input.setGravity(Gravity.CENTER);input.setPadding(0,dp(8),0,0);
        action(controls,getString(R.string.choose_controller),false).setOnClickListener(v->chooseController());
    }

    private void gameNote(LinearLayout list,int title,int note){
        LinearLayout item=card(list);
        text(item,getString(title),19,TEXT);
        text(item,getString(note),15,SUB);
    }
    private void games(LinearLayout left,LinearLayout right){
        text(left,getString(R.string.games),24,TEXT);
        text(left,getString(R.string.device),16,MINT);
        text(left,getString(R.string.runtime),14,LILAC);
        text(left,getString(R.string.games_intro),15,SUB);
        text(left,getString(R.string.rumble_report),14,SUB).setPadding(0,0,0,dp(16));
        gameNote(right,R.string.dmc5,R.string.dmc5_note);
        gameNote(right,R.string.dmc,R.string.dmc_note);
        gameNote(right,R.string.elite,R.string.elite_note);
    }

    private void settings(LinearLayout left,LinearLayout right){
        LinearLayout controls=card(left);
        text(controls,getString(R.string.controller),12,LILAC);
        option(controls,getString(R.string.ps_symbols),"ps");
        option(controls,getString(R.string.vibration),"rumble");
        test=action(controls,getString(R.string.test_vibration),false);
        test.setOnClickListener(v->{
            if(pad!=null)Toast.makeText(this,pad.testRumble(),Toast.LENGTH_LONG).show();
        });
        LinearLayout lang=card(left);
        text(lang,getString(R.string.language),18,TEXT);
        languageBar(lang);
        LinearLayout link=card(right);
        text(link,getString(R.string.pairing),12,LILAC);
        change=action(link,getString(R.string.change_code),false);
        change.setOnClickListener(v->show(saved?PadPage.REPLACE:PadPage.PLAY));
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
        text(right,getString(R.string.local_input)+"  ·  WinBox Pad 2.7.0",13,SUB).setGravity(Gravity.CENTER);
    }
    private void startPad(){
        if(pad!=null)pad.stop();
        pad=new Pad(status);pad.details(device,input);
        boolean ps=getSharedPreferences("private-pad",0).getBoolean("ps",false);
        pad.playstation(ps);
        preview.symbols(ps);
        pad.connect(null,()->preview.update(pad));
        pad.focus(hasWindowFocus());pad.start();
    }
    private void hideKeyboard(EditText code){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(code.getWindowToken(),0);
    }
    private void pairing(){
        form=card(page);
        pairingTitle=text(form,"",23,TEXT);
        text(form,getString(R.string.pair_help),15,SUB);
        code=new EditText(this);
        code.setHint(getString(R.string.code_hint));code.setContentDescription(getString(R.string.code_label));
        code.setSingleLine(true);code.setSaveEnabled(false);
        code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING | android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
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
        save=action(form,saved?getString(R.string.replace):getString(R.string.pair),true);
        cancel=action(form,getString(R.string.cancel),false);
        cancel.setOnClickListener(v->show(PadPage.SETTINGS));
        save.setOnClickListener(v->{
            String value=Pairing.normalize(code.getText());
            if(value.isEmpty()){
                code.setError(getString(R.string.invalid));
                return;
            }
            getSharedPreferences("private-pad",0).edit().putString("pairing",value).apply();
            saved=true;
            show(PadPage.PLAY);
            startPad();
        });
        code.setOnEditorActionListener((view,id,event)->{
            if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false;
            return save.performClick();
        });
    }

    @Override public void onBackPressed(){
        PadPage previous=current.back();
        if(previous==null)super.onBackPressed();else show(previous);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putString("tab",current.tab().name());
        super.onSaveInstanceState(state);
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        saved=!Pairing.normalize(Pad.code(this)).isEmpty();
        root=new LinearLayout(this){
            private int lastWidth=-1,lastHeight=-1;
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int width=MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
                int height=MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom();
                if(width!=lastWidth||height!=lastHeight){
                    lastWidth=width;lastHeight=height;
                    fit(width,height);
                }
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        root.setFitsSystemWindows(true);root.setBackgroundColor(CANVAS);
        scroll=new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page=stack();
        page.setFocusableInTouchMode(true);
        scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0,0,0,dp(14));
        page.addView(header);
        ImageView icon=new ImageView(this);
        icon.setImageResource(R.mipmap.launcher);
        header.addView(icon,dp(38),dp(38));
        text(header,"WinBox Pad 2",20,TEXT).setPadding(dp(10),0,0,0);
        for(int i=0;i<tabs.length;i++){
            LinearLayout pair=stack(),left=stack(),right=stack();
            pair.addView(left);pair.addView(right);
            columns[i]=pair;
            page.addView(pair);
            switch(tabs[i]){
                case PLAY:play(left,right);break;
                case GAMES:games(left,right);break;
                case SETTINGS:settings(left,right);break;
                default:throw new AssertionError();
            }
        }
        pairing();
        buildNav();
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        show(PadPage.restore(b==null?null:b.getString("tab")));
        setContentView(root);
    }
    @Override protected void onResume(){super.onResume();startPad();}
    @Override protected void onPause(){if(pad!=null)pad.stop();pad=null;super.onPause();}
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(pad!=null)pad.focus(focus);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){return (pad!=null&&pad.key(e))||super.dispatchKeyEvent(e);}
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){return (pad!=null&&pad.motion(e))||super.dispatchGenericMotionEvent(e);}
}
