package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import com.campus.lowcarbon.common.Money;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.StatisticsSnapshot;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;

/**
 * 数据统计（迭代四新增）：KPI 卡片 + 分类分布 + 月度趋势 + 一键导出 CSV。
 * <p>
 * 所有数字都来自 {@link com.campus.lowcarbon.service.StatisticsService#snapshot()}，
 * 与控制台「数据统计」菜单、导出脚本用的是同一份聚合结果，避免"界面一套数、报告另一套数"。
 * </p>
 */
public final class StatisticsPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UiContext context;

    private final JLabel generatedLabel = new JLabel();
    private final JLabel userValue = new JLabel("-");
    private final JLabel itemValue = new JLabel("-");
    private final JLabel exchangeValue = new JLabel("-");
    private final JLabel reviewValue = new JLabel("-");
    private final JLabel onSaleRateValue = new JLabel("-");
    private final JLabel finishedRateValue = new JLabel("-");
    private final JLabel creditValue = new JLabel("-");
    private final JLabel scoreValue = new JLabel("-");
    private final JLabel funnelLabel = new JLabel();
    private final JLabel popularLabel = new JLabel();

    private final DefaultTableModel categoryModel = new DefaultTableModel(
            new Object[] {"分类", "物品数", "占比"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel monthModel = new DefaultTableModel(
            new Object[] {"月份", "新增物品"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public StatisticsPanel(UiContext context) {
        this.context = context;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        JLabel title = new JLabel("数据统计");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        generatedLabel.setForeground(Color.GRAY);
        generatedLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        JButton refreshButton = new JButton("刷新统计");
        refreshButton.addActionListener(event -> refresh());
        JButton exportButton = new JButton("导出 CSV");
        exportButton.addActionListener(event -> exportCsv());
        right.add(generatedLabel);
        right.add(refreshButton);
        right.add(exportButton);
        header.add(right, BorderLayout.EAST);

        JLabel tip = new JLabel("统计口径：物品含全部状态；流转漏斗按 PENDING / ACCEPTED / FINISHED / CANCELED / REJECTED 计数。");
        tip.setForeground(Color.GRAY);
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));

        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(tip, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(8, 8));
        body.add(buildCards(), BorderLayout.NORTH);

        JTable categoryTable = UiSupport.table(categoryModel);
        JScrollPane categoryScroll = new JScrollPane(categoryTable);
        categoryScroll.setBorder(BorderFactory.createTitledBorder("分类分布"));

        JTable monthTable = UiSupport.table(monthModel);
        JScrollPane monthScroll = new JScrollPane(monthTable);
        monthScroll.setBorder(BorderFactory.createTitledBorder("月度新增（近 6 个月）"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, categoryScroll, monthScroll);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        body.add(split, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildCards() {
        JPanel cards = new JPanel(new GridLayout(2, 4, 8, 8));
        cards.add(card("用户总数", userValue));
        cards.add(card("物品总数", itemValue));
        cards.add(card("流转总数", exchangeValue));
        cards.add(card("评价总数", reviewValue));
        cards.add(card("在架率", onSaleRateValue));
        cards.add(card("成交率", finishedRateValue));
        cards.add(card("平均信用分", creditValue));
        cards.add(card("平均评分", scoreValue));
        return cards;
    }

    private JPanel card(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(0xF5, 0xFA, 0xF6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5, 0xE6, 0xD9)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(new Color(0x3D, 0x5A, 0x46));
        titleLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        value.setForeground(new Color(0x2E, 0x6B, 0x3E));
        value.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(140, 54));
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(2, 2));
        footer.setBorder(BorderFactory.createEmptyBorder(2, 2, 4, 2));
        funnelLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        popularLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        popularLabel.setForeground(new Color(0x3D, 0x5A, 0x46));
        footer.add(funnelLabel, BorderLayout.NORTH);
        footer.add(popularLabel, BorderLayout.SOUTH);
        return footer;
    }

    @Override
    public void refresh() {
        try {
            StatisticsSnapshot snapshot = context.statisticsService().snapshot();
            userValue.setText(String.valueOf(snapshot.getUserCount()));
            itemValue.setText(String.valueOf(snapshot.getItemCount()));
            exchangeValue.setText(String.valueOf(snapshot.getExchangeCount()));
            reviewValue.setText(String.valueOf(snapshot.getReviewCount()));
            onSaleRateValue.setText(Money.percent(snapshot.onSaleRate()));
            finishedRateValue.setText(Money.percent(snapshot.finishedRate()));
            creditValue.setText(StatisticsSnapshot.round2(snapshot.getAverageCreditScore()) + " 分");
            scoreValue.setText(StatisticsSnapshot.round2(snapshot.getAverageReviewScore()) + " 星");
            generatedLabel.setText("生成时间 " + TIME_FORMAT.format(snapshot.getGeneratedAt()));

            categoryModel.setRowCount(0);
            int total = Math.max(snapshot.getItemCount(), 1);
            for (Map.Entry<String, Integer> entry : snapshot.getItemCountByCategory().entrySet()) {
                double ratio = entry.getValue() * 100.0 / total;
                categoryModel.addRow(new Object[] {entry.getKey(), entry.getValue(),
                        String.format("%.1f%%", ratio)});
            }
            monthModel.setRowCount(0);
            for (Map.Entry<String, Integer> entry : snapshot.getMonthlyItemCount().entrySet()) {
                monthModel.addRow(new Object[] {entry.getKey(), entry.getValue()});
            }
            funnelLabel.setText("流转漏斗：" + snapshot.exchangeFunnel()
                    + "　|　留言 " + snapshot.getMessageCount()
                    + " 条　|　收藏总计 " + snapshot.getFavoriteTotal()
                    + " 次　|　近 7 天新增物品 " + snapshot.getRecentItemCount() + " 件");

            StringBuilder popular = new StringBuilder("热门物品：");
            List<Item> items = context.statisticsService().popularItems(3);
            if (items.isEmpty()) {
                popular.append("（暂无）");
            } else {
                for (Item item : items) {
                    popular.append(item.getTitle()).append("（").append(item.getFavoriteCount()).append(" 次收藏）　");
                }
            }
            popularLabel.setText(popular.toString());
        } catch (RuntimeException ex) {
            UiSupport.error(this, "统计失败：" + ex.getMessage());
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择导出目录（将生成 items.csv / exchanges.csv / users.csv / summary.csv）");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setCurrentDirectory(Paths.get("exports").toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path directory = chooser.getSelectedFile().toPath().resolve("export-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(java.time.LocalDateTime.now()));
        try {
            List<Path> files = context.exportService().exportAll(directory);
            StringBuilder message = new StringBuilder("已导出 " + files.size() + " 个文件：");
            for (Path file : files) {
                message.append("\n").append(file.toAbsolutePath());
            }
            UiSupport.info(this, message.toString());
        } catch (IOException ex) {
            UiSupport.error(this, "导出失败：" + ex.getMessage());
        }
    }
}
