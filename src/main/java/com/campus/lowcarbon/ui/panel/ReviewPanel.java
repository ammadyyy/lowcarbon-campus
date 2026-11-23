package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.DecimalFormat;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ExchangeTableModel;
import com.campus.lowcarbon.ui.model.ReviewTableModel;

/**
 * 评价与信用：对已完成的流转打分（1-5 星），并查看自己收到的评价与信用分。
 * <p>评分直接影响对方信用分：5 星 +4、4 星 +2、3 星 0、2 星 -2、1 星 -4。</p>
 */
public final class ReviewPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;
    private static final DecimalFormat SCORE_FORMAT = new DecimalFormat("0.0");

    private final UiContext context;
    private final ExchangeTableModel pendingModel;
    private final ReviewTableModel receivedModel;
    private final JTable pendingTable;
    private final JTable receivedTable;
    private final JComboBox<String> scoreBox = new JComboBox<String>(new String[] {
            "5 星 · 非常满意（+4）", "4 星 · 满意（+2）", "3 星 · 一般（0）",
            "2 星 · 不太满意（-2）", "1 星 · 很不满意（-4）" });
    private final JTextArea commentArea = new JTextArea(3, 32);
    private final JLabel creditLabel = new JLabel();

    public ReviewPanel(UiContext context) {
        this.context = context;
        this.pendingModel = new ExchangeTableModel(context::itemTitle, context::userName);
        this.receivedModel = new ReviewTableModel(context::userName);
        this.pendingTable = UiSupport.table(pendingModel);
        this.receivedTable = UiSupport.table(receivedModel);

        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        add(buildHeader(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildPending(), buildReceived());
        split.setResizeWeight(0.5);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        context.events().subscribe(event -> {
            if (event == AppEvent.REVIEWS_CHANGED || event == AppEvent.EXCHANGES_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        JLabel title = new JLabel("评价与信用");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);
        creditLabel.setForeground(new Color(0x2E, 0x6B, 0x3E));
        creditLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
        header.add(creditLabel, BorderLayout.EAST);
        JLabel tip = new JLabel("只有「已完成」的流转才能评价，每条流转每人只能评价一次；评价会立即改变对方信用分。");
        tip.setForeground(Color.GRAY);
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        JPanel wrapper = new JPanel(new GridLayout(2, 1, 0, 2));
        wrapper.add(header);
        wrapper.add(tip);
        return wrapper;
    }

    private JPanel buildPending() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JScrollPane scrollPane = UiSupport.scroll(pendingTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("待我评价（已完成的流转）"));
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        scoreBox.setPreferredSize(new Dimension(180, 26));
        form.add(new JLabel("评分"));
        form.add(scoreBox);
        form.add(new JLabel("评语"));
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        JScrollPane commentScroll = new JScrollPane(commentArea);
        commentScroll.setPreferredSize(new Dimension(360, 52));
        form.add(commentScroll);
        JButton submit = new JButton("提交评价");
        submit.addActionListener(event -> submit());
        form.add(submit);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReceived() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JScrollPane scrollPane = UiSupport.scroll(receivedTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("我收到的评价"));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refresh() {
        try {
            List<ExchangeRecord> pending = context.reviewService().pendingFor(context.userId());
            pendingModel.setRecords(pending);
            List<Review> received = context.reviewService().reviewsOf(context.userId());
            receivedModel.setReviews(received);
            User user = context.userService().requireUser(context.userId());
            double average = context.reviewService().averageOf(context.userId());
            creditLabel.setText("我的信用分 " + user.getCreditScore()
                    + "　|　收到评价 " + received.size() + " 条"
                    + "　|　平均 " + (received.isEmpty() ? "-" : SCORE_FORMAT.format(average)) + " 星");
        } catch (RuntimeException ex) {
            creditLabel.setText("加载失败：" + ex.getMessage());
        }
    }

    private void submit() {
        int row = pendingTable.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先在上方列表选择一条待评价的流转");
            return;
        }
        ExchangeRecord record = pendingModel.recordAt(pendingTable.convertRowIndexToModel(row));
        final int score = 5 - scoreBox.getSelectedIndex();
        final String comment = commentArea.getText();
        boolean ok = UiSupport.run(this, "评价已提交，感谢反馈", () -> {
            context.reviewService().submit(context.userId(), record.getId(), score, comment);
            commentArea.setText("");
            context.events().publish(AppEvent.REVIEWS_CHANGED);
            context.events().publish(AppEvent.USER_CHANGED);
        });
        if (ok) {
            refresh();
        }
    }
}
