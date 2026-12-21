/* Minimal SHA-256, HMAC and HKDF (RFC 6234 / RFC 5869), pure C, no OpenSSL.
   The pack-key layer recombines the key in native code (D-196). */
#ifndef KUKI_SHA256_H
#define KUKI_SHA256_H
#include <stddef.h>
#include <stdint.h>

#define KUKI_SHA256_LEN 32

void kuki_sha256(const uint8_t *data, size_t len, uint8_t out[KUKI_SHA256_LEN]);
void kuki_hmac_sha256(const uint8_t *key, size_t key_len,
                      const uint8_t *msg, size_t msg_len,
                      uint8_t out[KUKI_SHA256_LEN]);
/* Zeroes n bytes through a volatile pointer, so the compiler keeps it. */
void kuki_wipe(void *p, size_t n);
/* HKDF-SHA256 (extract+expand); info_len <= 256 and out_len <= 255*32, else out is zeroed. */
void kuki_hkdf_sha256(const uint8_t *salt, size_t salt_len,
                      const uint8_t *ikm, size_t ikm_len,
                      const uint8_t *info, size_t info_len,
                      uint8_t *out, size_t out_len);
#endif
