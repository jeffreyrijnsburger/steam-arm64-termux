#include <assert.h>
#include "../local/view/fit.h"
int main(void){
    Rect a=fit(536,538,960,540), b=fit(1040,382,960,540);
    assert(a.w==536 && a.h==301 && a.y==118);
    assert(b.w==679 && b.h==382 && b.x==180);
    assert(fit(0,0,960,540).w==0);
    for(int w=1;w<=4096;w+=11){
        for(int h=1;h<=4096;h+=13){
            Rect r=fit(w,h,960,540);
            assert(r.w>0 && r.h>0 && r.x>=0 && r.y>=0);
            assert(r.w+r.x<=w && r.h+r.y<=h && (r.w==w||r.h==h));
        }
    }
    return 0;
}
