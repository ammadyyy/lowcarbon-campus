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

import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ItemTableModel;

/** 我的收藏：查看收藏的物品，取消收藏或直接发起流转申请。 */
public final class FavoritesPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final ItemTableModel model;
    private final JTable table;
    private final JLabel summaryLabel = new JLabel();

    public FavoritesPanel(UiContext context) {
        this.context = context;
        this.model = new ItemTableModel(context.categoryNames());
        this.table = UiSupport.table(model);

        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel top = new JPanel(new BorderLayout());
        JLabel title = new JLabel("我收藏的物品");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        top.add(title, BorderLayout.WEST);
        summaryLabel.setForeground(Color.GRAY);
        top.add(summaryLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JScrollPane scrollPane = UiSupport.scroll(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("收藏列表"));
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton unfavorite = new JButton("取消收藏");
        unfavorite.addActionListener(event -> unfavorite());
        JButton request = new JButton("申请流转");
        request.addActionListener(event -> request());
        buttons.add(unfavorite);
        buttons.add(request);
        add(buttons, BorderLayout.SOUTH);

        context.events().subscribe(event -> {
            if (event == AppEvent.FAVORITES_CHANGED || event == AppEvent.ITEMS_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    @Override
    public void refresh() {
        try {
            List<Item> items = context.itemService().favorites(context.userId());
            model.setItems(items);
            summaryLabel.setText("共收藏 " + items.size() + " 件");
        } catch (RuntimeException ex) {
            summaryLabel.setText("加载失败：" + ex.getMessage());
        }
    }

    private Item selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先选择一件收藏的物品");
            return null;
        }
        return model.itemAt(table.convertRowIndexToModel(row));
    }

    private void unfavorite() {
        Item item = selected();
        if (item == null) {
            return;
        }
        UiSupport.run(this, "已取消收藏", () -> {
            context.itemService().unfavorite(context.userId(), item.getId());
            context.events().publish(AppEvent.FAVORITES_CHANGED);
        });
    }

    private void request() {
        Item item = selected();
        if (item == null) {
            return;
        }
        if (item.getStatus() != ItemStatus.ON_SALE) {
            UiSupport.info(this, "该物品当前状态为「" + item.getStatus().label() + "」，暂不能申请");
            return;
        }
        String message = UiSupport.input(this, "申请流转", "给发布者留句话（可留空）：");
        if (message == null) {
            return;
        }
        UiSupport.run(this, "申请已提交，等待发布者确认", () -> {
            context.exchangeService().request(context.userId(), item.getId(), message);
            context.events().publish(AppEvent.EXCHANGES_CHANGED);
        });
    }
}
