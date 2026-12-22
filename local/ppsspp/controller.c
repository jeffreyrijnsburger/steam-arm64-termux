/* One process-local controller for the SDL2 build of PPSSPP. */
#define WINBOX_PPSSPP
#include "../../winbox-pad/receiver.h"

static void drain(void){
    if(sock<0)return;
    struct pollfd fd={.fd=sock,.events=POLLIN};
    /* Check for a release timeout even on frames without new input.
       Bound work per call so traffic cannot starve the renderer. */
    for(int i=0;i<32;i++){
        pump();
        if(poll(&fd,1,0)<=0)break;
    }
}

int SDL_Init(Uint32 flags){
    int (*real)(Uint32)=dlsym(RTLD_NEXT,"SDL_Init");
    if(!real)return -1;
    int r=real(flags);
    if(!r && (flags&SDL_INIT_GAMECONTROLLER) && sock<0 && getenv("WINBOX_PAD_KEY") && start()<0)
        fprintf(stderr,"WinBox Pad 2 unavailable: %s\n",strerror(errno));
    return r;
}

int SDL_PollEvent(SDL_Event *event){
    static int (*real)(SDL_Event*);
    if(!real)real=dlsym(RTLD_NEXT,"SDL_PollEvent");
    drain();
    return real(event);
}

int SDL_WaitEventTimeout(SDL_Event *event,int ms){
    static int (*real)(SDL_Event*,int);
    if(!real)real=dlsym(RTLD_NEXT,"SDL_WaitEventTimeout");
    if(sock<0)return real(event,ms);
    Uint32 t=SDL_GetTicks();
    for(;;){
        drain();
        int remain=ms<0?12:ms-(int)(SDL_GetTicks()-t);
        if(real(event,remain<0?0:remain>12?12:remain))return 1;
        if(ms>=0 && SDL_GetTicks()-t>=(Uint32)ms)return 0;
    }
}
