import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Sealed hymn packs and signed data-update manifests (see docs/DATA.md).
 * One file, the JDK only: run it with {@code java tool/PackSeal.java <command>}.
 *
 * <pre>
 * keygen-pack                       print a new 32-byte pack key (base64)
 * keygen-signing PRIVATE PUBLIC     write a new P-256 key pair (base64 PKCS#8 / X.509)
 * seal  --key-env VAR --key-id ID --data-version N --content-hash HEX --pack-mode MODE IN.json OUT.klp
 * open  --key-env VAR IN.klp OUT.json      decrypt; print the header
 * header IN.klp                            print the header (no key needed)
 * sign  --key-env VAR FILE SIG             SHA256withECDSA signature of FILE, base64, into SIG
 * verify --public PUBLIC FILE SIG          exit 0 when SIG is a valid signature of FILE
 * </pre>
 *
 * A sealed pack (format 2) is: the ASCII magic "KLP2"; a big-endian
 * uint16 header length; the header, compact JSON
 * {"format":2,"keyId":…,"dataVersion":…,"contentHash":…,"packMode":…};
 * a 12-byte random nonce; then AES-256-GCM (128-bit tag) of the gzipped
 * pack JSON, with everything before the nonce as additional data, so the
 * header cannot be changed without the key. Keys are read from
 * environment variables, never from the command line.
 * The app reads the same layout in data/pack/PackCipher.kt.
 */
public final class PackSeal {
    static final byte[] MAGIC = "KLP2".getBytes(StandardCharsets.US_ASCII);
    static final int NONCE_BYTES = 12;
    static final int TAG_BITS = 128;
    static final int MAX_HEADER = 4096;
    static final Pattern KEY_ID = Pattern.compile("[a-z0-9][a-z0-9-]{0,31}");
    static final Pattern HEX64 = Pattern.compile("[0-9a-f]{64}");
    static final Pattern MODE = Pattern.compile("release|dev");

    public static void main(String[] args) throws Exception {
        if (args.length == 0) usage();
        try {
            switch (args[0]) {
                case "keygen-pack" -> keygenPack();
                case "keygen-signing" -> keygenSigning(args);
                case "seal" -> seal(args);
                case "open" -> open(args);
                case "header" -> header(args);
                case "sign" -> sign(args);
                case "verify" -> verify(args);
                default -> usage();
            }
        } catch (IllegalArgumentException | GeneralSecurityException | IOException e) {
            System.err.println("PackSeal: " + e.getMessage());
            System.exit(1);
        }
    }

    static void usage() {
        System.err.println("usage: java tool/PackSeal.java keygen-pack | keygen-signing PRIVATE PUBLIC | "
                + "seal --key-env VAR --key-id ID --data-version N --content-hash HEX --pack-mode MODE IN OUT | "
                + "open --key-env VAR IN OUT | header IN | sign --key-env VAR FILE SIG | verify --public PUBLIC FILE SIG");
        System.exit(2);
    }

    /** --name value options, then positionals. */
    static String opt(String[] args, String name) {
        for (int i = 1; i < args.length - 1; i++) if (args[i].equals(name)) return args[i + 1];
        throw new IllegalArgumentException("missing " + name);
    }

    static String[] positionals(String[] args, int count) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            if (args[i].startsWith("--")) { i++; continue; }
            out.add(args[i]);
        }
        if (out.size() != count) throw new IllegalArgumentException("expected " + count + " file arguments, got " + out.size());
        return out.toArray(new String[0]);
    }

    static byte[] envBase64(String var) {
        String value = System.getenv(var);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("environment variable " + var + " is not set");
        return Base64.getDecoder().decode(value.replaceAll("\\s", ""));
    }

    static void keygenPack() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        System.out.println(Base64.getEncoder().encodeToString(key));
    }

    static void keygenSigning(String[] args) throws Exception {
        String[] files = positionals(args, 2);
        KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
        gen.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pair = gen.generateKeyPair();
        Files.writeString(Path.of(files[0]), Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()) + "\n");
        Files.writeString(Path.of(files[1]), Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()) + "\n");
    }

    static SecretKeySpec packKey(byte[] raw) {
        if (raw.length != 32) throw new IllegalArgumentException("a pack key is 32 bytes, got " + raw.length);
        return new SecretKeySpec(raw, "AES");
    }

    static String headerJson(String keyId, int dataVersion, String contentHash, String packMode) {
        if (!KEY_ID.matcher(keyId).matches()) throw new IllegalArgumentException("bad key id " + keyId);
        if (dataVersion < 1) throw new IllegalArgumentException("dataVersion must be at least 1");
        if (!HEX64.matcher(contentHash).matches()) throw new IllegalArgumentException("contentHash must be 64 lowercase hex digits");
        if (!MODE.matcher(packMode).matches()) throw new IllegalArgumentException("packMode must be release or dev");
        return "{\"format\":2,\"keyId\":\"" + keyId + "\",\"dataVersion\":" + dataVersion
                + ",\"contentHash\":\"" + contentHash + "\",\"packMode\":\"" + packMode + "\"}";
    }

    static void seal(String[] args) throws Exception {
        String[] files = positionals(args, 2);
        byte[] header = headerJson(opt(args, "--key-id"), Integer.parseInt(opt(args, "--data-version")),
                opt(args, "--content-hash"), opt(args, "--pack-mode")).getBytes(StandardCharsets.UTF_8);
        byte[] json = Files.readAllBytes(Path.of(files[0]));
        ByteArrayOutputStream gz = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(gz)) { out.write(json); }
        byte[] prefix = new byte[MAGIC.length + 2 + header.length];
        System.arraycopy(MAGIC, 0, prefix, 0, MAGIC.length);
        prefix[4] = (byte) (header.length >>> 8);
        prefix[5] = (byte) header.length;
        System.arraycopy(header, 0, prefix, 6, header.length);
        byte[] nonce = new byte[NONCE_BYTES];
        new SecureRandom().nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, packKey(envBase64(opt(args, "--key-env"))), new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(prefix);
        byte[] sealed = cipher.doFinal(gz.toByteArray());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(prefix);
        out.write(nonce);
        out.write(sealed);
        Files.write(Path.of(files[1]), out.toByteArray());
    }

    /** The prefix (magic + length + header) of a sealed pack; throws on a malformed one. */
    static byte[] prefixOf(byte[] klp) {
        if (klp.length < 6 || !Arrays.equals(Arrays.copyOf(klp, 4), MAGIC)) throw new IllegalArgumentException("not a format 2 hymn pack");
        int len = ((klp[4] & 0xff) << 8) | (klp[5] & 0xff);
        if (len < 2 || len > MAX_HEADER || klp.length < 6 + len + NONCE_BYTES + TAG_BITS / 8) {
            throw new IllegalArgumentException("truncated or malformed hymn pack");
        }
        return Arrays.copyOf(klp, 6 + len);
    }

    static void header(String[] args) throws Exception {
        byte[] prefix = prefixOf(Files.readAllBytes(Path.of(positionals(args, 1)[0])));
        System.out.println(new String(prefix, 6, prefix.length - 6, StandardCharsets.UTF_8));
    }

    static void open(String[] args) throws Exception {
        String[] files = positionals(args, 2);
        byte[] klp = Files.readAllBytes(Path.of(files[0]));
        byte[] prefix = prefixOf(klp);
        byte[] nonce = Arrays.copyOfRange(klp, prefix.length, prefix.length + NONCE_BYTES);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, packKey(envBase64(opt(args, "--key-env"))), new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(prefix);
        byte[] gz = cipher.doFinal(klp, prefix.length + NONCE_BYTES, klp.length - prefix.length - NONCE_BYTES);
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(gz))) {
            Files.write(Path.of(files[1]), in.readAllBytes());
        }
        System.out.println(new String(prefix, 6, prefix.length - 6, StandardCharsets.UTF_8));
    }

    static void sign(String[] args) throws Exception {
        String[] files = positionals(args, 2);
        PrivateKey key = KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(envBase64(opt(args, "--key-env"))));
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initSign(key);
        s.update(Files.readAllBytes(Path.of(files[0])));
        Files.writeString(Path.of(files[1]), Base64.getEncoder().encodeToString(s.sign()) + "\n");
    }

    static void verify(String[] args) throws Exception {
        String[] files = positionals(args, 2);
        String pub = Files.readString(Path.of(opt(args, "--public"))).replaceAll("\\s", "");
        PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(pub)));
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initVerify(key);
        s.update(Files.readAllBytes(Path.of(files[0])));
        byte[] sig = Base64.getDecoder().decode(Files.readString(Path.of(files[1])).replaceAll("\\s", ""));
        if (!s.verify(sig)) throw new GeneralSecurityException("signature does not match " + files[0]);
        System.out.println("PackSeal: signature OK");
    }
}
