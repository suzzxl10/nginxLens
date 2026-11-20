package com.suzzxl.nginxlens.analytics.service;

import java.util.Base64;

/** HLL p=10：仅保存寄存器，不保存单条访客标识。 */
public final class DistinctSketch {
    public static final int REGISTERS = 1024;
    private DistinctSketch() {}

    public static byte[] decode(String value) {
        if (value == null) return null;
        if (value.length() != 1368) throw new IllegalArgumentException("去重摘要长度无效");
        byte[] registers;
        try { registers = Base64.getDecoder().decode(value); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("去重摘要编码无效"); }
        if (registers.length != REGISTERS) throw new IllegalArgumentException("去重摘要长度无效");
        if (!Base64.getEncoder().encodeToString(registers).equals(value)) throw new IllegalArgumentException("去重摘要编码不规范");
        for (byte register : registers) {
            if (register < 0 || register > 55) throw new IllegalArgumentException("去重摘要寄存器无效");
        }
        return registers;
    }

    public static byte[] merge(byte[] left, byte[] right) {
        if (left == null && right == null) return null;
        byte[] result = new byte[REGISTERS];
        mergeInto(result, left);
        mergeInto(result, right);
        return result;
    }

    static void mergeInto(byte[] result, byte[] registers) {
        if (registers == null) return;
        if (registers.length != REGISTERS) throw new IllegalArgumentException("去重摘要长度无效");
        for (int i = 0; i < REGISTERS; i++) {
            result[i] = (byte) Math.max(result[i], registers[i]);
        }
    }

    public static long estimate(byte[] registers) {
        if (registers == null) return 0;
        double sum = 0;
        int zeros = 0;
        for (byte register : registers) {
            sum += Math.scalb(1.0, -register);
            if (register == 0) zeros++;
        }
        double estimate = (0.7213 / (1 + 1.079 / REGISTERS)) * REGISTERS * REGISTERS / sum;
        if (estimate <= 2.5 * REGISTERS && zeros > 0) estimate = REGISTERS * Math.log((double) REGISTERS / zeros);
        return Math.max(0, Math.round(estimate));
    }
}
