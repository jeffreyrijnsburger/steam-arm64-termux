/* Private substitute for the one lsof query used by Steam on Android.
 * Record only the network service's own local TCP endpoints. Never report
 * an owner merely because a Steam process exists. No socket data is read. */
#define _GNU_SOURCE
#include <arpa/inet.h>
#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#ifndef ROOT
#define ROOT "/root/.local/opt/steam-arm64"
#endif
#define BINARY ROOT "/client/steamrtarm64/"
#define RUN ROOT "/run/loopback/"
struct endpoint { int pid, fd; unsigned port, peer; ino_t inode; };
static int network_service(int pid) {
    char fn[80], buf[16384];
    snprintf(fn,sizeof(fn),"/proc/%d/cmdline",pid);
    int f=open(fn,O_RDONLY|O_CLOEXEC);
    if(f<0) return 0;
    ssize_t n=read(f,buf,sizeof(buf));
    close(f);
    static const char arg[]="--utility-sub-type=network.mojom.NetworkService";
    return n>0 && memmem(buf,n,arg,sizeof(arg))!=NULL;
}
#ifndef LOOKUP
void remember_connection(int fd, const struct sockaddr *addr, socklen_t len) {
    if(!addr || addr->sa_family!=AF_INET || len<sizeof(struct sockaddr_in)) return;
    const struct sockaddr_in *dest=(const struct sockaddr_in *)addr;
    if(dest->sin_addr.s_addr!=htonl(INADDR_LOOPBACK)) return;
    struct sockaddr_in src;
    socklen_t sl=sizeof(src);
    struct stat st;
    int type=0;
    socklen_t tl=sizeof(type);
    if(getsockopt(fd,SOL_SOCKET,SO_TYPE,&type,&tl)||type!=SOCK_STREAM ||
        getsockname(fd,(void *)&src,&sl)||src.sin_addr.s_addr!=htonl(INADDR_LOOPBACK)||
        !src.sin_port || fstat(fd,&st) || !network_service(getpid())) return;
    /* One file per actual client port. mode 0600 within a 0700 directory. */
    struct endpoint e={getpid(),fd,ntohs(src.sin_port),ntohs(dest->sin_port),st.st_ino};
    char path[PATH_MAX];
    snprintf(path,sizeof(path),RUN "%u",e.port);
    int f=open(path,O_WRONLY|O_CREAT|O_TRUNC|O_NOFOLLOW|O_CLOEXEC,0600);
    if(f>=0) { ssize_t wrote=write(f,&e,sizeof(e)); (void)wrote; close(f); }
}
#else
static int parent(int pid){
    char path[96],line[256]; int p=0;
    snprintf(path,sizeof(path),"/proc/%d/status",pid);
    FILE *f=fopen(path,"r");
    if(!f) return 0;
    while(fgets(line,sizeof(line),f)) if(sscanf(line,"PPid:%d",&p)==1) break;
    fclose(f); return p;
}
static int same_exe(int pid,const char *expected) {
    char path[96]; struct stat a,b;
    snprintf(path,sizeof(path),"/proc/%d/exe",pid);
    return pid>1 && !stat(path,&a) && !stat(expected,&b) &&
        a.st_ino==b.st_ino && a.st_dev==b.st_dev;
}
int main(int argc,char **argv){
    unsigned port=0; char extra;
    if(argc!=6 || strcmp(argv[1],"-P") || strcmp(argv[2],"-F") ||
       strcmp(argv[3],"upnR") || strcmp(argv[4],"-i") ||
       sscanf(argv[5],"TCP@127.0.0.1:%5u%c",&port,&extra)!=1 ||
       port==0 || port>65535) return 1;
    char path[PATH_MAX];
    snprintf(path,sizeof(path),RUN "%u",port);
    int f=open(path,O_RDONLY|O_CLOEXEC|O_NOFOLLOW);
    if(f<0) return 1;
    struct endpoint e;
    ssize_t n=read(f,&e,sizeof(e)); close(f);
    if(n!=sizeof(e) || e.port!=port || !e.peer || e.peer>65535 || e.fd<0 ||
       !same_exe(e.pid,BINARY "steamwebhelper") || !network_service(e.pid)) return 1;
    int p=parent(e.pid);
    if(!same_exe(p,BINARY "steamwebhelper") || !same_exe(parent(p),BINARY "steam")) return 1;
    snprintf(path,sizeof(path),"/proc/%d/fd/%d",e.pid,e.fd);
    struct stat st;
    if(stat(path,&st) || !S_ISSOCK(st.st_mode) || st.st_ino!=e.inode ||
       st.st_uid!=geteuid()) return 1;
    printf("p%d\nR%d\nu%u\nn127.0.0.1:%u->127.0.0.1:%u\n",e.pid,p,st.st_uid,port,e.peer);
    return 0;
}
#endif
