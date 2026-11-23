package com.campus.lowcarbon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.UserService;

/** 登录/注册窗口：登录成功后打开主窗口。 */
public final class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final UserService userService;
    private final ItemService itemService;
    private final CategoryService categoryService;
    private final ExchangeService exchangeService;
    private final ReviewService reviewService;
    private final MessageService messageService;

    private final JTextField loginName = new JTextField(16);
    private final JPasswordField loginPassword = new JPasswordField(16);
    private final JTextField registerName = new JTextField(16);
    private final JPasswordField registerPassword = new JPasswordField(16);
    private final JPasswordField registerConfirm = new JPasswordField(16);
    private final JTextField registerContact = new JTextField(16);

    public LoginFrame(UserService userService,
                      ItemService itemService,
                      CategoryService categoryService,
                      ExchangeService exchangeService,
                      ReviewService reviewService,
                      MessageService messageService) {
        this.userService = userService;
        this.itemService = itemService;
        this.categoryService = categoryService;
        this.exchangeService = exchangeService;
        this.reviewService = reviewService;
        this.messageService = messageService;

        setTitle("低碳校园资源循环流转系统 - 登录");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildBanner(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);

        pack();
        setMinimumSize(new java.awt.Dimension(520, 420));
        setLocationRelativeTo(null);
    }

    private JPanel buildBanner() {
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(new Color(0x2E, 0x6B, 0x3E));
        banner.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("低碳校园 · 资源循环流转");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
        JLabel subtitle = new JLabel("把闲置留给需要的人 —— 教材 / 数码 / 文体 / 生活物资");
        subtitle.setForeground(new Color(0xD8, 0xEF, 0xDD));
        subtitle.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));

        JPanel texts = new JPanel(new BorderLayout());
        texts.setOpaque(false);
        texts.add(title, BorderLayout.NORTH);
        texts.add(subtitle, BorderLayout.SOUTH);
        banner.add(texts, BorderLayout.WEST);
        return banner;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("登录", buildLoginPanel());
        tabs.addTab("注册新账号", buildRegisterPanel());
        return tabs;
    }

    private JPanel buildLoginPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("用户名"), c);
        c.gridx = 1;
        form.add(loginName, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(new JLabel("密码"), c);
        c.gridx = 1;
        form.add(loginPassword, c);

        JButton loginButton = new JButton("登录");
        loginButton.addActionListener(event -> doLogin());
        getRootPane().setDefaultButton(loginButton);

        JButton hintButton = new JButton("用管理员演示账号填充");
        hintButton.addActionListener(event -> {
            loginName.setText("admin");
            loginPassword.setText("admin123");
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(loginButton);
        buttons.add(hintButton);

        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        form.add(buttons, c);

        c.gridy = 3;
        JLabel tip = new JLabel("普通账号请先注册；管理员账号由系统内置（admin / admin123）");
        tip.setForeground(Color.GRAY);
        tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        form.add(tip, c);
        return form;
    }

    private JPanel buildRegisterPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 30, 16, 30));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        addRow(form, c, 0, "用户名", registerName, "3~20 位字母/数字/下划线");
        addRow(form, c, 1, "密码", registerPassword, "8~64 位，需同时含字母与数字");
        addRow(form, c, 2, "确认密码", registerConfirm, "");
        addRow(form, c, 3, "联系方式", registerContact, "手机号或微信，可空");

        JButton registerButton = new JButton("注册并登录");
        registerButton.addActionListener(event -> doRegister());

        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(registerButton, c);
        return form;
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label,
                        java.awt.Component field, String hint) {
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        form.add(field, c);
        if (!hint.isEmpty()) {
            c.gridx = 2;
            JLabel tip = new JLabel(hint);
            tip.setForeground(Color.GRAY);
            tip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
            form.add(tip, c);
        }
    }

    private void doLogin() {
        final String username = loginName.getText().trim();
        final String password = new String(loginPassword.getPassword());
        UiSupport.run(this, null, () -> openMain(userService.login(username, password)));
    }

    private void doRegister() {
        final String username = registerName.getText().trim();
        final String password = new String(registerPassword.getPassword());
        final String confirm = new String(registerConfirm.getPassword());
        if (!password.equals(confirm)) {
            UiSupport.error(this, "两次输入的密码不一致");
            return;
        }
        final String contact = registerContact.getText().trim();
        UiSupport.run(this, "注册成功，正在进入系统", () -> {
            User user = userService.register(username, password, contact);
            openMain(user);
        });
    }

    private void openMain(User user) {
        UiContext context = new UiContext(userService, itemService, categoryService,
                exchangeService, reviewService, messageService, user);
        MainFrame frame = new MainFrame(context);
        frame.setVisible(true);
        dispose();
        UiSupport.info(frame, "欢迎回来，" + user.getUsername() + "（信用分 " + user.getCreditScore() + "）");
    }
}
