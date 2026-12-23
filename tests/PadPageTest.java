package io.github.jeffreyrijnsburger.winboxpad;

import static io.github.jeffreyrijnsburger.winboxpad.PadPage.*;

public final class PadPageTest {
    private static void check(boolean ok){
        if(!ok)throw new AssertionError();
    }
    public static void main(String[] args){
        check(restore(null)==PLAY && restore("unknown")==PLAY);
        check(PLAY.showCode(false) && !PLAY.showCode(true));
        check(REPLACE.showCode(true) && REPLACE.back()==SETTINGS);
        check(SETTINGS.back()==PLAY && GAMES.back()==PLAY && PLAY.back()==null);
        for(PadPage tab:new PadPage[]{SETTINGS,GAMES}){
            check(!tab.showCode(false) && !tab.showCode(true));
            check(restore(tab.name())==tab);
        }
        check(restore(REPLACE.tab().name())==SETTINGS && restore("REPLACE")==PLAY);
        System.out.println("Pad tabs, first pairing, replacement privacy and Back navigation OK");
    }
}
