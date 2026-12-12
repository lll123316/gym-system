package com.gym.util;

import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * 密码工具类
 * 提供加盐哈希存储与校验，并兼容历史明文密码。
 *
 * 存储格式：salt$hash（hash 为 salt + 密码 的 SHA-256 十六进制）。
 * 校验逻辑：
 *  1. 若存储值含 "$" 分隔符，按加盐哈希校验；
 *  2. 否则按明文比对（历史数据兼容），比对通过后建议尽快重置密码。
 */
public final class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /**
     * 生成加盐哈希，返回 "salt$hash"
     */
    public static String hash(String rawPassword) {
        if (rawPassword == null) rawPassword = "";
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = toHex(salt);
        String hash = sha256Hex(saltHex + rawPassword);
        return saltHex + "$" + hash;
    }

    /**
     * 校验密码是否匹配。兼容明文与加盐哈希两种存储格式。
     */
    public static boolean verify(String rawPassword, String stored) {
        if (rawPassword == null) rawPassword = "";
        if (stored == null) stored = "";
        int sep = stored.indexOf('$');
        if (sep > 0) {
            // 加盐哈希格式
            String salt = stored.substring(0, sep);
            String hash = stored.substring(sep + 1);
            String calc = sha256Hex(salt + rawPassword);
            return constantTimeEquals(calc, hash);
        }
        // 历史明文密码，直接比对
        return stored.equals(rawPassword);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes("UTF-8"));
            return toHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 不可用", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
