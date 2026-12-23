package io.github.jeffreyrijnsburger.winboxpad;

import android.content.Context;
import android.view.InputDevice;
import java.util.ArrayList;
import static android.view.InputDevice.*;
import static android.view.KeyEvent.*;
import static android.view.MotionEvent.*;

final class Controllers {
    private static final String KEY = "controller_descriptor";
    // Android IDs are transient. Only the descriptor is persisted, inside private preferences.
    private static int selectedId = -1;

    private static boolean axis(InputDevice device, int code) {
        InputDevice.MotionRange range = device.getMotionRange(code, SOURCE_JOYSTICK);
        return range != null && range.getMax() > range.getMin();
    }

    static int score(InputDevice device) {
        if (device == null || device.isVirtual() || device.getId() < 0 ||
            device.getKeyboardType() == KEYBOARD_TYPE_ALPHABETIC) return 0;
        boolean pad = device.supportsSource(SOURCE_GAMEPAD);
        boolean sticks = device.supportsSource(SOURCE_JOYSTICK) &&
                         axis(device, AXIS_X) && axis(device, AXIS_Y);
        int faces = 0;
        if (pad && !sticks) {
            boolean[] keys = device.hasKeys(KEYCODE_BUTTON_A, KEYCODE_BUTTON_B,
                                            KEYCODE_BUTTON_X, KEYCODE_BUTTON_Y);
            for (boolean key : keys) if (key) faces++;
        }
        boolean sony = device.getVendorId() == 0x054c &&
                       (device.getProductId() == 0x0ce6 || device.getProductId() == 0x0df2);
        return ControllerChoice.rank(device.isVirtual(),
            device.getKeyboardType() == KEYBOARD_TYPE_ALPHABETIC, pad, sticks, faces, sony);
    }

    static ArrayList<ControllerChoice> connected() {
        ArrayList<ControllerChoice> result = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            int rank = score(device);
            if (rank > 0 && !device.getDescriptor().isEmpty())
                result.add(new ControllerChoice(id, rank, device.getDescriptor(), device.getName()));
        }
        return result;
    }

    static String preferred(Context context) {
        return context.getSharedPreferences("private-pad", 0).getString(KEY, "");
    }

    static void choose(Context context, ControllerChoice choice) {
        selectedId = choice == null ? -1 : choice.id;
        context.getSharedPreferences("private-pad", 0).edit()
            .putString(KEY, choice == null ? "" : choice.descriptor).apply();
    }

    static ControllerChoice resolve(Context context, ArrayList<ControllerChoice> candidates, int current) {
        String key = preferred(context);
        return ControllerChoice.select(candidates, key, key.isEmpty() ? current : selectedId);
    }
}
