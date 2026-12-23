package io.github.jeffreyrijnsburger.winboxpad;

import java.util.Arrays;
import java.util.Collections;

public final class ControllerChoiceTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    public static void main(String[] args) {
        int keyboard = ControllerChoice.rank(false, true, true, true, 4, false);
        check(keyboard == 0);
        check(ControllerChoice.rank(true, false, true, true, 4, true) == 0);
        check(ControllerChoice.rank(false, false, true, false, 1, false) == 0);
        check(ControllerChoice.rank(false, false, false, false, 0, false) == 0);
        int digital = ControllerChoice.rank(false, false, true, false, 2, false);
        int stick = ControllerChoice.rank(false, false, false, true, 0, false);
        int analog = ControllerChoice.rank(false, false, true, true, 4, false);
        int sony = ControllerChoice.rank(false, false, true, true, 4, true);
        check(sony > analog && analog > stick && stick > digital && digital > 0);
        ControllerChoice keys = new ControllerChoice(1, keyboard, "keys", "Keyboard");
        ControllerChoice other = new ControllerChoice(2, analog, "other", "Other");
        ControllerChoice ps5 = new ControllerChoice(3, sony, "ps5", "Wireless Controller");
        ControllerChoice reconnected = new ControllerChoice(4, sony, "ps5", "Wireless Controller");
        check(ControllerChoice.select(Collections.singletonList(keys), "", -1) == null);
        check(ControllerChoice.select(Arrays.asList(keys, other, ps5), "", 2) == ps5);
        check(ControllerChoice.select(Arrays.asList(ps5, keys, other), "other", 2) == other);
        check(ControllerChoice.select(Arrays.asList(keys, other), "ps5", 3) == null);
        check(ControllerChoice.select(Arrays.asList(keys, other, reconnected), "ps5", 3) == reconnected);
        check(ControllerChoice.select(Arrays.asList(ps5, reconnected), "ps5", -1) == null);
        check(ControllerChoice.select(Arrays.asList(ps5, reconnected), "ps5", 4) == reconnected);
        check(!ps5.accepts(1, "keys") && !ps5.accepts(3, "keys") && !ps5.accepts(1, "ps5"));
        check(ps5.accepts(3, "ps5"));
        System.out.println("Keyboard exclusion, DualSense priority, selection, disconnect and reconnect OK");
    }
}
