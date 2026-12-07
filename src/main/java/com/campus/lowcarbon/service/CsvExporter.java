package com.campus.lowcarbon.service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * CSV 导出器（迭代四新增）：只做"表格 → 文本 → 文件"，不碰业务数据。
 * <p>
 * 三个容易被忽略的细节，这里一次处理好：
 * </p>
 * <ul>
 *   <li><b>BOM</b>：Excel 打开 UTF-8 CSV 时中文会乱码，写入前加 {@code \uFEFF}；</li>
 *   <li><b>转义</b>：字段含逗号、引号、换行时用双引号包裹，内部引号双写；</li>
 *   <li><b>换行</b>：统一 CRLF，避免不同编辑器显示成一行。</li>
 * </ul>
 */
public final class CsvExporter {

    /** UTF-8 BOM，让 Excel 正确识别编码。 */
    public static final String BOM = "\uFEFF";

    private static final String LINE_SEPARATOR = "\r\n";

    private CsvExporter() {
    }

    /** 单字段转义。 */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needQuote = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        if (!needQuote) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    /** 表头 + 数据行 → 完整 CSV 文本（不含 BOM）。 */
    public static String render(List<String> header, List<List<String>> rows) {
        StringBuilder builder = new StringBuilder();
        appendRow(builder, header);
        if (rows != null) {
            for (List<String> row : rows) {
                appendRow(builder, row);
            }
        }
        return builder.toString();
    }

    private static void appendRow(StringBuilder builder, List<String> cells) {
        if (cells == null) {
            builder.append(LINE_SEPARATOR);
            return;
        }
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(escape(cells.get(i)));
        }
        builder.append(LINE_SEPARATOR);
    }

    /** 写到文件（自动创建父目录、写入 BOM），返回写入的字节数。 */
    public static long write(Path file, String content) throws IOException {
        if (file == null) {
            throw new IOException("导出文件路径不能为空");
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        byte[] body = (BOM + (content == null ? "" : content)).getBytes(StandardCharsets.UTF_8);
        try (OutputStream out = Files.newOutputStream(file)) {
            out.write(body);
        }
        return body.length;
    }
}
