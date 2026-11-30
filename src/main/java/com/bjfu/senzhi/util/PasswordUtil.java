package com.bjfu.senzhi.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 密码摘要工具：SHA-256(明文 + 固定盐 senzhi2026)。
 *
 * <p>为什么用 SHA-256+固定盐而不是 BCrypt：初始化脚本里的演示口令哈希是按本算法生成的，
 * 全组必须一致（见 问题汇总 D1：基线文档里 BCrypt 与 SHA-256 打架，已裁定以 SHA-256 为准）。
 * 生产环境应改用 BCrypt/Argon2，本课程设计不要求。</p>
 */
public final class PasswordUtil {

    /** 固定盐，全组统一，不得改动（改了所有演示账号都登录不上） */
    public static final String SALT = "senzhi2026";

    private PasswordUtil() {
    }

    /** 生成摘要：SHA-256(raw + SALT) 的小写十六进制串（64 位） */
    public static String encode(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("明文密码不能为 null");
        }
        return sha256Hex(raw + SALT);
    }

    /** 校验明文与库中摘要是否匹配（常量时间比较，避免时序侧信道） */
    public static boolean matches(String raw, String storedHash) {
        if (raw == null || storedHash == null) {
            return false;
        }
        String actual = encode(raw);
        return MessageDigest.isEqual(
                actual.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JVM 不支持 SHA-256", e);
        }
    }
}
