/* Recovers the hymn pack key in native code (D-196): the masked bytes sit
   in .rodata, the mask is HKDF-SHA256 of the signing certificate's digest,
   and key = masked XOR mask. Keeping this off the JVM heap raises the cost
   of lifting the key; it is obfuscation, not a secret (docs/DATA.md). The
   masked bytes are written by the build into kuki_masked.h. */
#include <jni.h>
#include "kuki_sha256.h"
#include "kuki_masked.h"

/* salt = info = "kuki-labu-pack-key/v2": the same derivation as PackKeyMask
   and the Gradle build. Split so the literal is not one plain string. */
__attribute__((visibility("hidden")))
static const char INFO[] = {
    'k','u','k','i','-','l','a','b','u','-','p','a','c','k','-','k','e','y','/','v','2','\0'};

__attribute__((noinline, visibility("hidden")))
static void recover(const uint8_t *cert, size_t cert_len, uint8_t out[32]) {
    uint8_t mask[32];
    size_t info_len = sizeof(INFO) - 1;
    kuki_hkdf_sha256((const uint8_t *)INFO, info_len, cert, cert_len,
                     (const uint8_t *)INFO, info_len, mask, 32);
    /* volatile stops -O2 folding the XOR against the constant table. */
    for (size_t i = 0; i < 32; i++) {
        volatile uint8_t m = KUKI_MASKED[i];
        out[i] = (uint8_t)(m ^ mask[i]);
    }
    kuki_wipe(mask, sizeof(mask));
}

/* Returns null (Kotlin then throws) unless cert is a 32-byte digest. */
static jbyteArray key_from_cert(JNIEnv *env, jclass clazz, jbyteArray cert) {
    (void)clazz;
    if (cert == NULL || (*env)->GetArrayLength(env, cert) != 32) return NULL;
    uint8_t c[32], key[32];
    (*env)->GetByteArrayRegion(env, cert, 0, 32, (jbyte *)c);
    if ((*env)->ExceptionCheck(env)) return NULL;
    recover(c, sizeof(c), key);
    kuki_wipe(c, sizeof(c));
    jbyteArray out = (*env)->NewByteArray(env, 32);
    if (out != NULL) (*env)->SetByteArrayRegion(env, out, 0, 32, (const jbyte *)key);
    kuki_wipe(key, sizeof(key));
    return out;
}

static const JNINativeMethod METHODS[] = {
    { "keyFromCert", "([B)[B", (void *)key_from_cert },
};

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    (void)reserved;
    JNIEnv *env;
    if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    jclass clazz = (*env)->FindClass(env, "com/kukilabu/data/pack/NativePackKey");
    if (clazz == NULL) return JNI_ERR;
    if ((*env)->RegisterNatives(env, clazz, METHODS,
            (jint)(sizeof(METHODS) / sizeof(METHODS[0]))) != JNI_OK) return JNI_ERR;
    return JNI_VERSION_1_6;
}
