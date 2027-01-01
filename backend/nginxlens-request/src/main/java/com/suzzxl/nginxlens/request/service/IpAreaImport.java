package com.suzzxl.nginxlens.request.service;

import cn.idev.excel.FastExcelFactory;
import cn.idev.excel.read.listener.PageReadListener;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** 事务外仅读一次工作簿，压缩暂存已校验字段。每次只展开一页，不落盘。 */
public final class IpAreaImport {
    private final List<byte[]> pages = new ArrayList<>();
    private int size;

    private IpAreaImport() {}

    public static IpAreaImport read(InputStream input) {
        var result = new IpAreaImport();
        Set<String> seen = new HashSet<>();
        var listener = new PageReadListener<Map<Integer, String>>(rows -> {
            var batch = parsePage(rows, seen);
            if (!batch.isEmpty()) result.pages.add(encode(batch));
        }, 500);
        FastExcelFactory.read(input, listener).autoCloseStream(false).headRowNumber(1).sheet().doRead();
        result.size = seen.size();
        return result;
    }

    private static byte[] encode(List<IpAreaRuleDO> rows) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeInt(rows.size());
            for (var row : rows) {
                out.writeUTF(row.getIp());
                out.writeUTF(row.getCountry());
                out.writeUTF(row.getArea());
                out.writeByte(row.getIsNormal() == null ? -1 : row.getIsNormal());
                out.writeUTF(row.getReason());
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    int writeTo(Consumer<List<IpAreaRuleDO>> writer) {
        for (byte[] page : pages) {
            try (var in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(page)))) {
                int count = in.readInt();
                var batch = new ArrayList<IpAreaRuleDO>(count);
                for (int i = 0; i < count; i++) {
                    var row = new IpAreaRuleDO();
                    row.setIp(in.readUTF());
                    row.setCountry(in.readUTF());
                    row.setArea(in.readUTF());
                    int status = in.readByte();
                    row.setIsNormal(status < 0 ? null : status);
                    row.setReason(in.readUTF());
                    batch.add(row);
                }
                writer.accept(batch);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return size;
    }

    private static List<IpAreaRuleDO> parsePage(List<Map<Integer, String>> rows, Set<String> seen) {
        var batch = new ArrayList<IpAreaRuleDO>(rows.size());
        for (var row : rows) {
            String ip = RequestDetailServiceImpl.normalizeIp(java.util.Objects.toString(row.get(0), "").trim());
            String country = java.util.Objects.toString(row.get(1), "").trim();
            String area = java.util.Objects.toString(row.get(2), "").trim();
            String status = java.util.Objects.toString(row.get(3), "").trim();
            String reason = java.util.Objects.toString(row.get(4), "").trim();
            if (!seen.add(ip) || country.length() > 80 || area.length() > 256 || reason.length() > 500
                    || !country.isEmpty() && !country.matches("^[\\p{L}][\\p{L}\\p{M}\\p{N} .()·'_-]{0,79}$")
                    || !List.of("", "正常", "异常", "一般", "未标记").contains(status)) {
                throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                        new com.suzzxl.framework.common.exception.ErrorCode(1012001010, "Excel 数据无效或 IP 重复"));
            }
            Integer normal = switch (status) {
                case "正常" -> 1;
                case "异常" -> 0;
                case "一般" -> 2;
                default -> null;
            };
            var rule = new IpAreaRuleDO();
            rule.setIp(ip);
            rule.setCountry(country);
            rule.setArea(area);
            rule.setIsNormal(normal);
            rule.setReason(reason);
            batch.add(rule);
        }
        batch.sort(java.util.Comparator.comparing(IpAreaRuleDO::getIp));
        return batch;
    }
}
