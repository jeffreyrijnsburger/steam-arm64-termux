#include "receiver.h"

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
