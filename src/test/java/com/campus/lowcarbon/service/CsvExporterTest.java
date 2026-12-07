package com.campus.lowcarbon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** CSV 生成是纯函数，不碰数据库：转义、BOM、行尾都要固定下来。 */
class CsvExporterTest {

    @Test
    @DisplayName("普通字段不加引号")
    void escapePlain() {
        assertEquals("教材书籍", CsvExporter.escape("教材书籍"));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    @DisplayName("含逗号、引号、换行的字段加引号并把引号双写")
    void escapeSpecial() {
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"));
        assertEquals("\"他说\"\"好\"\"\"", CsvExporter.escape("他说\"好\""));
        assertEquals("\"第一行\n第二行\"", CsvExporter.escape("第一行\n第二行"));
        assertEquals("\"制表\r符\"", CsvExporter.escape("制表\r符"));
    }

    @Test
    @DisplayName("表头 + 数据行，行尾统一 CRLF")
    void renderJoinsRows() {
        List<List<String>> rows = Arrays.asList(
                Arrays.asList("1", "《数据结构》", "25"),
                Arrays.asList("2", "a,b", "0"));
        String csv = CsvExporter.render(Arrays.asList("编号", "标题", "价格"), rows);
        assertEquals("编号,标题,价格\r\n1,《数据结构》,25\r\n2,\"a,b\",0\r\n", csv);
    }

    @Test
    @DisplayName("空数据只有表头")
    void renderHeaderOnly() {
        String csv = CsvExporter.render(Arrays.asList("编号", "标题"), Arrays.<List<String>>asList());
        assertEquals("编号,标题\r\n", csv);
    }

    @Test
    @DisplayName("写文件时带 UTF-8 BOM，Excel 打开不乱码")
    void writeWithBom(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("nested").resolve("items.csv");
        long bytes = CsvExporter.write(file, "编号,标题\r\n1,教材\r\n");
        assertTrue(bytes > 0);
        assertTrue(Files.exists(file));
        byte[] content = Files.readAllBytes(file);
        assertEquals((byte) 0xEF, content[0]);
        assertEquals((byte) 0xBB, content[1]);
        assertEquals((byte) 0xBF, content[2]);
        String text = new String(content, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("\uFEFF编号,标题"));
        assertEquals("编号,标题\r\n1,教材\r\n", text.substring(1));
    }
}
