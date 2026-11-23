package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.MainNavigator;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ItemTableModel;

/** 我的物品：编辑、下架、重新上架、删除，以及查看该物品收到的流转申请。 */
public final class MyItemsPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final MainNavigator navigator;
    private final ItemTableModel model;
    private final JTable table;
    private final JLabel summaryLabel = new JLabel();

    public MyItemsPanel(UiContext context, MainNavigator navigator) {
        this.context = context;
        this.navigator = navigator;
        this.model = new ItemTableModel(context.categoryNames());
        this.table = UiSupport.table(model);

        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel top = new JPanel(new BorderLayout());
        JLabel title = new JLabel("我发布的闲置");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        top.add(title, BorderLayout.WEST);
        summaryLabel.setForeground(Color.GRAY);
        top.add(summaryLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JScrollPane scrollPane = UiSupport.scroll(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("在架 / 交易中 / 已下架 / 已完成"));
        add(scrollPane, BorderLayout.CENTER);

        add(buildButtons(), BorderLayout.SOUTH);

        context.events().subscribe(event -> {
            if (event == AppEvent.ITEMS_CHANGED || event == AppEvent.EXCHANGES_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    private JPanel buildButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(button("编辑", () -> {
            Item item = selected();
            if (item != null) {
                if (navigator != null) {
                    navigator.editItem(item);
                }
            }
        }));
        buttons.add(button("下架", () -> changeStatus(false)));
        buttons.add(button("重新上架", () -> changeStatus(true)));
        buttons.add(button("删除", this::remove));
        buttons.add(button("查看申请", this::showApplications));
        return buttons;
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    @Override
    public void refresh() {
        try {
            List<Item> items = context.itemService().myItems(context.userId());
            model.setItems(items);
            long onSale = items.stream().filter(item -> item.getStatus() == ItemStatus.ON_SALE).count();
            long locked = items.stream().filter(item -> item.getStatus() == ItemStatus.LOCKED).count();
            summaryLabel.setText("共 " + items.size() + " 件　在架 " + onSale + " 件　交易中 " + locked + " 件");
        } catch (RuntimeException ex) {
            summaryLabel.setText("加载失败：" + ex.getMessage());
        }
    }

    private Item selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先在列表中选择一件物品");
            return null;
        }
        return model.itemAt(table.convertRowIndexToModel(row));
    }

    private void changeStatus(boolean relist) {
        Item item = selected();
        if (item == null) {
            return;
        }
        UiSupport.run(this, relist ? "已重新上架" : "已下架", () -> {
            if (relist) {
                context.itemService().relist(context.userId(), item.getId());
            } else {
                context.itemService().offShelf(context.userId(), item.getId());
            }
            context.events().publish(AppEvent.ITEMS_CHANGED);
        });
    }

    private void remove() {
        Item item = selected();
        if (item == null) {
            return;
        }
        if (!UiSupport.confirm(this, "确认删除「" + item.getTitle() + "」？删除后收藏记录一并清除，不可恢复。")) {
            return;
        }
        UiSupport.run(this, "已删除", () -> {
            context.itemService().remove(context.userId(), item.getId());
            context.events().publish(AppEvent.ITEMS_CHANGED);
        });
    }

    private void showApplications() {
        Item item = selected();
        if (item == null) {
            return;
        }
        try {
            List<ExchangeRecord> records = context.exchangeService().listByItem(context.userId(), item.getId());
            if (records.isEmpty()) {
                UiSupport.info(this, "「" + item.getTitle() + "」还没有收到流转申请");
                return;
            }
            StringBuilder text = new StringBuilder();
            for (ExchangeRecord record : records) {
                text.append("#").append(record.getId()).append("  ")
                        .append(context.userName(record.getRequesterId()))
                        .append("  [").append(record.getStatus().label()).append("]\n")
                        .append("    留言：")
                        .append(record.getMessage().isEmpty() ? "（无）" : record.getMessage())
                        .append("\n");
            }
            UiSupport.info(this, "「" + item.getTitle() + "」的申请记录：\n\n" + text
                    + "\n处理入口：流转中心 → 我收到的申请");
        } catch (RuntimeException ex) {
            UiSupport.error(this, ex.getMessage());
        }
    }
}
