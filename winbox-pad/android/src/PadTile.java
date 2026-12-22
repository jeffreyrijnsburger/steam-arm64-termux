package io.github.jeffreyrijnsburger.winboxpad;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;

public class PadTile extends TileService {
    @Override public void onClick(){
        if(isLocked()) unlockAndRun(this::open);
        else open();
    }

    @SuppressWarnings("deprecation")
    private void open(){
        // System UI owns the tile binding. The panel must outlive that binding.
        Intent intent=new Intent(this,PadPanel.class).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if(Build.VERSION.SDK_INT>=34){
            startActivityAndCollapse(PendingIntent.getActivity(this,0,intent,
                PendingIntent.FLAG_IMMUTABLE));
        }else{
            startActivityAndCollapse(intent);
        }
    }
}
