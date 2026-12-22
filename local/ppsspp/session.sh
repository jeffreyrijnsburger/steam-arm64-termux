# Source from the Debian PPSSPP launcher. All settings are per process.
ppsspp_audio() {
    local home=${1:-/data/data/com.termux/files/home} link socket
    export PULSE_COOKIE="$home/.config/pulse/cookie"
    for link in "$home"/.config/pulse/*-runtime; do
        socket=$(readlink "$link" 2>/dev/null) || continue
        [[ $socket = /* && -S $socket/native ]] || continue
        if /usr/bin/timeout 4 /usr/bin/pactl -s "unix:$socket/native" info >/dev/null 2>&1; then
            export PULSE_SERVER="unix:$socket/native" SDL_AUDIODRIVER=pulseaudio
            return 0
        fi
    done
    return 1
}

ppsspp_controller() {
    local base=${1:-"$HOME/.local/opt/ppsspp-pad/sdl"}
    local key="$HOME/.config/winbox-pad-2/token-v2"
    [[ -f $key && ! -L $key && $(stat -c '%s %a' "$key") == '16 600' ]] || return 1
    [[ -r $base/pad-original.so && -r $base/libSDL2-2.0.so.0 ]] || return 1
    export WINBOX_PAD_KEY="$key" SHARUN_EXTRA_LIBRARY_PATH="$base"
    export SDL_JOYSTICK_HIDAPI=0 SDL_JOYSTICK_DISABLE_UDEV=1
}

# Only extend the two original PPSSPP 1.20.4 bindings. Preserve custom controls.
ppsspp_shoulders() {
    local ini="$HOME/.config/ppsspp/PSP/SYSTEM/controls.ini"
    [[ -f $ini && ! -L $ini ]] || return 0
    grep -Eq '^(L = 1-45,10-194|R = 1-51,10-195)$' "$ini" || return 0
    if [[ ! -e $ini.before-pad && ! -L $ini.before-pad ]]; then
        cp -p -- "$ini" "$ini.before-pad" || return 1
    fi
    [[ -f $ini.before-pad && ! -L $ini.before-pad ]] || return 1
    sed -i -e 's/^L = 1-45,10-194$/&,10-193/' -e 's/^R = 1-51,10-195$/&,10-192/' "$ini"
}
