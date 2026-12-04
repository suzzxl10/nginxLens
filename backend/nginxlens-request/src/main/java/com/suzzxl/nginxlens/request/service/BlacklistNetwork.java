package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import java.net.InetAddress;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

public record BlacklistNetwork(String cidr, byte[] first, byte[] last) {
    public static BlacklistNetwork parse(String cidr) {
        try {
            String[] parts = cidr.split("/", -1);
            if (parts.length != 2 || !parts[0].matches("[0-9A-Fa-f:.]+") ||
                    (!parts[0].contains(":") && !parts[0].matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))) throw new IllegalArgumentException();
            byte[] first = InetAddress.getByName(parts[0]).getAddress();
            int prefix = Integer.parseInt(parts[1]);
            if (prefix < 0 || prefix > first.length * 8) throw new IllegalArgumentException();
            byte[] last = first.clone();
            for (int i = 0; i < first.length; i++) {
                int bits = Math.max(0, Math.min(8, prefix - i * 8));
                int mask = (0xff << (8 - bits)) & 0xff;
                first[i] = (byte) (first[i] & mask);
                last[i] = (byte) (first[i] | (~mask & 0xff));
            }
            return new BlacklistNetwork(cidr, first, last);
        } catch (Exception ex) {
            throw exception(new ErrorCode(1012001026, "黑名单地址段格式无效"));
        }
    }

    public boolean contains(String address) {
        try {
            byte[] candidate = InetAddress.getByName(address).getAddress();
            return candidate.length == first.length && java.util.Arrays.compareUnsigned(candidate, first) >= 0
                    && java.util.Arrays.compareUnsigned(candidate, last) <= 0;
        } catch (Exception ex) { return false; }
    }
}
