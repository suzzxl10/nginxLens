package com.suzzxl.nginxlens.request.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;

@Component
public class RequestIpArea {
    private static final Logger LOG = LoggerFactory.getLogger(RequestIpArea.class);
    private static final int HEADER_BYTES = 256;
    private static final int VECTOR_ENTRY_BYTES = 8;
    private static final int DATA_START = HEADER_BYTES + 256 * 256 * VECTOR_ENTRY_BYTES;
    private static final int MAX_DATABASE_BYTES = 128 * 1024 * 1024;

    private final ByteBuffer ipv4;
    private final ByteBuffer ipv6;

    public RequestIpArea(@Value("${nginxlens.ip-xdb-dir:${NGINXLENS_IP_XDB_DIR:}}") String directory) {
        ipv4 = open(directory, 4);
        ipv6 = open(directory, 6);
    }

    private static ByteBuffer open(String directory, int version) {
        String name = "ip2region_v" + version + ".xdb";
        // shortcut: 读取 128 MiB 内的官方向量索引 XDB v3，数据超过该大小时改为分段读取。
        try (var input = directory.isBlank()
                ? RequestIpArea.class.getResourceAsStream("/nginxlens/geo/" + name)
                : Files.newInputStream(Path.of(directory, name))) {
            if (input == null) {
                LOG.warn("请求明细内置地域库 {} 缺失", name);
                return null;
            }
            byte[] bytes = input.readNBytes(MAX_DATABASE_BYTES + 1);
            if (bytes.length > DATA_START && bytes.length <= MAX_DATABASE_BYTES) {
                ByteBuffer data = ByteBuffer.wrap(bytes)
                        .asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
                if (data.getShort(0) == 3 && data.getShort(2) == 1
                        && data.getShort(16) == version && data.getShort(18) == 4) return data;
            }
            LOG.warn("请求明细地域库 {} 格式不受支持", name);
        } catch (NoSuchFileException ex) {
            return null;
        } catch (IOException ex) {
            LOG.warn("请求明细地域库 {} 无法读取", name);
        }
        return null;
    }

    String lookup(byte[] address) {
        ByteBuffer data = address.length == 4 ? ipv4 : ipv6;
        if (data == null) return null;
        int vector = (Byte.toUnsignedInt(address[0]) * 256 + Byte.toUnsignedInt(address[1]))
                * VECTOR_ENTRY_BYTES + HEADER_BYTES;
        int first = data.getInt(vector);
        int last = data.getInt(vector + 4);
        int entrySize = address.length * 2 + 6;
        if (first < DATA_START || last < first || last > data.limit() - entrySize
                || (last - first) % entrySize != 0) return null;

        int low = 0;
        int high = (last - first) / entrySize;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int position = first + mid * entrySize;
            if (compare(address, data, position) < 0) {
                high = mid - 1;
            } else if (compare(address, data, position + address.length) > 0) {
                low = mid + 1;
            } else {
                int value = position + address.length * 2;
                int length = Short.toUnsignedInt(data.getShort(value));
                int offset = data.getInt(value + 2);
                if (length == 0 || offset < DATA_START || offset > data.limit() - length) return null;
                return format(StandardCharsets.UTF_8.decode(data.slice(offset, length)).toString().split("\\|", 4));
            }
        }
        return null;
    }

    private static int compare(byte[] address, ByteBuffer data, int offset) {
        // IPv4 段地址按小端存放，IPv6 段地址与网络字节序一致。
        for (int i = 0; i < address.length; i++) {
            int index = address.length == 4 ? 3 - i : i;
            int order = Byte.compareUnsigned(address[i], data.get(offset + index));
            if (order != 0) return order;
        }
        return 0;
    }

    static String format(String... fields) {
        if ("Reserved".equalsIgnoreCase(fields[0].strip())) return null;
        var area = new ArrayList<String>(3);
        for (int i = 0; i < Math.min(fields.length, 3); i++) {
            String part = fields[i].strip();
            if (!part.isEmpty() && !"0".equals(part) && !"未知".equals(part) && !"unknown".equalsIgnoreCase(part)
                    && !area.contains(part)) area.add(part);
        }
        return area.isEmpty() ? null : String.join(" / ", area);
    }
}
