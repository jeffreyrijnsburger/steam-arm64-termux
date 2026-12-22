/* Fixtures for a private TCP connection. No Steam client or network access required. */
#include <arpa/inet.h>
#include <string.h>
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>
#include <sys/wait.h>
#define HELPER ROOT "/client/steamrtarm64/steamwebhelper"
int main(int argc, char **argv){
    if(argc < 3){
        pid_t pid=fork(); assert(pid>=0);
        if(!pid){
            if(argc==1) execl(HELPER,HELPER,"child",NULL);
            else execl(HELPER,HELPER,"child","--utility-sub-type=network.mojom.NetworkService",NULL);
            _exit(1);
        }
        int status=0;
        assert(waitpid(pid,&status,0)==pid && WIFEXITED(status));
        return WEXITSTATUS(status);
    }
    int a=socket(AF_INET,SOCK_STREAM,0),b=socket(AF_INET,SOCK_STREAM,0);
    struct sockaddr_in addr={.sin_family=AF_INET,.sin_addr.s_addr=htonl(INADDR_LOOPBACK)};
    socklen_t len=sizeof(addr);
    assert(bind(a,(void *)&addr,len)==0 && listen(a,1)==0);
    assert(getsockname(a,(void *)&addr,&len)==0);
    int target=ntohs(addr.sin_port);
    assert(connect(b,(void *)&addr,len)==0);
    assert(getsockname(b,(void *)&addr,&len)==0);
    int local=ntohs(addr.sin_port);
    char cmd[1024],output[160],expected[160];
    snprintf(cmd,sizeof(cmd),ROOT "/lookup -P -F upnR -i TCP@127.0.0.1:%d",local);
    snprintf(expected,sizeof(expected),"p%d\nR%d\nu%u\nn127.0.0.1:%d->127.0.0.1:%d\n",
            getpid(),getppid(),geteuid(),local,target);
    FILE *p=popen(cmd,"r"); assert(p);
    size_t n=fread(output,1,sizeof(output)-1,p); output[n]=0;
    assert(pclose(p)==0 && !strcmp(output,expected));
    close(b);
    assert(system(cmd)!=0);
    puts("Correct endpoint and process, closed socket rejected");
    return 0;
}
