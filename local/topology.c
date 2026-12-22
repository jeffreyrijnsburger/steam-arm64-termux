/* Only the Steam hardware query needs the glibc used by WinBox's Vulkan driver.
 * Avoid mixing different C libraries in one process. */
#define _GNU_SOURCE
#include <stdlib.h>
#include <unistd.h>
#include <string.h>
#include <limits.h>
#define ROOT "/root/.local/opt/steam-arm64"
#define B ROOT "/client/steamrtarm64"
#define W "/root/.local/opt/winbox/lib"
__attribute__((constructor))
static void use_winbox_for_gpu_query(int argc, char **argv, char **envp)
{
    char path[PATH_MAX];
    if (getenv("WINBOX_REEXEC") || argc < 1 || argc > 512) return;
    ssize_t len=readlink("/proc/self/exe",path,sizeof(path)-1);
    if(len<0) return;
    path[len]=0;
    if(strcmp(path,B "/steamsysinfo")) return;
    char *args[517]={W "/ld-linux-aarch64.so.1","--library-path",
      W ":" B ":" B "/libs:" ROOT "/extra/usr/lib/aarch64-linux-gnu", B "/steamsysinfo"};
    for (int i=1;i<argc;i++) args[3+i]=argv[i];
    if(setenv("WINBOX_REEXEC","1",1)) return;
    execv(args[0],args);
    _exit(126);
}
