package dev.insoweb.els.internal;

import java.security.SecureRandom;

/** Generates session identifiers compatible with the Go and C# SDKs ({@code "els-<32-hex>"}). */
public final class SessionIdFactory {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String PREFIX = "els-";
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private SessionIdFactory() {
    }

    public static String newSessionId() {
        byte[] bytes = new byte[16];
        RNG.nextBytes(bytes);
        char[] out = new char[PREFIX.length() + bytes.length * 2];
        PREFIX.getChars(0, PREFIX.length(), out, 0);
        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 0xff;
            out[PREFIX.length() + i * 2] = HEX[b >>> 4];
            out[PREFIX.length() + i * 2 + 1] = HEX[b & 0xf];
        }
        return new String(out);
    }
}
