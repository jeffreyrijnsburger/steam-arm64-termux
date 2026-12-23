/* Scale the dedicated Xephyr window to the full X11 desktop.
 * Input goes only to the authenticated nested display. F11 toggles fullscreen. */
#include <X11/XKBlib.h>
#include <X11/Xlib.h>
#include <X11/Xutil.h>
#include <X11/extensions/Xrender.h>
#include <X11/extensions/composite.h>
#include <X11/extensions/damagewire.h>
#include <X11/keysym.h>
#include <errno.h>
#include <poll.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <sys/stat.h>
#include <unistd.h>
extern void XCompositeRedirectWindow(Display *, Window, int);
extern Pixmap XCompositeNameWindowPixmap(Display *, Window);
extern XID XDamageCreate(Display *, Drawable, int);
extern void XDamageSubtract(Display *, XID, XID, XID);
extern int XTestFakeMotionEvent(Display *, int, int, int, unsigned long);
extern int XTestFakeButtonEvent(Display *, unsigned int, Bool, unsigned long);
extern int XTestFakeKeyEvent(Display *, unsigned int, Bool, unsigned long);
// Only the dedicated game window may receive forwarded input.
static int focused(Display *d, Window game) {
    Window focus = None;
    int revert;
    XGetInputFocus(d, &focus, &revert);
    // Xephyr can use PointerRoot without a nested window manager. Restrict
    // forwarding to the actual game under the pointer, never the launcher.
    if (focus == PointerRoot) {
        Window root, child;
        int rx, ry, wx, wy;
        unsigned int mask;
        return XQueryPointer(d, DefaultRootWindow(d), &root, &child,
                             &rx, &ry, &wx, &wy, &mask) && child == game;
    }
    return focus == game;
}
static int bad;
static int xerr(Display *d, XErrorEvent *e) {
    (void)d;
    fprintf(stderr, "XError %u request %u\n", e->error_code, e->request_code);
    bad = 1;
    return 0;
}
static Bool known(Display *d, Window w, const char *title, const char *cls) {
    XClassHint c = {0};
    char *s = NULL;
    int ok = XFetchName(d, w, &s) && s && !strcmp(s, title) && XGetClassHint(d, w, &c) &&
             c.res_class && !strcasecmp(c.res_class, cls);
    if (s)
        XFree(s);
    if (c.res_class)
        XFree(c.res_class);
    if (c.res_name)
        XFree(c.res_name);
    return ok;
}
int main(int argc, char **argv) {
    int elite = argc == 6 && !strcmp(argv[5], "--elite");
    if ((!elite && argc != 5) || !getenv("DISPLAY") || strcmp(getenv("DISPLAY"), ":1") ||
        strlen(argv[1]) != 3 || argv[1][0] != ':' ||
        strspn(argv[1] + 1, "0123456789") != 2)
        return 2;
    int number = atoi(argv[1] + 1);
    if (elite ? (number < 65 || number > 79) : (number < 80 || number > 89))
        return 2;
    struct stat st;
    if (argv[2][0] != '/' || lstat(argv[2], &st) || !S_ISREG(st.st_mode) ||
        st.st_nlink != 1 || !st.st_size || (st.st_mode & 077))
        return 2;
    Display *d = XOpenDisplay(NULL);
    if (!d)
        return 3;
    setenv("XAUTHORITY", argv[2], 1);
    Display *g = XOpenDisplay(argv[1]);
    if (!g)
        return 3;
    XSetErrorHandler(xerr);
    Window outer = strtoul(argv[3], NULL, 0), game = strtoul(argv[4], NULL, 0),
           root = DefaultRootWindow(d);
    if (!known(d, outer, elite ? "Elite Dangerous | Steam | WinBox" : "DMC5 | WinBox", "Xephyr") ||
        !known(g, game, elite ? "Elite - Dangerous (CLIENT)" : "Devil May Cry 5",
               elite ? "elitedangerous64.exe" : "devilmaycry5.exe"))
        return 4;
    XWindowAttributes a, ga;
    int op, de, err, tmp;
    if (!XGetWindowAttributes(d, outer, &a) || !XGetWindowAttributes(g, game, &ga) ||
        a.map_state != IsViewable || ga.map_state != IsViewable ||
        !XQueryExtension(d, "RENDER", &op, &tmp, &err) ||
        !XQueryExtension(d, "DAMAGE", &op, &de, &err) ||
        !XQueryExtension(d, "Composite", &op, &tmp, &err) ||
        !XQueryExtension(g, "XTEST", &op, &tmp, &err))
        return 5;
    XSelectInput(g, game, StructureNotifyMask);
    XSelectInput(d, outer, StructureNotifyMask);
    XCompositeRedirectWindow(d, outer, CompositeRedirectAutomatic);
    XSync(d, False);
    if (bad)
        return 6;
    Pixmap pix = XCompositeNameWindowPixmap(d, outer);
    Picture src = XRenderCreatePicture(d, pix, XRenderFindVisualFormat(d, a.visual), 0, NULL);
    XRenderSetPictureFilter(d, src, FilterBilinear, NULL, 0);
    XID dmg = XDamageCreate(d, outer, XDamageReportNonEmpty);
    XSync(d, False);
    if (bad)
        return 7;
    int w = DisplayWidth(d, 0), h = DisplayHeight(d, 0);
    Window out = XCreateSimpleWindow(d, root, 0, 0, w, h, 0, 0, 0);
    XStoreName(d, out, elite ? "WinBox | Elite | F11" : "WinBox | DMC5 | F11");
    XClassHint cls = {elite ? "winbox-elite" : "winbox-dmc5",
                      elite ? "WinBoxElite" : "WinBoxDMC5"};
    XSetClassHint(d, out, &cls);
    Picture dst =
        XRenderCreatePicture(d, out, XRenderFindVisualFormat(d, DefaultVisual(d, 0)), 0, NULL);
    Atom state = XInternAtom(d, "_NET_WM_STATE", False),
         fs = XInternAtom(d, "_NET_WM_STATE_FULLSCREEN", False);
    Atom del = XInternAtom(d, "WM_DELETE_WINDOW", False);
    XSetWMProtocols(d, out, &del, 1);
    XChangeProperty(d, out, state, XInternAtom(d, "ATOM", False), 32, PropModeReplace,
                    (unsigned char *)&fs, 1);
    XSelectInput(d, out,
                 StructureNotifyMask | ExposureMask | KeyPressMask | KeyReleaseMask |
                     FocusChangeMask | ButtonPressMask | ButtonReleaseMask | PointerMotionMask |
                     VisibilityChangeMask);
    XColor black = {0};
    Pixmap dot = XCreateBitmapFromData(d, out, "\0", 1, 1);
    Cursor cur = XCreatePixmapCursor(d, dot, dot, &black, &black, 0, 0);
    XDefineCursor(d, out, cur);
    XMapRaised(d, out);
    XFlush(d);
    XFlush(g);
    int control = fstat(0, &st) == 0 && S_ISFIFO(st.st_mode) ? 0 : -1;
    struct pollfd fd[3] = {
        {ConnectionNumber(d), POLLIN, 0}, {ConnectionNumber(g), POLLIN, 0}, {control, POLLIN, 0}};
    int visible = 1, draw = 1, resize = 1, pressed[256] = {0}, buttons[32] = {0}, sx = 0, sy = 0,
        sw = a.width, sh = a.height;
    while (!bad) {
        while (XPending(g)) {
            XEvent e;
            XNextEvent(g, &e);
            if (e.type == DestroyNotify)
                return 0;
            if (e.type == ConfigureNotify || e.type == MapNotify)
                resize = 1;
        }
        while (XPending(d)) {
            XEvent e;
            XNextEvent(d, &e);
            if (e.type == de + XDamageNotify) {
                XDamageSubtract(d, dmg, None, None);
                draw = 1;
                continue;
            }
            if (e.type == DestroyNotify)
                return 0;
            if (e.type == ConfigureNotify && e.xconfigure.window == out) {
                w = e.xconfigure.width;
                h = e.xconfigure.height;
                resize = 1;
            }
            if (e.type == Expose)
                draw = 1;
            if (e.type == VisibilityNotify) {
                visible = e.xvisibility.state != VisibilityFullyObscured;
                draw = 1;
            }
            if (e.type == ClientMessage && (Atom)e.xclient.data.l[0] == del)
                goto done;
            if (e.type == KeyPress || e.type == KeyRelease) {
                unsigned int key = e.xkey.keycode;
                Bool down = e.type == KeyPress;
                KeySym sym = XkbKeycodeToKeysym(d, key, 0, 0);
                if (sym == XK_F11) {
                    if (down) {
                        XEvent msg = {0};
                        msg.xclient.type = ClientMessage;
                        msg.xclient.window = out;
                        msg.xclient.message_type = state;
                        msg.xclient.format = 32;
                        msg.xclient.data.l[0] = 2;
                        msg.xclient.data.l[1] = fs;
                        msg.xclient.data.l[3] = 1;
                        XSendEvent(d, root, False,
                                   SubstructureNotifyMask | SubstructureRedirectMask, &msg);
                    }
                } else if (key < 256 &&
                           (!down || (!(e.xkey.state & (Mod1Mask | Mod4Mask | ControlMask)) &&
                                      focused(g, game)))) {
                    KeyCode k = down ? XKeysymToKeycode(g, sym) : pressed[key];
                    if (k) {
                        XTestFakeKeyEvent(g, k, down, 0);
                        pressed[key] = down ? k : 0;
                    }
                }
            }
            if (e.type == MotionNotify || e.type == ButtonPress || e.type == ButtonRelease) {
                if (e.type != ButtonRelease && !focused(g, game))
                    continue;
                int x = e.type == MotionNotify ? e.xmotion.x : e.xbutton.x,
                    y = e.type == MotionNotify ? e.xmotion.y : e.xbutton.y;
                if (x >= 0 && y >= 0 && x < w && y < h)
                    XTestFakeMotionEvent(g, 0, sx + x * sw / w, sy + y * sh / h, 0);
                if (e.type != MotionNotify && e.xbutton.button < 32) {
                    int b = e.xbutton.button;
                    buttons[b] = e.type == ButtonPress;
                    XTestFakeButtonEvent(g, b, buttons[b], 0);
                }
            }
            if (e.type == FocusOut) {
                for (int k = 0; k < 256; k++)
                    if (pressed[k]) {
                        XTestFakeKeyEvent(g, pressed[k], False, 0);
                        pressed[k] = 0;
                    }
                for (int b = 1; b < 32; b++)
                    if (buttons[b]) {
                        XTestFakeButtonEvent(g, b, False, 0);
                        buttons[b] = 0;
                    }
            }
        }
        if (resize && w > 0 && h > 0) {
            int x, y;
            Window ch;
            if (XGetWindowAttributes(g, game, &ga) &&
                XTranslateCoordinates(g, game, DefaultRootWindow(g), 0, 0, &x, &y, &ch) && x >= 0 &&
                y >= 0 && ga.width >= 320 && ga.height >= 180 && x + ga.width <= a.width &&
                y + ga.height <= a.height) {
                sx = x;
                sy = y;
                sw = ga.width;
                sh = ga.height;
            }
            XTransform t = {{{XDoubleToFixed((double)sw / w), 0, XDoubleToFixed(sx)},
                             {0, XDoubleToFixed((double)sh / h), XDoubleToFixed(sy)},
                             {0, 0, XDoubleToFixed(1)}}};
            XRenderSetPictureTransform(d, src, &t);
            resize = 0;
            draw = 1;
        }
        if (visible && draw) {
            XRenderComposite(d, PictOpSrc, src, None, dst, 0, 0, 0, 0, 0, 0, w, h);
            draw = 0;
        }
        XFlush(d);
        XFlush(g);
        if (XEventsQueued(d, QueuedAlready) || XEventsQueued(g, QueuedAlready))
            continue;
        if (poll(fd, 3, -1) < 0) {
            if (errno == EINTR)
                continue;
            return 8;
        }
        if (fd[2].revents || ((fd[0].revents | fd[1].revents) & (POLLHUP | POLLERR)))
            break;
    }
done:
    if (!bad) {
        for (int k = 0; k < 256; k++)
            if (pressed[k])
                XTestFakeKeyEvent(g, pressed[k], False, 0);
        for (int b = 1; b < 32; b++)
            if (buttons[b])
                XTestFakeButtonEvent(g, b, False, 0);
        XFlush(g);
    }
    return bad ? 9 : 0;
}
