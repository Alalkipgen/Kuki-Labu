#include "kuki_sha256.h"
#include <string.h>

typedef struct { uint32_t s[8]; uint64_t n; uint8_t b[64]; size_t c; } ctx;

static uint32_t ror(uint32_t x, int k) { return (x >> k) | (x << (32 - k)); }

void kuki_wipe(void *p, size_t n) {
    volatile uint8_t *v = (volatile uint8_t *)p;
    while (n--) *v++ = 0;
}

static const uint32_t K[64] = {
    0x428a2f98u,0x71374491u,0xb5c0fbcfu,0xe9b5dba5u,0x3956c25bu,0x59f111f1u,0x923f82a4u,0xab1c5ed5u,
    0xd807aa98u,0x12835b01u,0x243185beu,0x550c7dc3u,0x72be5d74u,0x80deb1feu,0x9bdc06a7u,0xc19bf174u,
    0xe49b69c1u,0xefbe4786u,0x0fc19dc6u,0x240ca1ccu,0x2de92c6fu,0x4a7484aau,0x5cb0a9dcu,0x76f988dau,
    0x983e5152u,0xa831c66du,0xb00327c8u,0xbf597fc7u,0xc6e00bf3u,0xd5a79147u,0x06ca6351u,0x14292967u,
    0x27b70a85u,0x2e1b2138u,0x4d2c6dfcu,0x53380d13u,0x650a7354u,0x766a0abbu,0x81c2c92eu,0x92722c85u,
    0xa2bfe8a1u,0xa81a664bu,0xc24b8b70u,0xc76c51a3u,0xd192e819u,0xd6990624u,0xf40e3585u,0x106aa070u,
    0x19a4c116u,0x1e376c08u,0x2748774cu,0x34b0bcb5u,0x391c0cb3u,0x4ed8aa4au,0x5b9cca4fu,0x682e6ff3u,
    0x748f82eeu,0x78a5636fu,0x84c87814u,0x8cc70208u,0x90befffau,0xa4506cebu,0xbef9a3f7u,0xc67178f2u};

static void init(ctx *h) {
    h->s[0]=0x6a09e667u;h->s[1]=0xbb67ae85u;h->s[2]=0x3c6ef372u;h->s[3]=0xa54ff53au;
    h->s[4]=0x510e527fu;h->s[5]=0x9b05688cu;h->s[6]=0x1f83d9abu;h->s[7]=0x5be0cd19u;
    h->n=0;h->c=0;
}

static void block(ctx *h, const uint8_t *p) {
    uint32_t w[64], a,b,c,d,e,f,g,hh,t1,t2; int i;
    for (i=0;i<16;i++) w[i]=(uint32_t)p[i*4]<<24|(uint32_t)p[i*4+1]<<16|(uint32_t)p[i*4+2]<<8|p[i*4+3];
    for (i=16;i<64;i++){uint32_t s0=ror(w[i-15],7)^ror(w[i-15],18)^(w[i-15]>>3);
        uint32_t s1=ror(w[i-2],17)^ror(w[i-2],19)^(w[i-2]>>10);w[i]=w[i-16]+s0+w[i-7]+s1;}
    a=h->s[0];b=h->s[1];c=h->s[2];d=h->s[3];e=h->s[4];f=h->s[5];g=h->s[6];hh=h->s[7];
    for (i=0;i<64;i++){uint32_t S1=ror(e,6)^ror(e,11)^ror(e,25);uint32_t ch=(e&f)^(~e&g);
        t1=hh+S1+ch+K[i]+w[i];uint32_t S0=ror(a,2)^ror(a,13)^ror(a,22);uint32_t mj=(a&b)^(a&c)^(b&c);
        t2=S0+mj;hh=g;g=f;f=e;e=d+t1;d=c;c=b;b=a;a=t1+t2;}
    h->s[0]+=a;h->s[1]+=b;h->s[2]+=c;h->s[3]+=d;h->s[4]+=e;h->s[5]+=f;h->s[6]+=g;h->s[7]+=hh;
    kuki_wipe(w, sizeof(w));
}

