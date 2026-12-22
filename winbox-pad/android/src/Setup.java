package io.github.jeffreyrijnsburger.winboxpad;
import android.app.*;
import android.os.*;
import android.graphics.drawable.Icon;
import android.view.*;
import android.widget.*;
import android.content.ComponentName;
public class Setup extends Activity{
    Pad pad;TextView status;
    private TextView text(LinearLayout list,String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xffe0ecff);t.setPadding(0,12,0,20);list.addView(t);return t;
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(22*getResources().getDisplayMetrics().density);
        l.setPadding(p,3*p,p,3*p);scroll.setBackgroundColor(0xff111c2a);scroll.addView(l);setContentView(scroll);
        text(l,"WinBox Pad 2",30);
        status=text(l,"Controller zoeken…",17);
        text(l,"Maak een code met pair.py in Debian. Vul de 32 tekens hieronder in. Deel deze code met niemand.",16);
        EditText code=new EditText(this);
        code.setHint("Koppelcode");
        code.setSingleLine(true);
        code.setSaveEnabled(false);
        code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        l.addView(code);
        Button save=new Button(this);
        save.setText("Koppelen");l.addView(save);
        save.setOnClickListener(v->{
            String value=code.getText().toString().trim();
            if(!value.matches("[0-9a-fA-F]{32}")){code.setError("Gebruik 32 hexadecimale tekens");return;}
            if(pad!=null)pad.stop();
            getSharedPreferences("private-pad",0).edit().putString("pairing",value).apply();
            code.setText("");
            pad=new Pad(status);pad.start();
        });
        text(l,"1. Gebruik het aanraakscherm of verbind een controller via Bluetooth of USB.",16);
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
        text(l,"2. Voeg WinBox Pad toe aan Snelle instellingen. Lukt het niet met de knop? Veeg tweemaal omlaag, kies Bewerken en sleep de knop naar boven.",16);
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
        text(l,"3. Start je game in Debian met de WinBox Pad 2-ontvanger. Tik daarna op de knop WinBox Pad 2 boven de game.",16);
        text(l,"Tik op OSD voor aanraakknoppen en live invoer. OSD uit verbergt ze en laat je controller verbonden. Tik op Stop om de invoer te beëindigen.",16);
        text(l,"Alleen gamepadinvoer gaat via dit toestel naar WinBox. Er is geen externe server.",14);
    }
    @Override protected void onResume(){super.onResume();pad=new Pad(status);pad.start();}
    @Override protected void onPause(){if(pad!=null)pad.stop();pad=null;super.onPause();}
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(pad!=null)pad.focus(focus);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){return (pad!=null&&pad.key(e))||super.dispatchKeyEvent(e);}
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){return (pad!=null&&pad.motion(e))||super.dispatchGenericMotionEvent(e);}
}
