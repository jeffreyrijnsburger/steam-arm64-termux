#include <assert.h>
#include <stdio.h>
#include "../winbox-pad/wire.h"

int main(int argc,char **argv){
    unsigned char key[16],data[58],ack[44];
    uint64_t now=1234567890, last=0;
    for(int i=0;i<16;++i)key[i]=i;
    assert(argc==5);
    FILE *f=fopen(argv[1],"rb");
    assert(f && fread(data,1,58,f)==58 && fgetc(f)==EOF);
    fclose(f);
    assert(data[12]==1 && data[13]==128);
    assert(!pad_verify(key,data,57,now,&last));
    assert(!pad_verify(key,data,58,now-1,&last));
    assert(!pad_verify(key,data,58,now+800000001,&last));
    data[13]^=1;
    assert(!pad_verify(key,data,58,now,&last));
    data[13]^=1;
    assert(pad_verify(key,data,58,now,&last));
    assert(!pad_verify(key,data,58,now,&last));
    assert(pad_ack(key,data,ack));
    f=fopen(argv[2],"wb");
    assert(f && fwrite(ack,1,sizeof(ack),f)==sizeof(ack));
    assert(fclose(f)==0);
    uint64_t polled=0;
    unsigned char poll[44],feedback[48];
    f=fopen(argv[3],"rb");
    assert(f&&fread(poll,1,44,f)==44&&fgetc(f)==EOF);
    fclose(f);
    assert(!pad_feedback(key,poll,43,now,&polled,0,feedback));
    assert(!pad_feedback(key,poll,44,now-1,&polled,0,feedback));
    assert(!pad_feedback(key,poll,44,now+150000001,&polled,0,feedback));
    poll[18]^=1;
    assert(!pad_feedback(key,poll,44,now,&polled,0,feedback));
    poll[18]^=1;
    assert(!pad_feedback(key,ack,44,now,&polled,0,feedback));
    assert(pad_feedback(key,poll,44,now,&polled,0xd2f07d00u,feedback));
    assert(!pad_feedback(key,poll,44,now,&polled,0,feedback));
    f=fopen(argv[4],"wb");
    assert(f&&fwrite(feedback,1,sizeof(feedback),f)==sizeof(feedback));
    return fclose(f)!=0;
}
