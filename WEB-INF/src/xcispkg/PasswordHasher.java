package xcispkg;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.security.SecureRandom;
import java.util.Base64;

public class PasswordHasher {

    private static final int SALT_LEN = 16;
    private static final int HASH_LEN = 32;
    private static final int ITERATIONS = 3;
    private static final int MEMORY_KB = 65536; // 64 MB
    private static final int PARALLELISM = 1;

    public static String hash(char[] password) {
        byte[] salt = new byte[SALT_LEN];
        new SecureRandom().nextBytes(salt);

        byte[] hash = rawHash(password, salt);

        // store as: argon2id$iterations$memory$parallelism$saltB64$hashB64
        return String.format("argon2id$%d$%d$%d$%s$%s",
                ITERATIONS, MEMORY_KB, PARALLELISM,
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash));
    }

    public static boolean verify(String stored, char[] password) {
        String[] parts = stored.split("\\$");
        int iterations = Integer.parseInt(parts[1]);
        int memoryKb = Integer.parseInt(parts[2]);
        int parallelism = Integer.parseInt(parts[3]);
        byte[] salt = Base64.getDecoder().decode(parts[4]);
        byte[] expected = Base64.getDecoder().decode(parts[5]);

        byte[] actual = rawHash(password, salt, iterations, memoryKb, parallelism);
        return constantTimeEquals(expected, actual);
    }

    private static byte[] rawHash(char[] password, byte[] salt) {
        return rawHash(password, salt, ITERATIONS, MEMORY_KB, PARALLELISM);
    }

    private static byte[] rawHash(char[] password, byte[] salt, int iterations, int memoryKb, int parallelism) {
        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(iterations)
                .withMemoryAsKB(memoryKb)
                .withParallelism(parallelism)
                .withSalt(salt)
                .build();

        Argon2BytesGenerator gen = new Argon2BytesGenerator();
        gen.init(params);

        byte[] out = new byte[HASH_LEN];
        byte[] passwordBytes = new String(password).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        gen.generateBytes(passwordBytes, out);
        java.util.Arrays.fill(passwordBytes, (byte) 0);
        return out;
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a.length != b.length) return false;
        int result = 0;
        for (int i = 0; i < a.length; i++) result |= a[i] ^ b[i];
        return result == 0;
    }
}