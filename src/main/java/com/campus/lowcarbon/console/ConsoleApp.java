package com.campus.lowcarbon.console;

import java.util.List;

import com.campus.lowcarbon.ApplicationContext;

/**
 * 控制台界面（迭代四重构：命令模式）。
 * <p>
 * 本类只负责三件事：渲染菜单、读一个编号、把编号分发给 {@link Command#execute}。
 * 具体功能都在 {@link Commands} 里，新增菜单项不再需要改动这里——
 * 这正是重构前 247 行巨型 if-else 类的主要问题（散弹式修改）。
 * </p>
 */
public class ConsoleApp {

    private final ConsoleSession session;

    public ConsoleApp(ApplicationContext application) {
        this(new ConsoleSession(application));
    }

    /** 供测试注入脚本化的输入流。 */
    public ConsoleApp(ConsoleSession session) {
        this.session = session;
    }

    /** 主循环。 */
    public void start() {
        System.out.println("==============================================");
        System.out.println("  低碳校园资源循环流转系统 v1.0（控制台版）");
        System.out.println("  用户 / 物品 / 流转 / 评价 / 统计 / CSV 导出");
        System.out.println("==============================================");
        while (session.isRunning()) {
            List<Command> commands = session.isLoggedIn() ? Commands.memberCommands() : Commands.guestCommands();
            if (session.isLoggedIn()) {
                System.out.println();
                System.out.println("当前用户：" + session.currentUser().getUsername()
                        + "（" + session.currentUser().getRole().label()
                        + "，信用分 " + session.currentUser().getCreditScore() + "）");
            } else {
                System.out.println();
            }
            renderMenu(commands);
            String choice = session.read("请选择");
            if (!session.isRunning()) {
                break;
            }
            Command command = find(commands, choice);
            if (command == null) {
                System.out.println("无效的选项，请重新输入");
                continue;
            }
            try {
                command.execute(session);
            } catch (RuntimeException ex) {
                System.out.println("[操作失败] " + ex.getMessage());
            }
        }
        System.out.println("再见，感谢使用低碳校园系统！");
    }

    private void renderMenu(List<Command> commands) {
        StringBuilder builder = new StringBuilder();
        for (Command command : commands) {
            builder.append(command.key()).append(") ").append(command.label()).append("  ");
        }
        System.out.println(builder.toString().trim());
    }

    private Command find(List<Command> commands, String key) {
        for (Command command : commands) {
            if (command.key().equals(key)) {
                return command;
            }
        }
        return null;
    }

    /** 供测试断言：某菜单下是否存在某个 key。 */
    public static boolean hasCommand(List<Command> commands, String key) {
        for (Command command : commands) {
            if (command.key().equals(key)) {
                return true;
            }
        }
        return false;
    }
}
