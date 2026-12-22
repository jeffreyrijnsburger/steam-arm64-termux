// MIT. Show only the Wine game surface inside a dedicated Xephyr window.
#include <X11/Xlib.h>
#include <X11/Xutil.h>
#include <X11/Xatom.h>
#include <X11/keysym.h>
#include <X11/extensions/Xrender.h>
#include <poll.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include "fit.h"
extern void XCompositeRedirectWindow(Display*,Window,int);
extern Pixmap XCompositeNameWindowPixmap(Display*,Window);
extern int XTestFakeKeyEvent(Display*,unsigned int,Bool,unsigned long);
extern XID XDamageCreate(Display*,Drawable,int);
extern void XDamageSubtract(Display*,XID,XID,XID);
static int failed;
static int on_error(Display *d,XErrorEvent *e){
    (void)d;
    fprintf(stderr,"X error %u in request %u\n",e->error_code,e->request_code);
    failed=1;
    return 0;
}
static Display *host,*guest;
static Window game,viewer;
static int is_class(Display *d,Window w,const char *name){
    XClassHint h={0};
    if(!XGetClassHint(d,w,&h))return 0;
    int yes=h.res_class&&!strcasecmp(h.res_class,name);
    XFree(h.res_name); XFree(h.res_class);
    return yes;
}
static void key(KeySym sym,int down){
    Window focus=None;
    int revert;
    XGetInputFocus(guest,&focus,&revert);
    if(focus!=game || !is_class(guest,game,"devilmaycry4specialedition.exe"))return;
    KeyCode k=XKeysymToKeycode(guest,sym);
    if(k) XTestFakeKeyEvent(guest,k,down,0);
    XFlush(guest);
}
static KeySym held[256];
static void release_keys(void){
    for(int i=0;i<256;i++){
        if(held[i])key(held[i],0);
        held[i]=NoSymbol;
    }
}
static long now(void){
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC,&t);
    return t.tv_sec*1000+t.tv_nsec/1000000;
}
static int bx[2], by[2],radius;
static void buttons(GC gc,Rect r,int width,int height){
    radius=23;
    for(int i=0;i<2;i++){
        bx[i]=width-39; by[i]=height-39-60*i;
        if(r.y>=56){
            bx[i]=width-97+60*i; by[i]=height-r.y/2;
        }
        XSetForeground(host,gc,i?0xb7373c:0x168350);
        XFillArc(host,viewer,gc,bx[i]-radius,by[i]-radius,2*radius,2*radius,0,360*64);
        XSetForeground(host,gc,0xffffff);
        XDrawString(host,viewer,gc,bx[i]-3,by[i]+4,i?"B":"A",1);
    }
}
int main(int argc,char **argv){
    if(argc!=4)return 2;
    Window outer=strtoul(argv[1],NULL,0);
    game=strtoul(argv[2],NULL,0);
    Window surface=strtoul(argv[3],NULL,0);
    host=XOpenDisplay(":1");
    const char *auth=getenv("WINBOX_VIEW_AUTH");
    if(!host||!auth||!*auth||setenv("XAUTHORITY",auth,1))return 3;
    guest=XOpenDisplay(":63");
    if(!guest)return 4;
    XSetErrorHandler(on_error);
    if(!is_class(host,outer,"Xephyr")||!is_class(guest,game,"devilmaycry4specialedition.exe"))return 5;
    Window root=DefaultRootWindow(host),parent,child,unused,*kids=NULL;
    unsigned count;
    if(!XQueryTree(guest,surface,&unused,&parent,&kids,&count)||parent!=game)return 6;
    if(kids)XFree(kids);
    int op,damage,err;
    if(!XQueryExtension(host,"Composite",&op,&err,&err)||
       !XQueryExtension(host,"DAMAGE",&op,&damage,&err)||
       !XQueryExtension(host,"RENDER",&op,&err,&err)||
       !XQueryExtension(guest,"XTEST",&op,&err,&err))return 7;
    XWindowAttributes wa,oa;
    if(!XGetWindowAttributes(host,root,&wa)||!XGetWindowAttributes(host,outer,&oa))return 8;
    int width=wa.width,height=wa.height;
    XCompositeRedirectWindow(host,outer,0);
    XSync(host,False);
    if(failed)return 9;
    Pixmap pix=XCompositeNameWindowPixmap(host,outer);
    XID dmg=XDamageCreate(host,outer,3);
    Picture src=XRenderCreatePicture(host,pix,XRenderFindVisualFormat(host,oa.visual),0,NULL);
    XRenderSetPictureFilter(host,src,FilterBilinear,NULL,0);
    XSync(host,False);
    if(failed)return 10;
    viewer=XCreateSimpleWindow(host,root,0,0,width,height,0,0,0);
    XStoreName(host,viewer,"WinBox | DMC4SE | F11");
    XClassHint hint={"winbox-view","WinBoxView"};
    XSetClassHint(host,viewer,&hint);
    Atom state=XInternAtom(host,"_NET_WM_STATE",False);
    Atom full=XInternAtom(host,"_NET_WM_STATE_FULLSCREEN",False);
    Atom close=XInternAtom(host,"WM_DELETE_WINDOW",False);
    XSetWMProtocols(host,viewer,&close,1);
    XChangeProperty(host,viewer,state,XA_ATOM,32,PropModeReplace,(unsigned char*)&full,1);
    XSelectInput(host,viewer,ExposureMask|StructureNotifyMask|KeyPressMask|KeyReleaseMask|
                 ButtonPressMask|FocusChangeMask|VisibilityChangeMask);
    XSelectInput(guest,game,StructureNotifyMask);
    XSelectInput(guest,surface,StructureNotifyMask);
    XMapRaised(host,viewer);
    Picture dest=XRenderCreatePicture(host,viewer,XRenderFindVisualFormat(host,wa.visual),0,NULL);
    GC gc=XCreateGC(host,viewer,0,NULL);
    XSync(host,False);
    XSync(guest,False);
    int refresh=1,dirty=1,visible=1;
    long next=0;
    Rect r={0};
    XWindowAttributes sa;
    int x=0,y=0;
    while(!failed){
        XEvent ev;
        while(XPending(guest)){
            XNextEvent(guest,&ev);
            if(ev.type==DestroyNotify||ev.type==UnmapNotify)return 0;
            if(ev.type==ConfigureNotify)refresh=dirty=1;
        }
        while(XPending(host)){
            XNextEvent(host,&ev);
            if(ev.type==damage){dirty=1;continue;}
            if(ev.type==ClientMessage&&(Atom)ev.xclient.data.l[0]==close){release_keys();return 0;}
            if(ev.type==ConfigureNotify){
                width=ev.xconfigure.width; height=ev.xconfigure.height;
                refresh=dirty=1;
            }
            if(ev.type==VisibilityNotify){
                visible=ev.xvisibility.state!=VisibilityFullyObscured;
                if(visible)dirty=1;
            }
            if(ev.type==Expose)dirty=1;
            if(ev.type==FocusOut)release_keys();
            if(ev.type==KeyRelease && ev.xkey.keycode<256){
                KeySym *k=&held[ev.xkey.keycode];
                if(*k)key(*k,0);
                *k=NoSymbol;
            }
            if(ev.type==KeyPress && ev.xkey.keycode<256){
                KeySym k=XLookupKeysym(&ev.xkey,0);
                if(k==XK_F11){release_keys();return 0;}
                if(k!=NoSymbol && !IsModifierKey(k) &&
                   !(ev.xkey.state&(Mod1Mask|Mod4Mask|ControlMask))){
                    held[ev.xkey.keycode]=k;
                    key(k,1);
                }
            }
            if(ev.type==ButtonPress&&ev.xbutton.button==1){
                for(int i=0;i<2;i++){
                    int a=ev.xbutton.x-bx[i],b=ev.xbutton.y-by[i];
                    if(a*a+b*b<=radius*radius){
                        KeySym k=i?XK_Escape:XK_Return;
                        key(k,1);
                        struct timespec delay={0,85000000};
                        nanosleep(&delay,NULL);
                        key(k,0);
                    }
                }
            }
        }
        if(dirty&&visible&&now()>=next){
            XDamageSubtract(host,dmg,None,None);
            if(refresh){
                if(!XGetWindowAttributes(guest,surface,&sa)||
                   !XTranslateCoordinates(guest,surface,DefaultRootWindow(guest),0,0,&x,&y,&child))
                    return 11;
                r=fit(width,height,sa.width,sa.height);
                if(!r.w||!r.h)return 12;
                XTransform transform={{{XDoubleToFixed((double)sa.width/r.w),0,XDoubleToFixed(x)},
                    {0,XDoubleToFixed((double)sa.height/r.h),XDoubleToFixed(y)},
                    {0,0,XDoubleToFixed(1)}}};
                XRenderSetPictureTransform(host,src,&transform);
                XClearWindow(host,viewer);
                refresh=0;
            }
            XRenderComposite(host,PictOpSrc,src,None,dest,0,0,0,0,r.x,r.y,r.w,r.h);
            buttons(gc,r,width,height);
            XFlush(host);
            dirty=0;
            next=now()+33;
        }
        struct pollfd fds[]={{ConnectionNumber(host),POLLIN,0},{ConnectionNumber(guest),POLLIN,0}};
        int delay=(int)(next-now());
        if(!XPending(host)&&!XPending(guest))
            poll(fds,2,(dirty&&visible)?(delay>0?delay:0):500);
    }
    return 13;
}
