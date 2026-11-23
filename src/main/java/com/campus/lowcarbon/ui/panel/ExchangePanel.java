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
import javax.swing.JTabbedPane;
import javax.swing.JTable;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ExchangeTableModel;

/**
 * 流转中心：发布者在这里处理收到的申请，申请方在这里跟踪/撤回自己的申请。
 * <p>状态流转全部交给 ExchangeService，界面只负责把按钮点击翻译成服务调用。</p>
 */
public final class ExchangePanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final ExchangeTableModel receivedModel;
    private final ExchangeTableModel requestedModel;
    private final JTable receivedTable;
    private final JTable requestedTable;
    private final JLabel receivedSummary = new JLabel();
    private final JLabel requestedSummary = new JLabel();

    public ExchangePanel(UiContext context) {
        this.context = context;
        this.receivedModel = new ExchangeTableModel(context::itemTitle, context::userName);
        this.requestedModel = new ExchangeTableModel(context::itemTitle, context::userName);
        this.receivedTable = UiSupport.table(receivedModel);
        this.requestedTable = UiSupport.table(requestedModel);

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("我收到的申请", buildReceived());
        tabs.addTab("我发起的申请", buildRequested());
        add(tabs, BorderLayout.CENTER);

        context.events().subscribe(event -> {
            if (event == AppEvent.EXCHANGES_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    private JPanel buildReceived() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JLabel tip = new JLabel("接受后物品进入「交易中」并自动拒绝同物品的其他申请；交接完成点「确认完成」。");
        tip.setForeground(new Color(0x55, 0x55, 0x55));
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        panel.add(tip, BorderLayout.NORTH);

        JScrollPane scrollPane = UiSupport.scroll(receivedTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("别人对我发布的物品发起的申请"));
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(button("接受申请", () -> accept()));
        buttons.add(button("拒绝", () -> reject()));
        buttons.add(button("确认完成", () -> finish()));
        buttons.add(button("查看留言", () -> showMessage(receivedTable, receivedModel)));
        receivedSummary.setForeground(Color.GRAY);
        buttons.add(receivedSummary);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildRequested() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JLabel tip = new JLabel("对方接受前可以撤回申请；交易中撤回会把物品放回在架。");
        tip.setForeground(new Color(0x55, 0x55, 0x55));
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        panel.add(tip, BorderLayout.NORTH);

        JScrollPane scrollPane = UiSupport.scroll(requestedTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("我发起的申请"));
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(button("撤回申请", () -> cancel()));
        buttons.add(button("查看留言", () -> showMessage(requestedTable, requestedModel)));
        requestedSummary.setForeground(Color.GRAY);
        buttons.add(requestedSummary);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    @Override
    public void refresh() {
        try {
            List<ExchangeRecord> received = context.exchangeService().listReceived(context.userId());
            List<ExchangeRecord> requested = context.exchangeService().listRequested(context.userId());
            receivedModel.setRecords(received);
            requestedModel.setRecords(requested);
            long pendingReceived = received.stream()
                    .filter(record -> record.getStatus() == ExchangeStatus.PENDING).count();
            long activeRequested = requested.stream()
                    .filter(record -> record.getStatus().isOpen()).count();
            receivedSummary.setText("待处理 " + pendingReceived + " 条｜共 " + received.size() + " 条");
            requestedSummary.setText("进行中 " + activeRequested + " 条｜共 " + requested.size() + " 条");
        } catch (RuntimeException ex) {
            receivedSummary.setText("加载失败：" + ex.getMessage());
        }
    }

    private ExchangeRecord selected(JTable table, ExchangeTableModel model) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先在列表中选择一条流转记录");
            return null;
        }
        return model.recordAt(table.convertRowIndexToModel(row));
    }

    private void accept() {
        ExchangeRecord record = selected(receivedTable, receivedModel);
        if (record == null) {
            return;
        }
        if (record.getStatus() != ExchangeStatus.PENDING) {
            UiSupport.info(this, "只有「待确认」的申请可以接受，当前状态为「" + record.getStatus().label() + "」");
            return;
        }
        UiSupport.run(this, "已接受申请，物品进入交易中", () -> {
            context.exchangeService().accept(context.userId(), record.getId());
            publish();
        });
    }

    private void reject() {
        ExchangeRecord record = selected(receivedTable, receivedModel);
        if (record == null) {
            return;
        }
        if (!UiSupport.confirm(this, "确认拒绝这条申请？")) {
            return;
        }
        UiSupport.run(this, "已拒绝该申请", () -> {
            context.exchangeService().reject(context.userId(), record.getId());
            publish();
        });
    }

    private void finish() {
        ExchangeRecord record = selected(receivedTable, receivedModel);
        if (record == null) {
            return;
        }
        if (record.getStatus() != ExchangeStatus.ACCEPTED) {
            UiSupport.info(this, "只有「交易中」的记录可以确认完成，当前状态为「" + record.getStatus().label() + "」");
            return;
        }
        if (!UiSupport.confirm(this, "确认双方已完成线下交接？确认后双方可以互评。")) {
            return;
        }
        UiSupport.run(this, "流转已完成，可以去「评价与信用」互评", () -> {
            context.exchangeService().finish(context.userId(), record.getId());
            publish();
        });
    }

    private void cancel() {
        ExchangeRecord record = selected(requestedTable, requestedModel);
        if (record == null) {
            return;
        }
        if (!record.getStatus().isOpen()) {
            UiSupport.info(this, "只有待确认或交易中的申请可以撤回");
            return;
        }
        if (!UiSupport.confirm(this, "确认撤回这条申请？")) {
            return;
        }
        UiSupport.run(this, "申请已撤回", () -> {
            context.exchangeService().cancel(context.userId(), record.getId());
            publish();
        });
    }

    private void showMessage(JTable table, ExchangeTableModel model) {
        ExchangeRecord record = selected(table, model);
        if (record == null) {
            return;
        }
        String message = record.getMessage().isEmpty() ? "（申请方没有留言）" : record.getMessage();
        UiSupport.info(this, "流转 #" + record.getId() + "\n"
                + "物品：" + context.itemTitle(record.getItemId()) + "\n"
                + "申请方：" + context.userName(record.getRequesterId()) + "\n"
                + "状态：" + record.getStatus().label() + "\n\n"
                + "留言：" + message);
    }

    private void publish() {
        context.events().publish(AppEvent.EXCHANGES_CHANGED);
        context.events().publish(AppEvent.ITEMS_CHANGED);
    }
}
