package com.campus.lowcarbon.console;

/**
 * 控制台命令（迭代四重构：命令模式）。
 * <p>
 * 一个命令 = 一个菜单项：{@link #key()} 是用户输入的编号，{@link #label()} 是菜单文案，
 * {@link #execute(ConsoleSession)} 是动作。新增功能只需加一个实现类并注册，不用再改 if-else 链。
 * </p>
 */
public interface Command {

    /** 菜单编号，如 "1"、"10"；同一菜单内必须唯一。 */
    String key();

    /** 菜单文案，如 "发布物品"。 */
    String label();

    /** 执行命令；业务异常由菜单循环统一兜住并打印。 */
    void execute(ConsoleSession session);
}
