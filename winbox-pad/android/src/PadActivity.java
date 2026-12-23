package io.github.jeffreyrijnsburger.winboxpad;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

/** Both entry points use the private choice, including the Quick Settings tile. */
abstract class PadActivity extends Activity {
    private static final String STORE="private-pad", LANGUAGE="language";

    static String language(Context context){
        String saved=context.getSharedPreferences(STORE,MODE_PRIVATE).getString(LANGUAGE,"en");
        return "nl".equals(saved)?"nl":"en";
    }

    private String applied;

    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(base);
        applied=language(base);
        Configuration config=new Configuration();
        config.setLocale(Locale.forLanguageTag(applied));
        applyOverrideConfiguration(config);
    }

    void selectLanguage(String next){
        if(!"nl".equals(next)&&!"en".equals(next))return;
        if(applied.equals(next))return;
        getSharedPreferences(STORE,MODE_PRIVATE).edit().putString(LANGUAGE,next).apply();
        recreate();
    }

    @Override protected void onResume(){
        super.onResume();
        if(!applied.equals(language(this)))recreate();
    }
}
