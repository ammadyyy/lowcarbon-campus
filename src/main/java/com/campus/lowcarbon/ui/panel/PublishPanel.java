package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemCondition;
import com.campus.lowcarbon.domain.TradeType;
import com.campus.lowcarbon.service.ItemDraft;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.MainNavigator;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;

/**
 * 发布 / 编辑闲置物品。
 * <p>同一个面板承担"新建"和"编辑"两种模式，编辑时由 {@link #startEdit(Item)} 切换。</p>
 */
public final class PublishPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final JComboBox<Category> categoryBox = new JComboBox<Category>();
    private final JComboBox<TradeType> tradeTypeBox = new JComboBox<TradeType>(TradeType.values());
    private final JComboBox<ItemCondition> conditionBox =
            new JComboBox<ItemCondition>(ItemCondition.values());
    private final JTextField titleField = new JTextField(24);
    private final JTextField priceField = new JTextField(10);
    private final JTextField tagsField = new JTextField(24);
    private final JTextArea descriptionArea = new JTextArea(7, 34);
    private final JLabel modeLabel = new JLabel("新建物品");
    private final JButton submitButton = new JButton("发布");
    private final JButton cancelButton = new JButton("清空重填");

    private Item editing;

    public PublishPanel(UiContext context, MainNavigator navigator) {
        this.context = context;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        add(buildForm(), BorderLayout.NORTH);

        submitButton.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> clear());

        context.events().subscribe(event -> {
            if (event == AppEvent.ITEMS_CHANGED) {
                refreshCategories();
            }
        });
        refresh();
    }

    private JPanel buildForm() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        modeLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        head.add(modeLabel);
        JLabel tip = new JLabel("（标题 1-50 字，描述不超过 500 字，最多 5 个标签，每个不超过 12 字）");
        tip.setForeground(Color.GRAY);
        head.add(tip);
        wrapper.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("物品信息"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("分类"), c);
        c.gridx = 1;
        categoryBox.setPreferredSize(new java.awt.Dimension(180, 26));
        form.add(categoryBox, c);
        c.gridx = 2;
        form.add(new JLabel("流转方式"), c);
        c.gridx = 3;
        tradeTypeBox.setPreferredSize(new java.awt.Dimension(120, 26));
        form.add(tradeTypeBox, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(new JLabel("标题"), c);
        c.gridx = 1;
        c.gridwidth = 3;
        form.add(titleField, c);
        c.gridwidth = 1;

        c.gridx = 0;
        c.gridy = 2;
        form.add(new JLabel("价格（元）"), c);
        c.gridx = 1;
        form.add(priceField, c);
        c.gridx = 2;
        form.add(new JLabel("成色"), c);
        c.gridx = 3;
        form.add(conditionBox, c);

        c.gridx = 0;
        c.gridy = 3;
        form.add(new JLabel("标签"), c);
        c.gridx = 1;
        c.gridwidth = 3;
        form.add(tagsField, c);
        c.gridwidth = 1;

        c.gridx = 0;
        c.gridy = 4;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("描述"), c);
        c.gridx = 1;
        c.gridwidth = 3;
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new java.awt.Dimension(460, 140));
        form.add(descriptionScroll, c);

        wrapper.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(submitButton);
        buttons.add(cancelButton);
        JLabel hint = new JLabel("赠送类物品价格填 0；交换类在描述里写清希望换什么。");
        hint.setForeground(Color.GRAY);
        buttons.add(hint);
        wrapper.add(buttons, BorderLayout.SOUTH);
        return wrapper;
    }

    @Override
    public void refresh() {
        refreshCategories();
        if (editing != null) {
            Item fresh;
            try {
                fresh = context.itemService().requireItem(editing.getId());
            } catch (RuntimeException ex) {
                clear();
                return;
            }
            if (fresh.getStatus() == com.campus.lowcarbon.domain.ItemStatus.LOCKED
                    || fresh.getStatus() == com.campus.lowcarbon.domain.ItemStatus.COMPLETED) {
                UiSupport.info(this, "该物品正在交易或已完成，不能继续编辑");
                clear();
                return;
            }
            editing = fresh;
            fill(fresh);
        }
    }

    private void refreshCategories() {
        Object selected = categoryBox.getSelectedItem();
        long selectedId = selected instanceof Category ? ((Category) selected).getId() : -1L;
        categoryBox.removeAllItems();
        for (Category category : context.categoryService().listEnabled()) {
            categoryBox.addItem(category);
        }
        if (selectedId > 0) {
            for (int i = 0; i < categoryBox.getItemCount(); i++) {
                if (categoryBox.getItemAt(i).getId() == selectedId) {
                    categoryBox.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (categoryBox.getItemCount() > 0 && categoryBox.getSelectedIndex() < 0) {
            categoryBox.setSelectedIndex(0);
        }
    }

    /** 进入编辑模式（由"我的物品"面板跳转而来）。 */
    public void startEdit(Item item) {
        this.editing = item;
        modeLabel.setText("编辑物品 #" + item.getId());
        submitButton.setText("保存修改");
        cancelButton.setText("取消编辑");
        fill(item);
    }

    private void fill(Item item) {
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            if (categoryBox.getItemAt(i).getId() == item.getCategoryId()) {
                categoryBox.setSelectedIndex(i);
                break;
            }
        }
        tradeTypeBox.setSelectedItem(item.getTradeType());
        conditionBox.setSelectedItem(item.getCondition());
        titleField.setText(item.getTitle());
        priceField.setText(item.getPrice().toPlainString());
        tagsField.setText(String.join(",", item.getTags()));
        descriptionArea.setText(item.getDescription());
    }

    private void submit() {
        final ItemDraft draft;
        try {
            Category category = (Category) categoryBox.getSelectedItem();
            if (category == null) {
                UiSupport.error(this, "请先让管理员创建至少一个物品分类");
                return;
            }
            draft = ItemDraft.builder()
                    .categoryId(category.getId())
                    .title(titleField.getText())
                    .description(descriptionArea.getText())
                    .price(priceField.getText().trim().isEmpty()
                            ? BigDecimal.ZERO : new BigDecimal(priceField.getText().trim()))
                    .tradeType((TradeType) tradeTypeBox.getSelectedItem())
                    .condition((ItemCondition) conditionBox.getSelectedItem())
                    .tags(tagsField.getText())
                    .build();
        } catch (NumberFormatException ex) {
            UiSupport.error(this, "价格必须是数字，例如 25 或 25.50");
            return;
        } catch (RuntimeException ex) {
            UiSupport.error(this, ex.getMessage());
            return;
        }

        final Item target = editing;
        boolean ok = UiSupport.run(this, target == null ? "发布成功" : "修改已保存", () -> {
            if (target == null) {
                context.itemService().publish(context.userId(), draft);
            } else {
                context.itemService().update(context.userId(), target.getId(), draft);
            }
            context.events().publish(AppEvent.ITEMS_CHANGED);
        });
        if (ok) {
            clear();
        }
    }

    private void clear() {
        editing = null;
        modeLabel.setText("新建物品");
        submitButton.setText("发布");
        cancelButton.setText("清空重填");
        titleField.setText("");
        priceField.setText("");
        tagsField.setText("");
        descriptionArea.setText("");
        if (categoryBox.getItemCount() > 0) {
            categoryBox.setSelectedIndex(0);
        }
        tradeTypeBox.setSelectedItem(TradeType.SELL);
        conditionBox.setSelectedItem(ItemCondition.GOOD);
    }
}
