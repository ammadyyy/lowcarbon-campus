package com.campus.lowcarbon.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.DecimalFormat;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.ui.AppEvent;
import com.campus.lowcarbon.ui.Refreshable;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;

/** 个人中心：查看账号信息与信用分，维护联系方式、修改密码。 */
public final class ProfilePanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;
    private static final DecimalFormat SCORE_FORMAT = new DecimalFormat("0.0");

    private final UiContext context;
    private final JLabel usernameLabel = new JLabel();
    private final JLabel roleLabel = new JLabel();
    private final JLabel creditLabel = new JLabel();
    private final JLabel reviewLabel = new JLabel();
    private final JTextField contactField = new JTextField(18);
    private final JPasswordField oldPasswordField = new JPasswordField(14);
    private final JPasswordField newPasswordField = new JPasswordField(14);
    private final JPasswordField confirmPasswordField = new JPasswordField(14);

    public ProfilePanel(UiContext context) {
        this.context = context;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JLabel title = new JLabel("个人中心");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        add(title, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createTitledBorder("账号信息"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        addRow(content, c, 0, "用户名", usernameLabel);
        addRow(content, c, 1, "角色", roleLabel);
        addRow(content, c, 2, "信用分", creditLabel);
        addRow(content, c, 3, "收到的评价", reviewLabel);

        c.gridx = 0;
        c.gridy = 4;
        content.add(new JLabel("联系方式"), c);
        c.gridx = 1;
        content.add(contactField, c);
        c.gridx = 2;
        JButton saveContact = new JButton("保存");
        saveContact.addActionListener(event -> saveContact());
        content.add(saveContact, c);
        c.gridx = 3;
        JLabel contactTip = new JLabel("手机号/微信号，方便同学联系你交接");
        contactTip.setForeground(Color.GRAY);
        content.add(contactTip, c);

        JPanel passwordPanel = new JPanel(new GridBagLayout());
        passwordPanel.setBorder(BorderFactory.createTitledBorder("修改密码（8-64 位，需含字母和数字）"));
        GridBagConstraints p = new GridBagConstraints();
        p.insets = new Insets(5, 8, 5, 8);
        p.anchor = GridBagConstraints.WEST;
        addRow(passwordPanel, p, 0, "原密码", oldPasswordField);
        addRow(passwordPanel, p, 1, "新密码", newPasswordField);
        addRow(passwordPanel, p, 2, "确认新密码", confirmPasswordField);
        p.gridx = 1;
        p.gridy = 3;
        JButton change = new JButton("修改密码");
        change.addActionListener(event -> changePassword());
        passwordPanel.add(change, p);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.add(passwordPanel, BorderLayout.NORTH);
        JLabel tip = new JLabel("提示：信用分由评价累计（初始 100，范围 0-100），管理员也可以手动调整。");
        tip.setForeground(Color.GRAY);
        JPanel tipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tipRow.add(tip);
        bottom.add(tipRow, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.add(content, BorderLayout.NORTH);
        wrapper.add(bottom, BorderLayout.CENTER);
        add(wrapper, BorderLayout.CENTER);

        context.events().subscribe(event -> {
            if (event == AppEvent.USER_CHANGED || event == AppEvent.REVIEWS_CHANGED) {
                refresh();
            }
        });
        refresh();
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridx = 0;
        c.gridy = row;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        panel.add(field, c);
    }

    @Override
    public void refresh() {
        try {
            User user = context.userService().requireUser(context.userId());
            usernameLabel.setText(user.getUsername());
            roleLabel.setText(user.getRole().label());
            creditLabel.setText(String.valueOf(user.getCreditScore()));
            creditLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
            creditLabel.setForeground(new Color(0x2E, 0x6B, 0x3E));
            double average = context.reviewService().averageOf(context.userId());
            int count = context.reviewService().countOf(context.userId());
            reviewLabel.setText(count + " 条"
                    + (count == 0 ? "" : "，平均 " + SCORE_FORMAT.format(average) + " 星"));
            contactField.setText(user.getContact());
        } catch (RuntimeException ex) {
            creditLabel.setText("加载失败：" + ex.getMessage());
        }
    }

    private void saveContact() {
        boolean ok = UiSupport.run(this, "联系方式已保存", () -> {
            context.userService().updateContact(context.userId(), contactField.getText());
            context.events().publish(AppEvent.USER_CHANGED);
        });
        if (ok) {
            refresh();
        }
    }

    private void changePassword() {
        String oldPassword = new String(oldPasswordField.getPassword());
        String newPassword = new String(newPasswordField.getPassword());
        String confirm = new String(confirmPasswordField.getPassword());
        if (!newPassword.equals(confirm)) {
            UiSupport.error(this, "两次输入的新密码不一致");
            return;
        }
        boolean ok = UiSupport.run(this, "密码已修改，下次登录请使用新密码", () -> {
            context.userService().changePassword(context.userId(), oldPassword, newPassword);
        });
        if (ok) {
            oldPasswordField.setText("");
            newPasswordField.setText("");
            confirmPasswordField.setText("");
        }
    }
}
