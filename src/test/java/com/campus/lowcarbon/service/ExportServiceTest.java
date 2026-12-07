package com.campus.lowcarbon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/** 导出四张表：行数、表头、BOM 与中文内容都要能被 Excel 正确识别。 */
class ExportServiceTest {

    @Test
    @DisplayName("一次导出四个文件，行数与库内数据一致")
    void exportAllWritesFourFiles(@TempDir Path directory) throws IOException {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("export_owner");
        User buyer = context.newStudent("export_buyer");
        Item item = context.newItem(owner, "导出用教材,含逗号", "12.50");
        context.newItem(owner, "导出用耳机", "30.00");
        context.itemService().favorite(buyer.getId(), item.getId());
        context.messageService().send(buyer.getId(), item.getId(), "请问还在吗");
        context.exchangeService().request(buyer.getId(), item.getId(), "想要");

        Path target = directory.resolve("exports");
        List<Path> files = context.exportService().exportAll(target);
        assertEquals(4, files.size());
        for (Path file : files) {
            assertTrue(Files.exists(file), "缺少文件：" + file);
            byte[] bytes = Files.readAllBytes(file);
            assertTrue(bytes.length > 3);
            assertEquals((byte) 0xEF, bytes[0], "CSV 必须带 UTF-8 BOM");
        }

        String items = read(files.get(0));
        assertTrue(items.startsWith("\uFEFF物品编号,标题,分类编号"));
        assertTrue(items.contains("导出用教材,含逗号") || items.contains("\"导出用教材,含逗号\""));
        assertEquals(context.daoFactory().itemDao().findAll().size(), dataRows(items));

        String exchanges = read(files.get(1));
        assertTrue(exchanges.contains("流转编号,物品编号,申请人编号"));
        assertEquals(1, dataRows(exchanges));

        String users = read(files.get(2));
        assertTrue(users.contains("用户编号,用户名,角色"));
        assertTrue(!users.contains("pbkdf2"), "导出不得包含口令散列");
        assertEquals(context.userService().count(), dataRows(users));

        String summary = read(files.get(3));
        assertTrue(summary.contains("指标,数值"));
        assertTrue(summary.contains("用户总数"));
        assertTrue(summary.contains("流转总数"));
    }

    @Test
    @DisplayName("导出到不存在的多级目录会自动创建")
    void exportCreatesParentDirectories(@TempDir Path directory) throws IOException {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("deep_owner");
        context.newItem(owner, "深目录物品", "1.00");
        Path target = directory.resolve("a").resolve("b").resolve("c");
        List<Path> files = context.exportService().exportAll(target);
        assertEquals(4, files.size());
        assertTrue(Files.isDirectory(target));
    }

    @Test
    @DisplayName("空库也能导出，只有表头不报错")
    void exportEmptyDatabase(@TempDir Path directory) throws IOException {
        TestContext context = new TestContext(directory);
        List<Path> files = context.exportService().exportAll(directory.resolve("empty"));
        assertEquals(4, files.size());
        assertEquals(0, dataRows(read(files.get(0))));
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    /** 数据行数 = 总行数 - 表头（忽略结尾空行）。 */
    private static int dataRows(String csv) {
        String body = csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
        String[] lines = body.split("\r\n");
        int count = 0;
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].trim().isEmpty()) {
                count++;
            }
        }
        return count;
    }
}
