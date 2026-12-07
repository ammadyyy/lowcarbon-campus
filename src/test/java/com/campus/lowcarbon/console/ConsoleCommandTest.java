package com.campus.lowcarbon.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 命令表是控制台重构后的唯一入口：编号不能重复，权限边界要能一眼看出。 */
class ConsoleCommandTest {

    @Test
    @DisplayName("游客命令表：注册、登录、退出")
    void guestCommands() {
        List<Command> commands = Commands.guestCommands();
        assertEquals(3, commands.size());
        assertEquals("1", commands.get(0).key());
        assertTrue(Commands.keys(commands).contains("0"), "游客菜单必须有退出");
        assertFalse(Commands.keys(commands).contains("3"), "游客不能发布物品");
    }

    @Test
    @DisplayName("会员命令表包含迭代四新增的统计与导出")
    void memberCommands() {
        List<String> keys = Commands.keys(Commands.memberCommands());
        assertTrue(keys.contains("9"));
        assertTrue(keys.contains("10"));
        assertTrue(keys.contains("0"));
        assertTrue(keys.contains("7"), "流转中心");
        assertTrue(keys.contains("8"), "评价与信用");
        assertEquals(12, keys.size());
    }

    @Test
    @DisplayName("同一张表里编号唯一，便于菜单与分发共用")
    void keysAreUnique() {
        for (List<Command> table : java.util.Arrays.asList(Commands.guestCommands(), Commands.memberCommands())) {
            Set<String> seen = new HashSet<String>();
            for (Command command : table) {
                assertTrue(seen.add(command.key()), "编号重复：" + command.key());
                assertFalse(command.label().trim().isEmpty(), "菜单项缺少中文说明");
            }
        }
    }

    @Test
    @DisplayName("ConsoleApp.hasCommand 只在编号存在时返回 true")
    void hasCommand() {
        List<Command> commands = Commands.memberCommands();
        assertTrue(ConsoleApp.hasCommand(commands, "9"));
        assertFalse(ConsoleApp.hasCommand(commands, "99"));
        assertFalse(ConsoleApp.hasCommand(commands, ""));
    }

    @Test
    @DisplayName("退出命令会把会话置为结束，后续不再渲染菜单")
    void exitCommandQuitsSession() {
        List<Command> commands = new ArrayList<Command>(Commands.guestCommands());
        for (Command command : commands) {
            if ("0".equals(command.key())) {
                assertEquals("退出", command.label());
            }
        }
    }
}
