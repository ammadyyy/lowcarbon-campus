package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import com.campus.lowcarbon.common.ValidationException;
import com.campus.lowcarbon.dao.ItemQuery;
import com.campus.lowcarbon.dao.SortOrder;
import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.MainNavigator;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ItemTableModel;

/**
 * 物品广场：检索、查看详情、收藏、留言、申请流转。
 * <p>界面只做输入校验与展示，业务规则（不能收藏自己的物品等）全部由服务层裁决。</p>
 */
public final class MarketPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final UiContext context;
    private final MainNavigator navigator;

    private final ItemTableModel model;
    private final JTable table;
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<String> categoryBox = new JComboBox<String>();
    private final JTextField minPriceField = new JTextField(5);
    private final JTextField maxPriceField = new JTextField(5);
    private final JComboBox<SortOrder> sortBox = new JComboBox<SortOrder>(SortOrder.values());
    private final JCheckBox onlyFavorites = new JCheckBox("只看我的收藏");

    private final JLabel titleLabel = new JLabel("请选择左侧物品查看详情");
    private final JLabel metaLabel = new JLabel(" ");
    private final JTextArea descriptionArea = new JTextArea(6, 30);
    private final JTextArea messageArea = new JTextArea(7, 30);
    private final JTextField messageField = new JTextField(18);
    private final JButton favoriteButton = new JButton("收藏");
    private final JButton requestButton = new JButton("申请流转");
    private final JButton messageButton = new JButton("发送留言");

    private List<Item> currentItems = new ArrayList<Item>();

    public MarketPanel(UiContext context, MainNavigator navigator) {
        this.context = context;
        this.navigator = navigator;
        this.model = new ItemTableModel(context.categoryNames());
        this.table = UiSupport.table(model);

        setLayout(new BorderLayout());
        add(buildSearchBar(), BorderLayout.NORTH);
        add(buildSplit(), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showDetail();
            }
        });
        categoryBox.addActionListener(event -> search());
        sortBox.addActionListener(event -> search());
        onlyFavorites.addActionListener(event -> search());

        context.events().subscribe(event -> {
            if (event == AppEvent.ITEMS_CHANGED || event == AppEvent.FAVORITES_CHANGED) {
                search();
            }
        });
        refresh();
    }

    private JPanel buildSearchBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 6));
        bar.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel first = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        first.add(new JLabel("关键词"));
        keywordField.setToolTipText("匹配标题、描述与标签，支持模糊搜索");
        first.add(keywordField);
        first.add(new JLabel("分类"));
        categoryBox.setPreferredSize(new Dimension(110, 26));
        first.add(categoryBox);
        first.add(new JLabel("价格"));
        first.add(minPriceField);
        first.add(new JLabel("~"));
        first.add(maxPriceField);
        first.add(new JLabel("排序"));
        first.add(sortBox);

        JButton searchButton = new JButton("检索");
        searchButton.addActionListener(event -> search());
        JButton resetButton = new JButton("重置");
        resetButton.addActionListener(event -> {
            keywordField.setText("");
            minPriceField.setText("");
            maxPriceField.setText("");
            categoryBox.setSelectedIndex(0);
            sortBox.setSelectedItem(SortOrder.NEWEST);
            onlyFavorites.setSelected(false);
            search();
        });
        first.add(searchButton);
        first.add(resetButton);

        JPanel second = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        second.add(onlyFavorites);
        JLabel tip = new JLabel("提示：先选物品，再在右侧收藏、留言或申请流转；已被接受的物品显示为「交易中」。");
        tip.setForeground(Color.GRAY);
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        second.add(tip);

        bar.add(first, BorderLayout.NORTH);
        bar.add(second, BorderLayout.SOUTH);
        return bar;
    }

    private JSplitPane buildSplit() {
        JScrollPane tablePane = UiSupport.scroll(table);
        tablePane.setBorder(BorderFactory.createTitledBorder("检索结果"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablePane, buildDetailPanel());
        split.setResizeWeight(0.62);
        split.setBorder(null);
        return split;
    }

    private JPanel buildDetailPanel() {
        JPanel detail = new JPanel(new BorderLayout(6, 6));
        detail.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));

        JPanel head = new JPanel(new GridLayout(2, 1, 0, 2));
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
        metaLabel.setForeground(new Color(0x44, 0x44, 0x44));
        head.add(titleLabel);
        head.add(metaLabel);
        detail.add(head, BorderLayout.NORTH);

        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBackground(new Color(0xFA, 0xFA, 0xF7));
        descriptionArea.setBorder(BorderFactory.createTitledBorder("物品描述"));

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setBackground(new Color(0xFA, 0xFA, 0xF7));

        JPanel messagePanel = new JPanel(new BorderLayout(2, 2));
        messagePanel.setBorder(BorderFactory.createTitledBorder("留言（供需沟通）"));
        messagePanel.add(new JScrollPane(messageArea), BorderLayout.CENTER);

        JPanel messageInput = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        messageInput.add(messageField);
        messageButton.addActionListener(event -> sendMessage());
        messageInput.add(messageButton);
        messagePanel.add(messageInput, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 6));
        center.add(descriptionArea);
        center.add(messagePanel);
        detail.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        favoriteButton.addActionListener(event -> toggleFavorite());
        requestButton.addActionListener(event -> requestExchange());
        buttons.add(favoriteButton);
        buttons.add(requestButton);
        detail.add(buttons, BorderLayout.SOUTH);
        return detail;
    }

    @Override
    public void refresh() {
        refreshCategoryBox();
        search();
    }

    private void refreshCategoryBox() {
        Object selected = categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        categoryBox.addItem("全部分类");
        for (Category category : context.categoryService().listEnabled()) {
            categoryBox.addItem(category.getId() + " " + category.getName());
        }
        if (selected != null) {
            categoryBox.setSelectedItem(selected);
        }
        if (categoryBox.getSelectedIndex() < 0) {
            categoryBox.setSelectedIndex(0);
        }
    }

    /** 按当前筛选条件检索。 */
    private void search() {
        try {
            ItemQuery.Builder builder = ItemQuery.builder()
                    .keyword(emptyToNull(keywordField.getText()))
                    .categoryId(selectedCategoryId())
                    .sort((SortOrder) sortBox.getSelectedItem())
                    .limit(100);
            BigDecimal min = parsePrice(minPriceField.getText());
            BigDecimal max = parsePrice(maxPriceField.getText());
            if (min != null || max != null) {
                builder.priceRange(min, max);
            }
            List<Item> items = onlyFavorites.isSelected()
                    ? context.itemService().favorites(context.userId())
                    : context.itemService().search(builder.build());
            currentItems = items;
            model.setItems(items);
            if (items.isEmpty()) {
                titleLabel.setText("没有符合条件的物品");
                metaLabel.setText("换个关键词或放宽价格区间试试");
                descriptionArea.setText("");
                messageArea.setText("");
                updateButtons(null);
            }
        } catch (ValidationException ex) {
            // 价格区间填错时不打断输入，只在标题上提示
            titleLabel.setText("筛选条件有误");
            metaLabel.setText(ex.getMessage());
        }
    }

    private Long selectedCategoryId() {
        int index = categoryBox.getSelectedIndex();
        if (index <= 0) {
            return null;
        }
        String text = String.valueOf(categoryBox.getSelectedItem());
        int space = text.indexOf(' ');
        return space > 0 ? Long.valueOf(text.substring(0, space)) : null;
    }

    private void showDetail() {
        int row = table.getSelectedRow();
        Item item = row < 0 ? null : model.itemAt(table.convertRowIndexToModel(row));
        if (item == null) {
            return;
        }
        titleLabel.setText(item.getTitle() + "（" + UiContext.money(item.getPrice()) + "）");
        String ownerName = context.userName(item.getOwnerId());
        String credit;
        try {
            User owner = context.userService().requireUser(item.getOwnerId());
            credit = "信用分 " + owner.getCreditScore();
        } catch (RuntimeException ex) {
            credit = "信用分 -";
        }
        metaLabel.setText(context.categoryName(item.getCategoryId())
                + " · " + UiSupport.tradeTypeLabel(item.getTradeType())
                + " · " + UiSupport.conditionLabel(item.getCondition())
                + " · " + item.getStatus().label()
                + " · 发布者 " + ownerName + "（" + credit + "）");

        StringBuilder description = new StringBuilder();
        description.append(item.getDescription().isEmpty() ? "（发布者没有填写描述）" : item.getDescription());
        if (!item.getTags().isEmpty()) {
            description.append("\n\n标签：").append(String.join("、", item.getTags()));
        }
        description.append("\n发布时间：").append(item.getCreatedAt() == null
                ? "-" : item.getCreatedAt().format(TIME));
        description.append("\n收藏人数：").append(item.getFavoriteCount());
        descriptionArea.setText(description.toString());
        descriptionArea.setCaretPosition(0);
        loadMessages(item);
        updateButtons(item);
    }

    private void loadMessages(Item item) {
        StringBuilder text = new StringBuilder();
        List<ItemMessage> messages = context.messageService().listByItem(item.getId());
        if (messages.isEmpty()) {
            text.append("还没有人留言，有疑问可以直接问发布者。");
        }
        for (ItemMessage message : messages) {
            text.append(context.userName(message.getFromUserId()))
                    .append("：")
                    .append(message.getContent())
                    .append("（")
                    .append(message.getCreatedAt() == null ? "-" : message.getCreatedAt().format(TIME))
                    .append("）\n");
        }
        messageArea.setText(text.toString());
        messageArea.setCaretPosition(0);
        boolean mine = item.getOwnerId() == context.userId();
        messageButton.setEnabled(!mine);
        messageField.setEnabled(!mine);
        messageField.setToolTipText(mine ? "不能给自己发布的物品留言" : "向发布者提问，例如成色、交接地点");
    }

    private void updateButtons(Item item) {
        boolean loggedIn = context.currentUser() != null;
        if (item == null) {
            favoriteButton.setEnabled(false);
            requestButton.setEnabled(false);
            favoriteButton.setText("收藏");
            return;
        }
        boolean mine = item.getOwnerId() == context.userId();
        boolean favorite = context.itemService().favoriteCount(item.getId()) >= 0
                && isFavorite(item.getId());
        favoriteButton.setEnabled(loggedIn && !mine);
        favoriteButton.setText(favorite ? "取消收藏" : "收藏");
        requestButton.setEnabled(loggedIn && !mine && item.getStatus() == ItemStatus.ON_SALE);
        requestButton.setText(item.getStatus() == ItemStatus.ON_SALE ? "申请流转" : "当前不可申请");
    }

    private boolean isFavorite(long itemId) {
        for (Item item : context.itemService().favorites(context.userId())) {
            if (item.getId() == itemId) {
                return true;
            }
        }
        return false;
    }

    private void toggleFavorite() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        final boolean currentlyFavorite = isFavorite(item.getId());
        UiSupport.run(this, currentlyFavorite ? "已取消收藏" : "已加入收藏", () -> {
            if (currentlyFavorite) {
                context.itemService().unfavorite(context.userId(), item.getId());
            } else {
                context.itemService().favorite(context.userId(), item.getId());
            }
            context.events().publish(AppEvent.FAVORITES_CHANGED);
            showDetail();
        });
    }

    private void requestExchange() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        String message = UiSupport.input(this, "申请流转",
                "给发布者留句话（说明希望的交接时间/地点，可留空）：");
        if (message == null) {
            return;
        }
        UiSupport.run(this, "申请已提交，等待发布者确认", () -> {
            context.exchangeService().request(context.userId(), item.getId(), message);
            context.events().publish(AppEvent.EXCHANGES_CHANGED);
            if (navigator != null) {
                navigator.showExchanges();
            }
        });
    }

    private void sendMessage() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        final String content = messageField.getText().trim();
        UiSupport.run(this, "留言已发送", () -> {
            context.messageService().send(context.userId(), item.getId(), content);
            messageField.setText("");
            context.events().publish(AppEvent.MESSAGES_CHANGED);
            loadMessages(item);
        });
    }

    private Item selectedItem() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先在左侧列表选择一件物品");
            return null;
        }
        return model.itemAt(table.convertRowIndexToModel(row));
    }

    private static String emptyToNull(String text) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static BigDecimal parsePrice(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new ValidationException("价格区间必须是数字：" + trimmed);
        }
    }
}
