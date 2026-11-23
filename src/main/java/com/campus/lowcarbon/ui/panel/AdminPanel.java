package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.model.ItemTableModel;
import com.campus.lowcarbon.ui.model.UserTableModel;

/**
 * 管理员后台：用户管理（封禁/解封/调整信用分）、物品管理（强制下架）、分类维护。
 * <p>所有写操作仍然走 Service 层，管理员权限在服务层二次校验。</p>
 */
public final class AdminPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final UiContext context;
    private final UserTableModel userModel = new UserTableModel();
    private final JTable userTable;
    private final ItemTableModel itemModel;
    private final JTable itemTable;
    private final DefaultTableModel categoryModel;
    private final JTable categoryTable;
    private final JComboBox<String> itemStatusBox = new JComboBox<String>(
            new String[] { "全部状态", "在架", "交易中", "已下架", "已完成" });
    private final JLabel userSummary = new JLabel();
    private final JLabel itemSummary = new JLabel();
    private final List<Category> categories = new ArrayList<Category>();

    public AdminPanel(UiContext context) {
        this.context = context;
        this.userTable = UiSupport.table(userModel);
        this.itemModel = new ItemTableModel(context.categoryNames());
        this.itemTable = UiSupport.table(itemModel);
        this.categoryModel = new DefaultTableModel(
                new Object[] { "编号", "名称", "描述", "排序", "状态" }, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.categoryTable = UiSupport.table(categoryModel);

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("用户管理", buildUserTab());
        tabs.addTab("物品管理", buildItemTab());
        tabs.addTab("分类维护", buildCategoryTab());
        add(tabs, BorderLayout.CENTER);

        context.events().subscribe(event -> {
            if (event == AppEvent.ITEMS_CHANGED || event == AppEvent.USER_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    private JPanel buildUserTab() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(button("封禁账号", () -> setBanned(true)));
        buttons.add(button("解除封禁", () -> setBanned(false)));
        buttons.add(button("调整信用分", this::adjustCredit));
        userSummary.setForeground(Color.GRAY);
        buttons.add(userSummary);
        panel.add(buttons, BorderLayout.NORTH);
        JScrollPane scrollPane = UiSupport.scroll(userTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("全部注册用户"));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildItemTab() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(new JLabel("状态"));
        buttons.add(itemStatusBox);
        itemStatusBox.addActionListener(event -> loadItems());
        buttons.add(button("强制下架", this::forceOffShelf));
        JLabel tip = new JLabel("违规物品强制下架后不再出现在检索结果中，发布者可在「我的物品」看到记录。");
        tip.setForeground(new Color(0x88, 0x44, 0x00));
        buttons.add(tip);
        itemSummary.setForeground(Color.GRAY);
        buttons.add(itemSummary);
        panel.add(buttons, BorderLayout.NORTH);
        JScrollPane scrollPane = UiSupport.scroll(itemTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("全部物品（含下架与已完成）"));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCategoryTab() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(button("新增分类", () -> editCategory(null)));
        buttons.add(button("修改分类", () -> {
            Category category = selectedCategory();
            if (category != null) {
                editCategory(category);
            }
        }));
        buttons.add(button("启用/停用", this::toggleCategory));
        JLabel tip = new JLabel("停用后发布页不再显示该分类，已发布的物品不受影响。");
        tip.setForeground(Color.GRAY);
        buttons.add(tip);
        panel.add(buttons, BorderLayout.NORTH);
        JScrollPane scrollPane = UiSupport.scroll(categoryTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("物品分类"));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    @Override
    public void refresh() {
        loadUsers();
        loadItems();
        loadCategories();
    }

    private void loadUsers() {
        try {
            List<User> users = context.userService().listAll();
            userModel.setUsers(users);
            long banned = users.stream().filter(User::isBanned).count();
            userSummary.setText("共 " + users.size() + " 个账号，其中封禁 " + banned + " 个");
        } catch (RuntimeException ex) {
            userSummary.setText("加载失败：" + ex.getMessage());
        }
    }

    private void loadItems() {
        try {
            List<Item> items;
            int index = itemStatusBox.getSelectedIndex();
            if (index <= 0) {
                items = new ArrayList<Item>();
                for (ItemStatus status : ItemStatus.values()) {
                    items.addAll(context.itemService().search(com.campus.lowcarbon.dao.ItemQuery
                            .builder().status(status).limit(200).build()));
                }
            } else {
                ItemStatus status = ItemStatus.values()[index - 1];
                items = context.itemService().search(com.campus.lowcarbon.dao.ItemQuery
                        .builder().status(status).limit(200).build());
            }
            itemModel.setItems(items);
            itemSummary.setText("共 " + items.size() + " 件");
        } catch (RuntimeException ex) {
            itemSummary.setText("加载失败：" + ex.getMessage());
        }
    }

    private void loadCategories() {
        try {
            categories.clear();
            categories.addAll(context.categoryService().listAll());
            categoryModel.setRowCount(0);
            for (Category category : categories) {
                categoryModel.addRow(new Object[] {
                        category.getId(), category.getName(), category.getDescription(),
                        category.getSortOrder(), category.isEnabled() ? "启用" : "停用" });
            }
        } catch (RuntimeException ex) {
            UiSupport.error(this, "加载分类失败：" + ex.getMessage());
        }
    }

    private User selectedUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先选择一个用户");
            return null;
        }
        return userModel.userAt(userTable.convertRowIndexToModel(row));
    }

    private void setBanned(boolean banned) {
        User user = selectedUser();
        if (user == null) {
            return;
        }
        if (!UiSupport.confirm(this, (banned ? "封禁" : "解封") + "账号「" + user.getUsername() + "」？")) {
            return;
        }
        UiSupport.run(this, banned ? "账号已封禁" : "账号已解封", () -> {
            context.userService().setBanned(user.getId(), banned);
            context.events().publish(AppEvent.USER_CHANGED);
            loadUsers();
        });
    }

    private void adjustCredit() {
        User user = selectedUser();
        if (user == null) {
            return;
        }
        String input = UiSupport.input(this, "调整信用分",
                "用户「" + user.getUsername() + "」当前信用分 " + user.getCreditScore()
                        + "。\n请输入增减值（例如 -5 或 10）：");
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        final int delta;
        try {
            delta = Integer.parseInt(input.trim());
        } catch (NumberFormatException ex) {
            UiSupport.error(this, "请输入整数");
            return;
        }
        UiSupport.run(this, "信用分已调整", () -> {
            context.userService().adjustCredit(user.getId(), delta);
            context.events().publish(AppEvent.USER_CHANGED);
            loadUsers();
        });
    }

    private Item selectedItem() {
        int row = itemTable.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先选择一件物品");
            return null;
        }
        return itemModel.itemAt(itemTable.convertRowIndexToModel(row));
    }

    private void forceOffShelf() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        if (item.getStatus() == ItemStatus.OFF_SHELF) {
            UiSupport.info(this, "该物品已经是下架状态");
            return;
        }
        if (item.getStatus() == ItemStatus.COMPLETED) {
            UiSupport.info(this, "已完成的物品不能再下架");
            return;
        }
        if (!UiSupport.confirm(this, "强制下架「" + item.getTitle() + "」？")) {
            return;
        }
        UiSupport.run(this, "已强制下架", () -> {
            context.itemService().forceOffShelf(context.userId(), item.getId());
            context.events().publish(AppEvent.ITEMS_CHANGED);
            loadItems();
        });
    }

    private Category selectedCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0) {
            UiSupport.info(this, "请先选择一个分类");
            return null;
        }
        int modelRow = categoryTable.convertRowIndexToModel(row);
        return modelRow >= 0 && modelRow < categories.size() ? categories.get(modelRow) : null;
    }

    private void editCategory(Category existing) {
        JTextField nameField = new JTextField(existing == null ? "" : existing.getName(), 16);
        JTextField descField = new JTextField(existing == null ? "" : existing.getDescription(), 16);
        JTextField orderField = new JTextField(
                String.valueOf(existing == null ? 100 : existing.getSortOrder()), 6);
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("分类名称"));
        form.add(nameField);
        form.add(new JLabel("描述"));
        form.add(descField);
        form.add(new JLabel("排序值（小的在前）"));
        form.add(orderField);
        int result = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "新增分类" : "修改分类", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        final int sortOrder;
        try {
            sortOrder = Integer.parseInt(orderField.getText().trim());
        } catch (NumberFormatException ex) {
            UiSupport.error(this, "排序值必须是整数");
            return;
        }
        UiSupport.run(this, "分类已保存", () -> {
            if (existing == null) {
                context.categoryService().create(nameField.getText(), descField.getText(), sortOrder);
            } else {
                context.categoryService().update(existing.getId(), nameField.getText(),
                        descField.getText(), sortOrder, existing.isEnabled());
            }
            context.reloadCategories();
            context.events().publish(AppEvent.ITEMS_CHANGED);
            loadCategories();
        });
    }

    private void toggleCategory() {
        Category category = selectedCategory();
        if (category == null) {
            return;
        }
        final boolean target = !category.isEnabled();
        UiSupport.run(this, target ? "分类已启用" : "分类已停用", () -> {
            context.categoryService().setEnabled(category.getId(), target);
            context.reloadCategories();
            context.events().publish(AppEvent.ITEMS_CHANGED);
            loadCategories();
        });
    }
}