static void update(ctx *h, const uint8_t *p, size_t n) {
    h->n += n;
    while (n) {
        size_t k = 64 - h->c; if (k > n) k = n;
        memcpy(h->b + h->c, p, k); h->c += k; p += k; n -= k;
        if (h->c == 64) { block(h, h->b); h->c = 0; }
    }
}

static void final(ctx *h, uint8_t out[32]) {
    uint64_t bits = h->n * 8; uint8_t pad = 0x80; int i;
    update(h, &pad, 1);
    pad = 0;
    while (h->c != 56) update(h, &pad, 1);
    uint8_t len[8]; for (i=7;i>=0;i--){len[i]=(uint8_t)(bits&0xff);bits>>=8;}
    update(h, len, 8);
    for (i=0;i<8;i++){out[i*4]=(uint8_t)(h->s[i]>>24);out[i*4+1]=(uint8_t)(h->s[i]>>16);
        out[i*4+2]=(uint8_t)(h->s[i]>>8);out[i*4+3]=(uint8_t)h->s[i];}
}

void kuki_sha256(const uint8_t *data, size_t len, uint8_t out[32]) {
    ctx h; init(&h); update(&h, data, len); final(&h, out);
    kuki_wipe(&h, sizeof(h));
}

void kuki_hmac_sha256(const uint8_t *key, size_t key_len,
                      const uint8_t *msg, size_t msg_len, uint8_t out[32]) {
    uint8_t k[64], ipad[64], opad[64], inner[32]; int i;
    memset(k, 0, 64);
    if (key_len > 64) kuki_sha256(key, key_len, k); else memcpy(k, key, key_len);
    for (i=0;i<64;i++){ipad[i]=k[i]^0x36;opad[i]=k[i]^0x5c;}
    ctx h; init(&h); update(&h, ipad, 64); update(&h, msg, msg_len); final(&h, inner);
    init(&h); update(&h, opad, 64); update(&h, inner, 32); final(&h, out);
    kuki_wipe(k, sizeof(k)); kuki_wipe(ipad, sizeof(ipad)); kuki_wipe(opad, sizeof(opad));
    kuki_wipe(inner, sizeof(inner)); kuki_wipe(&h, sizeof(h));
}

void kuki_hkdf_sha256(const uint8_t *salt, size_t salt_len,
                      const uint8_t *ikm, size_t ikm_len,
                      const uint8_t *info, size_t info_len,
                      uint8_t *out, size_t out_len) {
    uint8_t prk[32], t[32], zero[32]; size_t done = 0; uint8_t ctr = 1; size_t tlen = 0;
    /* buf below holds T(i-1) | info | counter: refuse what would not fit,
       and more than RFC 5869's 255 blocks. */
    if (out == 0) return;
    if (info_len > 256 || out_len > 255 * 32) { kuki_wipe(out, out_len); return; }
    if (salt == 0 || salt_len == 0) { memset(zero, 0, 32); salt = zero; salt_len = 32; }
    kuki_hmac_sha256(salt, salt_len, ikm, ikm_len, prk);
    while (done < out_len) {
        uint8_t buf[32 + 256 + 1]; size_t off = 0;
        if (tlen) { memcpy(buf, t, tlen); off = tlen; }
        if (info_len) { memcpy(buf + off, info, info_len); off += info_len; }
        buf[off++] = ctr;
        kuki_hmac_sha256(prk, 32, buf, off, t); tlen = 32;
        size_t k = out_len - done; if (k > 32) k = 32;
        memcpy(out + done, t, k); done += k; ctr++;
        kuki_wipe(buf, off);
    }
    kuki_wipe(prk, sizeof(prk)); kuki_wipe(t, sizeof(t));
}
