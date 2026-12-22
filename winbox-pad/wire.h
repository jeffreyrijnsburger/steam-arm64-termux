#ifndef WB_PAD_WIRE_H
#define WB_PAD_WIRE_H
#include <stdint.h>
#include <string.h>
#include <endian.h>
#include <openssl/crypto.h>
#include <openssl/hmac.h>

static int pad_mac(const unsigned char key[16], const unsigned char *data,
                   size_t len, unsigned char out[32]) {
    unsigned int n=0;
    return HMAC(EVP_sha256(),key,16,data,len,out,&n)!=NULL && n==32;
}

/* Android elapsedRealtimeNanos and Linux CLOCK_BOOTTIME share the same epoch.
 * Accept a fresh, strictly increasing timestamp for this receiver process. */
static int pad_verify(const unsigned char key[16], const unsigned char *data,
                      size_t len, uint64_t now, uint64_t *last_tick) {
    unsigned char mac[32];
    uint64_t tick;
    if(len!=58 || memcmp(data,"WBP2",4)!=0) return 0;
    memcpy(&tick,data+4,sizeof(tick));
    tick=le64toh(tick);
    if(tick<=*last_tick || tick>now || now-tick>800000000ULL) return 0;
    if(!pad_mac(key,data,26,mac) || CRYPTO_memcmp(mac,data+26,32)) return 0;
    *last_tick=tick;
    return 1;
}

static int pad_ack(const unsigned char key[16], const unsigned char data[58],
                   unsigned char reply[44]) {
    memcpy(reply,"WBA2",4);
    memcpy(reply+4,data+4,8);
    return pad_mac(key,reply,12,reply+12);
}

/* Independent, authenticated motor poll. Never reinterpret an input as a poll. */
static int pad_feedback(const unsigned char key[16], const unsigned char *data,
                        size_t len, uint64_t now, uint64_t *last_poll,
                        uint32_t motors, unsigned char reply[48]) {
    uint64_t tick;
    unsigned char mac[32];
    if(len!=44 || memcmp(data,"WBF2",4)!=0)return 0;
    memcpy(&tick,data+4,8);
    tick=le64toh(tick);
    if(tick<=*last_poll || tick>now || now-tick>150000000ULL)return 0;
    if(!pad_mac(key,data,12,mac) || CRYPTO_memcmp(mac,data+12,32))return 0;
    *last_poll=tick;
    memcpy(reply,"WBR2",4);
    memcpy(reply+4,data+4,8);
    motors=htole32(motors);
    memcpy(reply+12,&motors,4);
    return pad_mac(key,reply,16,reply+16);
}
#endif
