package io.github.jeffreyrijnsburger.winboxpad;

/** Only the regular tabs survive recreation. A replacement code is always transient. */
enum PadPage {
    PLAY, GAMES, SETTINGS, REPLACE;

    PadPage tab(){return this==REPLACE?SETTINGS:this;}
    PadPage back(){return this==PLAY?null:this==REPLACE?SETTINGS:PLAY;}

    static PadPage restore(String page){
        if(GAMES.name().equals(page))return GAMES;
        if(SETTINGS.name().equals(page))return SETTINGS;
        return PLAY;
    }
    boolean showCode(boolean saved){return this==REPLACE || (this==PLAY && !saved);}
}
