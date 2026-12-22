#define _GNU_SOURCE
#include <SDL2/SDL.h>
#include <arpa/inet.h>
#include <sys/prctl.h>
#include <sys/socket.h>
#include <dlfcn.h>
#include <stdio.h>
#include <unistd.h>
#include <string.h>
#include <stdlib.h>
#include <errno.h>
#include <poll.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <time.h>
#include "wire.h"
#include <stdatomic.h>

static uint64_t last_poll;
static _Atomic uint64_t vibration;
/* The SDL callback can run on a different thread. No network I/O here. */
static int SDLCALL rumble(void *unused, Uint16 low, Uint16 high){
 (void)unused;
 uint32_t levels=(uint32_t)low|((uint32_t)high<<16);
 atomic_store(&vibration, levels?((uint64_t)SDL_GetTicks()<<32)|levels:0);
 return 0;
}
static uint32_t motors(Uint32 now){
 uint64_t v=atomic_load(&vibration);
 if(!v || (Uint32)(now-(Uint32)(v>>32))>3000u)return 0;
 return (uint32_t)v;
}
static uint64_t last_tick;
static int sock=-1;
static SDL_Joystick *js;
static Uint32 last;
static unsigned char token[16];
static void state(int mask,const Sint16 *axis) {
 for(int i=0;i<15;i++)SDL_JoystickSetVirtualButton(js,i,(mask>>i)&1);
 for(int i=0;i<6;i++)SDL_JoystickSetVirtualAxis(js,i,axis[i]);
 SDL_JoystickUpdate();
}
static void neutral(void){const Sint16 z[6]={0,0,0,0,-32768,-32768};state(0,z);}
static int start(void){
 const char *path=getenv("WINBOX_PAD_KEY");
 if(!path || path[0]!='/')return -1;
 int key=open(path,O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
 if(key<0)return -1;
 struct stat st;
 int valid=fstat(key,&st)==0 && S_ISREG(st.st_mode) && st.st_uid==geteuid() &&
     (st.st_mode&0077)==0 && st.st_size==16 && read(key,token,sizeof(token))==sizeof(token);
 close(key);
 if(!valid){errno=EACCES;return -1;}
 int fd=socket(AF_INET,SOCK_DGRAM|SOCK_NONBLOCK|SOCK_CLOEXEC,0);
 if(fd<0)return -1;
 struct sockaddr_in addr={.sin_family=AF_INET,.sin_port=htons(44784),.sin_addr.s_addr=htonl(INADDR_LOOPBACK)};
 if(bind(fd,(void*)&addr,sizeof(addr))<0){close(fd);return -1;}
 SDL_VirtualJoystickDesc d={.version=SDL_VIRTUAL_JOYSTICK_DESC_VERSION,
 .Rumble=rumble,.name="WinBox Gamepad",.type=SDL_JOYSTICK_TYPE_GAMECONTROLLER,.naxes=6,.nbuttons=15,
 .vendor_id=0x045e,.product_id=0x028e,.button_mask=0x7fff,.axis_mask=63};
 int index=SDL_JoystickAttachVirtualEx(&d);
 if(index<0||!(js=SDL_JoystickOpen(index))){close(fd);return -1;}
 struct timespec t;
 if(clock_gettime(CLOCK_BOOTTIME,&t)<0){close(fd);return -1;}
 last_tick=(uint64_t)t.tv_sec*1000000000+t.tv_nsec;
 last_poll=last_tick;
 sock=fd;neutral();
 fprintf(stderr,"WinBox Gamepad SDL ready (%s)\n",SDL_IsGameController(index)?"controller":"joystick");return 0;
}
static void pump(void){
 if(sock<0)return;
 unsigned char data[59]; struct sockaddr_in src;
 socklen_t slen=sizeof(src);
 ssize_t len=recvfrom(sock,data,sizeof(data),MSG_DONTWAIT,(void*)&src,&slen);
 Uint32 now=SDL_GetTicks();
 struct timespec t;
 if(last && ((Sint32)(now-last))>800){
    neutral();last=0;atomic_store(&vibration,0);
 }
 if(len==44 && last && src.sin_addr.s_addr==htonl(INADDR_LOOPBACK) &&
    clock_gettime(CLOCK_BOOTTIME,&t)==0){
    unsigned char feedback[48];
    if(pad_feedback(token,data,44,(uint64_t)t.tv_sec*1000000000+t.tv_nsec,
                    &last_poll,motors(now),feedback))
        sendto(sock,feedback,sizeof(feedback),MSG_DONTWAIT,(void*)&src,slen);
    return;
 }
 if(len==58 && src.sin_addr.s_addr==htonl(INADDR_LOOPBACK) &&
    clock_gettime(CLOCK_BOOTTIME,&t)==0 &&
    pad_verify(token,data,len,(uint64_t)t.tv_sec*1000000000+t.tv_nsec,&last_tick)){
   Sint16 axes[6];
   for(int i=0;i<6;i++)axes[i]=(Sint16)(data[14+i*2]|(data[15+i*2]<<8));
   state(data[12]|((data[13]&127)<<8),axes);
   last=now|1u;
   unsigned char reply[44];
   if((data[13]&128) && pad_ack(token,data,reply))
      sendto(sock,reply,sizeof(reply),MSG_DONTWAIT,(void*)&src,slen);
 }
}
int SDL_Init(Uint32 flags){
 int (*real)(Uint32)=dlsym(RTLD_NEXT,"SDL_Init");
 char name[16]={0};prctl(PR_GET_NAME,name);
 int enabled=getenv("WINBOX_CONTROLLER") && !strcmp(getenv("WINBOX_CONTROLLER"),"1") && ((flags&SDL_INIT_GAMECONTROLLER)!=0) && !strcmp(name,"winedevice.exe");
 if(enabled)flags&=~SDL_INIT_HAPTIC;
 int r=real(flags);
 if(enabled&&r==0&&sock<0&&start()<0)fprintf(stderr,"WinBox pad init: %s (%s)\n",SDL_GetError(),strerror(errno));
 return r;
}
int SDL_WaitEventTimeout(SDL_Event *event,int ms){
 static int (*real)(SDL_Event*,int);
 if(!real) real=dlsym(RTLD_NEXT,"SDL_WaitEventTimeout");
 if(sock<0||!event||ms!=10)return real(event,ms);
 // Only a virtual joystick is active here. Wait on the socket instead
 // of asking SDL to scan the entire Android input tree every millisecond.
 if(SDL_PeepEvents(event,1,SDL_GETEVENT,SDL_FIRSTEVENT,SDL_LASTEVENT)>0)return 1;
 struct pollfd f={.fd=sock,.events=POLLIN};
 poll(&f,1,40);
 pump();
 if(SDL_PeepEvents(event,1,SDL_GETEVENT,SDL_FIRSTEVENT,SDL_LASTEVENT)>0)return 1;
 event->type=0;
 return 0;
}
