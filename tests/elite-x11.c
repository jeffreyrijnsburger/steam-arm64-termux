/* Only for the two disposable Xvfb displays created on the GitHub runner. */
#include <X11/Xlib.h>
#include <X11/Xutil.h>
#include <X11/Xatom.h>
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/wait.h>
#include <unistd.h>

static Window sample(Display *d, char *title, char *name, unsigned long color) {
    Window w = XCreateSimpleWindow(d, DefaultRootWindow(d), 0, 0, 320, 180, 0, 0, color);
    XClassHint cls = {name, name};
    XSetClassHint(d, w, &cls);
    XStoreName(d, w, title);
    XMapWindow(d, w);
    XSync(d, False);
    return w;
}

static Window viewer(Display *d) {
    Window root, parent, *children = NULL, found = None;
    unsigned int n;
    assert(XQueryTree(d, DefaultRootWindow(d), &root, &parent, &children, &n));
    for (unsigned int i = 0; i < n; i++) {
        char *title = NULL;
        if (XFetchName(d, children[i], &title) && title) {
            if (!strcmp(title, "WinBox | Elite | F11"))
                found = children[i];
            XFree(title);
        }
    }
    if (children)
        XFree(children);
    return found;
}

int main(int argc, char **argv) {
    assert(argc == 2 && getenv("GITHUB_ACTIONS") && getenv("HOST_AUTH"));
    assert(!strcmp(getenv("DISPLAY"), ":68"));
    char *guest_auth = strdup(getenv("XAUTHORITY"));
    assert(guest_auth);
    Display *guest = XOpenDisplay(NULL);
    assert(guest);
    setenv("XAUTHORITY", getenv("HOST_AUTH"), 1);
    setenv("DISPLAY", ":1", 1);
    Display *host = XOpenDisplay(NULL);
    assert(host && DisplayWidth(host, 0) == 640 && DisplayHeight(host, 0) == 360);
    Window outer = sample(host, "Elite Dangerous | Steam | WinBox", "Xephyr", 0x11cc33);
    sample(guest, "Launcher", "edlaunch.exe", 0);
    int control[2];
    assert(pipe(control) == 0);
    pid_t pid = fork();
    assert(pid >= 0);
    if (!pid) {
        close(control[1]);
        assert(dup2(control[0], STDIN_FILENO) >= 0);
        execlp("python3", "python3", "-IB", argv[1], "--elite", ":68", guest_auth, NULL);
        _exit(127);
    }
    free(guest_auth);
    close(control[0]);
    sleep(2);
    assert(!viewer(host));
    Window game = sample(guest, "Elite - Dangerous (CLIENT)", "elitedangerous64.exe", 0);
    /* XStoreName can be flushed before the fullscreen hint and XMapRaised. */
    Window out = None;
    XWindowAttributes attr = {0};
    for (int i = 0; i < 120; ++i) {
        usleep(100000);
        out = viewer(host);
        if (out && XGetWindowAttributes(host, out, &attr) && attr.map_state == IsViewable)
            break;
    }
    assert(out && attr.map_state == IsViewable);
    assert(attr.width == 640 && attr.height == 360 && !attr.x && !attr.y);
    Atom type;
    int format;
    unsigned long count, left;
    unsigned char *data = NULL;
    assert(XGetWindowProperty(host, out, XInternAtom(host, "_NET_WM_STATE", False), 0, 1,
                              False, XA_ATOM, &type, &format, &count, &left, &data) == Success);
    Atom fullscreen = XInternAtom(host, "_NET_WM_STATE_FULLSCREEN", False);
    fprintf(stderr, "Mapped %dx%d, state type=%lu format=%d count=%lu value=%lu expected=%lu\n",
            attr.width, attr.height, type, format, count,
            count && format == 32 ? *(Atom *)data : 0UL, fullscreen);
    assert(type == XA_ATOM && count == 1 && format == 32 && *(Atom *)data == fullscreen);
    XFree(data);
    /* A pixel beyond the unscaled rectangle must follow a new source frame. */
    XSetWindowBackground(host, outer, 0xaf2070);
    XClearWindow(host, outer);
    XSync(host, False);
    int painted = 0;
    for (int i = 0; i < 30 && !painted; ++i) {
        usleep(50000);
        XImage *img = XGetImage(host, out, 510, 270, 1, 1, AllPlanes, ZPixmap);
        assert(img);
        painted = XGetPixel(img, 0, 0) == 0xaf2070;
        XDestroyImage(img);
    }
    assert(painted);
    XDestroyWindow(guest, game);
    XSync(guest, False);
    int status;
    assert(waitpid(pid, &status, 0) == pid && WIFEXITED(status) && WEXITSTATUS(status) == 0);
    close(control[1]);
    XCloseDisplay(guest);
    XCloseDisplay(host);
    puts("Synthetic Elite launcher, fullscreen state, scaled frame and exit OK");
}
