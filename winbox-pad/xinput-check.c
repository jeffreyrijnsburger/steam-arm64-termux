typedef unsigned int U;
typedef unsigned short S;
typedef unsigned char B;
typedef struct {U packet; S buttons; B lt,rt; short lx,ly,rx,ry;} State;
#define API __declspec(dllimport)
API void __stdcall ExitProcess(U);
API void __stdcall Sleep(U);
API U __stdcall XInputGetState(U, State*);
API void* __stdcall GetStdHandle(U);
API int __stdcall WriteFile(void*,void*,U,U*,void*);
static char buf[64]; static U n;
void num(int v) {if(v<0) {buf[n++]='-';v=-v;}if(v>=10)num(v/10);buf[n++]='0'+v%10;}
void field(int v){num(v);buf[n++]=' ';}
void entry(void) {
 State s={0}; U wrote, last=12345678,rc=1;
 for(U t=0;t<3000;t++){
  U r=XInputGetState(0,&s);
  if(!r)rc=0;
  if(t==0||(!r&&last!=s.packet)){
   n=0;field(r);field(s.buttons);field(s.lt);field(s.rt);field(s.lx);field(s.ly);field(s.rx);field(s.ry);buf[n++]='\n';
   WriteFile(GetStdHandle(-11),buf,n,&wrote,0);last=r?12345678:s.packet;
  }
  Sleep(50);
 }
 ExitProcess(rc);
}
