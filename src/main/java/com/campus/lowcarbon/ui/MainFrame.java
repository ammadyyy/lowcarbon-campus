package com.campus.lowcarbon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.ui.panel.AdminPanel;
import com.campus.lowcarbon.ui.panel.ExchangePanel;
import com.campus.lowcarbon.ui.panel.FavoritesPanel;
import com.campus.lowcarbon.ui.panel.MarketPanel;
import com.campus.lowcarbon.ui.panel.MyItemsPanel;
import com.campus.lowcarbon.ui.panel.ProfilePanel;
import com.campus.lowcarbon.ui.panel.PublishPanel;
import com.campus.lowcarbon.ui.panel.ReviewPanel;
import com.campus.lowcarbon.ui.panel.StatisticsPanel;

/**
 * 主窗口：左侧功能区用标签页组织，顶栏显示当前用户与信用分，底栏显示全局统计。
 * <p>
 * 窗口本身不写业务逻辑，只负责组装面板与页面跳转；面板之间通过
 * {@link AppEventBus} 解耦刷新。
 * </p>
 */
public final class MainFrame extends JFrame implements MainNavigator {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel userLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();

    private final PublishPanel publishPanel;
    private final MarketPanel marketPanel;
    private final MyItemsPanel myItemsPanel;
    private final FavoritesPanel favoritesPanel;
    private final ExchangePanel exchangePanel;
    private final ReviewPanel reviewPanel;
    private final StatisticsPanel statisticsPanel;
    private final ProfilePanel profilePanel;

    public MainFrame(UiContext context) {
        this.context = context;
        setTitle("低碳校园资源循环流转系统 · " + context.currentUser().getUsername());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        publishPanel = new PublishPanel(context, this);
        marketPanel = new MarketPanel(context, this);
        myItemsPanel = new MyItemsPanel(context, this);
        favoritesPanel = new FavoritesPanel(context);
        exchangePanel = new ExchangePanel(context);
        reviewPanel = new ReviewPanel(context);
        statisticsPanel = new StatisticsPanel(context);
        profilePanel = new ProfilePanel(context);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        context.events().subscribe(event -> {
            refreshHeader();
            refreshStatusBar();
        });

        setSize(1200, 780);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        refreshHeader();
        refreshStatusBar();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(0x2E, 0x6B, 0x3E));
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("低碳校园 · 资源循环流转");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));

        userLabel.setForeground(new Color(0xE8, 0xF5, 0xEA));
        userLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));

        JButton refreshButton = new JButton("刷新数据");
        refreshButton.addActionListener(event -> {
            context.reloadCategories();
            publishEvent(AppEvent.ITEMS_CHANGED);
            publishEvent(AppEvent.EXCHANGES_CHANGED);
            publishEvent(AppEvent.USER_CHANGED);
        });

        JButton logoutButton = new JButton("退出登录");
        logoutButton.addActionListener(event -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(userLabel);
        right.add(refreshButton);
        right.add(logoutButton);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JTabbedPane buildTabs() {
        tabs.addTab("物品广场", marketPanel);
        tabs.addTab("发布闲置", publishPanel);
        tabs.addTab("我的物品", myItemsPanel);
        tabs.addTab("我的收藏", favoritesPanel);
        tabs.addTab("流转中心", exchangePanel);
        tabs.addTab("评价与信用", reviewPanel);
        tabs.addTab("数据统计", statisticsPanel);
        tabs.addTab("个人中心", profilePanel);
        if (context.isAdmin()) {
            tabs.addTab("管理员后台", new AdminPanel(context));
        }
        tabs.addChangeListener(event -> refreshCurrentTab());
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xDD, 0xDD, 0xDD)),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(0x55, 0x55, 0x55));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    /** 刷新当前选中面板的数据（切换标签时调用，保证数据是最新的）。 */
    private void refreshCurrentTab() {
        java.awt.Component selected = tabs.getSelectedComponent();
        if (selected instanceof Refreshable) {
            ((Refreshable) selected).refresh();
        }
    }

    private void refreshHeader() {
        context.reloadCurrentUser();
        String role = context.currentUser().isAdmin() ? "管理员" : "学生";
        userLabel.setText(context.currentUser().getUsername() + "（" + role + " · 信用分 "
                + context.currentUser().getCreditScore() + "）");
    }

    private void refreshStatusBar() {
        try {
            int items = context.itemService().totalCount();
            int favorites = context.itemService().favorites(context.userId()).size();
            int pending = context.exchangeService().pendingForOwner(context.userId());
            statusLabel.setText("在架物品 " + items + " 件　|　我的收藏 " + favorites
                    + " 件　|　待我处理的申请 " + pending + " 条");
        } catch (RuntimeException ex) {
            statusLabel.setText("统计信息暂不可用：" + ex.getMessage());
        }
    }

    private void publishEvent(AppEvent event) {
        context.events().publish(event);
    }

    @Override
    public void editItem(Item item) {
        publishPanel.startEdit(item);
        tabs.setSelectedComponent(publishPanel);
    }

    @Override
    public void showExchanges() {
        tabs.setSelectedComponent(exchangePanel);
        exchangePanel.refresh();
    }

    private void logout() {
        if (!UiSupport.confirm(this, "确认退出当前账号？")) {
            return;
        }
        dispose();
        LoginFrame login = new LoginFrame(context.application());
        login.setVisible(true);
    }
}
