package io.github.jeffreyrijnsburger.winboxpad;
import android.app.*;
import android.os.*;
import android.graphics.drawable.Icon;
import android.view.*;
import android.widget.*;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.inputmethod.InputMethodManager;
public class Setup extends Activity{
    Pad pad;TextView status;
    private TextView text(LinearLayout list,String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xffe0ecff);t.setPadding(0,12,0,20);list.addView(t);return t;
    }
    private Button action(LinearLayout list,String title,boolean primary){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(title);b.setTextSize(16);
        b.setTextColor(primary?0xff082335:0xffe0ecff);
        b.setFilterTouchesWhenObscured(true);
        int unit=(int)(getResources().getDisplayMetrics().density*8);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(primary?0xff76e3cc:0xff243c55);bg.setCornerRadius(2*unit);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=unit;b.setMinHeight(unit*6);
        list.addView(b,lp);return b;
    }
    private void startPad(){
        if(pad!=null)pad.stop();
        pad=new Pad(status);pad.focus(hasWindowFocus());pad.start();
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(22*getResources().getDisplayMetrics().density);
        l.setPadding(p,3*p,p,3*p);scroll.setBackgroundColor(0xff111c2a);scroll.addView(l);setContentView(scroll);
        text(l,"WinBox Pad 2",30);
        boolean saved=!Pairing.normalize(Pad.code(this)).isEmpty();
        TextView memory=text(l,saved?"Code opgeslagen op dit toestel":"Eén keer koppelen",16);
        status=text(l,"Verbinding controleren…",16);
        Button start=action(l,"Controller starten",true);
        start.setVisibility(saved?View.VISIBLE:View.GONE);
        start.setOnClickListener(v->{
            if(Pairing.normalize(Pad.code(this)).isEmpty())return;
            startActivity(new Intent(this,PadPanel.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
        TextView tip=text(l,"Open je game en kies Controller starten. Ook op DeX werkt dit vanuit de app. Geef het paneel focus. Bij Wacht op game blijft je code bewaard.",15);
        tip.setVisibility(start.getVisibility());
        Button change=action(l,"Andere code invoeren",false);
        change.setVisibility(start.getVisibility());
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);l.addView(form);
        form.setVisibility(saved?View.GONE:View.VISIBLE);
        text(form,"Kopieer de code van WinBox op je desktop. Spaties en streepjes mag je laten staan. Houd de code privé.",15);
        EditText code=new EditText(this);
        code.setHint("32 tekens");code.setSingleLine(true);code.setSaveEnabled(false);
        code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        code.setFilterTouchesWhenObscured(true);form.addView(code);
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
            if(opening)code.requestFocus();
            else getSystemService(InputMethodManager.class).hideSoftInputFromWindow(code.getWindowToken(),0);
        });
        save.setOnClickListener(v->{
            String value=Pairing.normalize(code.getText());
            if(value.isEmpty()){
                code.setError("Gebruik 32 tekens van 0 t/m 9 en A t/m F.");
                return;
            }
            getSharedPreferences("private-pad",0).edit().putString("pairing",value).apply();
            code.setText("");code.setError(null);
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(code.getWindowToken(),0);
            memory.setText("Code opgeslagen op dit toestel");
            form.setVisibility(View.GONE);
            save.setText("Code vervangen");change.setText("Andere code invoeren");
            start.setVisibility(View.VISIBLE);tip.setVisibility(View.VISIBLE);change.setVisibility(View.VISIBLE);
            startPad();
            scroll.post(()->scroll.fullScroll(View.FOCUS_UP));
        });
        text(l,"Controller en trilling",20);
        Switch vibration=new Switch(this);
        vibration.setText("Controllertrilling");
        vibration.setChecked(getSharedPreferences("private-pad",0).getBoolean("rumble",false));
        vibration.setOnCheckedChangeListener((button,checked)->{
            getSharedPreferences("private-pad",0).edit().putBoolean("rumble",checked).apply();
            if(pad!=null)pad.enableRumble(checked);
        });
        l.addView(vibration);
        Button test=new Button(this);
        test.setText("Trilling testen");l.addView(test);
        test.setOnClickListener(v->{
            if(pad!=null)Toast.makeText(this,pad.testRumble(),Toast.LENGTH_LONG).show();
        });
        text(l,"Alleen de controller trilt. Ondersteuning hangt af van Android en de verbinding. Voor trillen in games heb je ook de nieuwe ontvanger nodig.",14);
        text(l,"Optioneel kun je op je telefoon ook een knop toevoegen aan Snelle instellingen.",16);
        if(Build.VERSION.SDK_INT>=33){
            Button add=new Button(this);add.setText("Knop toevoegen");l.addView(add);
            add.setOnClickListener(v->{
                try{
                    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,PadTile.class),
                    "WinBox Pad 2",Icon.createWithResource(this,R.drawable.pad),getMainExecutor(),result->{
                        String msg=(result==1||result==2)?"Knop toegevoegd":"Voeg de knop handmatig toe.";
                        Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
                    });
                }catch(Exception e){Toast.makeText(this,"Voeg de knop handmatig toe.",Toast.LENGTH_LONG).show();}
            });
        }
        text(l,"De game moet met de WinBox Pad 2-ontvanger draaien. Je kunt ook zonder fysieke controller spelen.",16);
        text(l,"Tik op OSD voor aanraakknoppen en live invoer. OSD uit verbergt ze en laat je controller verbonden. Tik op Stop om de invoer te beëindigen.",16);
        text(l,"Alleen gamepadinvoer gaat via dit toestel naar WinBox. Er is geen externe server.",14);
    }
    @Override protected void onResume(){super.onResume();startPad();}
    @Override protected void onPause(){if(pad!=null)pad.stop();pad=null;super.onPause();}
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(pad!=null)pad.focus(focus);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){return (pad!=null&&pad.key(e))||super.dispatchKeyEvent(e);}
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){return (pad!=null&&pad.motion(e))||super.dispatchGenericMotionEvent(e);}
}
