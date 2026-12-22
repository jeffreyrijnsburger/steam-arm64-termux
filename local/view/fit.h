#ifndef WINBOX_FIT_H
#define WINBOX_FIT_H
#include <stdint.h>
typedef struct { int x,y,w,h; } Rect;
static inline Rect fit(int w,int h,int sw,int sh){
    if(w<1||h<1||sw<1||sh<1) return (Rect){0};
    int a=w,b=h;
    if((int64_t)w*sh>(int64_t)h*sw) a=(int)((int64_t)h*sw/sh);
    else b=(int)((int64_t)w*sh/sw);
    if(a<1)a=1;
    if(b<1)b=1;
    return (Rect){(w-a)/2,(h-b)/2,a,b};
}
#endif
