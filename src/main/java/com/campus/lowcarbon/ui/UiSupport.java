package com.campus.lowcarbon.ui;

import java.awt.Component;
import java.awt.Font;
import java.util.Enumeration;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.TableModel;

import com.campus.lowcarbon.common.BusinessException;

/**
 * 界面通用工具：统一外观、表格样式、异常提示。
 * <p>
 * 所有按钮动作都通过 {@link #run(Component, String, Runnable)} 执行，
 * 业务异常统一弹窗提示、未知异常记录堆栈——避免每个面板各写一套 try/catch，
 * 也防止异常把 EDT 打挂。
 * </p>
 */
public final class UiSupport {

    private static final String FONT_NAME = "Microsoft YaHei";
    private static final int FONT_SIZE = 13;

    private UiSupport() {
    }

    /** 统一外观：Nimbus + 中文字体（否则默认字体下中文会发虚）。 */
    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            // 外观失败不影响功能，继续用默认外观
            System.err.println("外观初始化失败，使用默认外观：" + ex.getMessage());
        }
        FontUIResource font = new FontUIResource(new Font(FONT_NAME, Font.PLAIN, FONT_SIZE));
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, font);
            }
        }
    }

    /** 表格统一样式：单行选择、行高、列宽自适应。 */
    public static JScrollPane scroll(JTable table) {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane pane = new JScrollPane(table);
        pane.getViewport().setBackground(java.awt.Color.WHITE);
        return pane;
    }

    public static JTable table(TableModel model) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        return table;
    }

    /**
     * 执行一段界面动作：成功可给出提示，业务异常转成人话弹窗。
     *
     * @param parent         父窗口
     * @param successMessage 成功提示；为空则不弹窗
     * @param action         要执行的动作
     * @return 是否成功
     */
    public static boolean run(Component parent, String successMessage, Runnable action) {
        try {
            action.run();
            if (successMessage != null && !successMessage.isEmpty()) {
                info(parent, successMessage);
            }
            return true;
        } catch (BusinessException ex) {
            error(parent, ex.getMessage());
            return false;
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            error(parent, "操作失败：" + ex.getMessage());
            return false;
        }
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "操作未完成", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "请确认",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** 单行输入框；取消返回 null。 */
    public static String input(Component parent, String title, String message) {
        return JOptionPane.showInputDialog(parent, message, title, JOptionPane.PLAIN_MESSAGE);
    }

    /** 物品流转方式的中文标签。 */
    public static String tradeTypeLabel(com.campus.lowcarbon.domain.TradeType type) {
        switch (type) {
            case SELL:
                return "出售";
            case EXCHANGE:
                return "交换";
            case DONATE:
                return "赠送";
            default:
                return type.code();
        }
    }

    /** 物品成色的中文标签。 */
    public static String conditionLabel(com.campus.lowcarbon.domain.ItemCondition condition) {
        switch (condition) {
            case NEW:
                return "全新";
            case LIKE_NEW:
                return "几乎全新";
            case GOOD:
                return "成色良好";
            case FAIR:
                return "有使用痕迹";
            default:
                return condition.code();
        }
    }
}
