/* Each test owns a fresh localhost port and uses only a throwaway key. */
#define WINBOX_PAD_PORT 0
#include "../local/ppsspp/controller.c"
#include <assert.h>

int main(void){
    char path[4096];
    assert(getenv("TEST_ROOT"));
    assert(snprintf(path,sizeof(path),"%s/test-pad",getenv("TEST_ROOT"))<(int)sizeof(path));
    unsigned char key[16]={1,2,3};
    int out=open(path,O_WRONLY|O_CREAT|O_EXCL,0600);
    assert(out>=0 && write(out,key,16)==16);
    close(out);
    setenv("WINBOX_PAD_KEY",path,1);
    setenv("SDL_JOYSTICK_HIDAPI","0",1);
    assert(SDL_Init(SDL_INIT_JOYSTICK|SDL_INIT_GAMECONTROLLER)==0);
    assert(sock>=0 && js);
    struct sockaddr_in addr;
    socklen_t len=sizeof(addr);
    assert(getsockname(sock,(void*)&addr,&len)==0);
    assert(addr.sin_addr.s_addr==htonl(INADDR_LOOPBACK));
    int client=socket(AF_INET,SOCK_DGRAM|SOCK_CLOEXEC,0);
    assert(client>=0 && !connect(client,(void*)&addr,len));
    int index=0;
    while(index<SDL_NumJoysticks() && SDL_JoystickGetDeviceInstanceID(index)!=SDL_JoystickInstanceID(js))index++;
    assert(index<SDL_NumJoysticks() && SDL_IsGameController(index));
    SDL_GameController *pad=SDL_GameControllerOpen(index);
    assert(pad);
    unsigned char data[58]="WBP2";
    struct timespec t;
    assert(!clock_gettime(CLOCK_BOOTTIME,&t));
    uint64_t stamp=htole64((uint64_t)t.tv_sec*1000000000+t.tv_nsec);
    memcpy(data+4,&stamp,8);
    data[12]=1;data[13]=0x80;
    data[15]=0x40;data[23]=0x80;data[25]=0x7f;
    assert(pad_mac(key,data,26,data+26));
    assert(send(client,data,58,0)==58);
    SDL_Event e;
    int seen=0;
    for(int i=0;i<64 && SDL_PollEvent(&e);i++)
        if(e.type==SDL_CONTROLLERBUTTONDOWN && e.cbutton.button==SDL_CONTROLLER_BUTTON_A)seen=1;
    assert(seen && SDL_GameControllerGetButton(pad,SDL_CONTROLLER_BUTTON_A));
    assert(SDL_GameControllerGetButton(pad,SDL_CONTROLLER_BUTTON_RIGHTSHOULDER));
    assert(!SDL_GameControllerGetButton(pad,SDL_CONTROLLER_BUTTON_LEFTSHOULDER));
    assert(SDL_GameControllerGetAxis(pad,SDL_CONTROLLER_AXIS_LEFTX)==16384);
    unsigned char reply[44],expected[44];
    assert(recv(client,reply,sizeof(reply),MSG_DONTWAIT)==44);
    assert(pad_ack(key,data,expected)&&!memcmp(reply,expected,44));
    last=SDL_GetTicks()-801;
    SDL_WaitEventTimeout(&e,1);
    assert(!SDL_GameControllerGetButton(pad,SDL_CONTROLLER_BUTTON_A));
    assert(!SDL_GameControllerGetAxis(pad,SDL_CONTROLLER_AXIS_LEFTX));
    close(client);
    SDL_GameControllerClose(pad);
    SDL_Quit();
    puts("PPSSPP SDL2 button, trigger, half-stick, acknowledgement and release OK");
}
