package io.github.jeffreyrijnsburger.winboxpad;

import java.util.List;

/** Pure selection policy, shared by setup, panel and the synthetic tests. */
final class ControllerChoice {
    final int id, score;
    final String descriptor, name;

    ControllerChoice(int id, int score, String descriptor, String name) {
        this.id = id;
        this.score = score;
        this.descriptor = descriptor;
        this.name = name;
    }

    static int rank(boolean virtual, boolean alphabetic, boolean gamepad, boolean stickPair,
                    int faceButtons, boolean dualSense) {
        if (virtual || alphabetic || (!stickPair && !(gamepad && faceButtons >= 2))) return 0;
        return 1 + (gamepad ? 1 : 0) + (stickPair ? 2 : 0) + (dualSense ? 4 : 0);
    }

    static ControllerChoice select(List<ControllerChoice> pads, String preferred, int sessionId) {
        ControllerChoice best = null;
        int matches = 0;
        for (ControllerChoice pad : pads) {
            if (pad.score <= 0) continue;
            if (!preferred.isEmpty()) {
                if (!preferred.equals(pad.descriptor)) continue;
                if (pad.id == sessionId) return pad;
                best = pad;
                matches++;
            } else if (best == null || pad.score > best.score ||
                       (pad.score == best.score && pad.id == sessionId)) {
                best = pad;
            }
        }
        // Identical devices can share a descriptor. Ask for a new choice if ambiguous.
        return matches > 1 ? null : best;
    }

    boolean accepts(int deviceId, String token) {
        return id == deviceId && descriptor.equals(token);
    }
}
