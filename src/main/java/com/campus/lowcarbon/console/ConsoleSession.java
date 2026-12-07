package com.campus.lowcarbon.console;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

import com.campus.lowcarbon.ApplicationContext;
import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ExportService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.UserService;

/**
 * 控制台会话：命令之间共享的输入输出、当前用户与服务引用。
 * <p>
 * 迭代四重构前，这些能力都以私有方法散落在 {@code ConsoleApp} 里，十几个 if-else 分支共享一个巨型类；
 * 现在拆成会话（状态）+ 命令（行为）两部分：命令只描述"做一件事"，会话负责读写与状态变更。
 * </p>
 */
public final class ConsoleSession {

    private final ApplicationContext application;
    private final BufferedReader reader;
    private User currentUser;
    private boolean running = true;

    public ConsoleSession(ApplicationContext application) {
        this(application, new BufferedReader(new InputStreamReader(System.in)));
    }

    public ConsoleSession(ApplicationContext application, BufferedReader reader) {
        this.application = application;
        this.reader = reader;
    }

    public ApplicationContext application() {
        return application;
    }

    public UserService userService() {
        return application.userService();
    }

    public ItemService itemService() {
        return application.itemService();
    }

    public CategoryService categoryService() {
        return application.categoryService();
    }

    public ExchangeService exchangeService() {
        return application.exchangeService();
    }

    public ReviewService reviewService() {
        return application.reviewService();
    }

    public MessageService messageService() {
        return application.messageService();
    }

    public StatisticsService statisticsService() {
        return application.statisticsService();
    }

    public ExportService exportService() {
        return application.exportService();
    }

    public User currentUser() {
        return currentUser;
    }

    public void login(User user) {
        this.currentUser = user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isRunning() {
        return running;
    }

    /** 结束整个控制台会话（菜单里的"退出"）。 */
    public void quit() {
        this.running = false;
    }

    /** 读一行输入；流结束（EOF）时视为退出，避免测试或管道输入下死循环。 */
    public String read(String prompt) {
        System.out.print(prompt + "：");
        System.out.flush();
        try {
            String line = reader.readLine();
            if (line == null) {
                running = false;
                return "";
            }
            return line.trim();
        } catch (IOException ex) {
            throw new IllegalStateException("读取输入失败", ex);
        }
    }

    public void println(String text) {
        System.out.println(text);
    }

    public void println() {
        System.out.println();
    }

    /** 统一格式打印物品列表（价格/状态/成色/收藏/标签）。 */
    public void showItems(List<Item> items) {
        if (items.isEmpty()) {
            println("（没有符合条件的物品）");
            return;
        }
        println("共 " + items.size() + " 件：");
        for (Item item : items) {
            println("  " + item.summary() + "  成色=" + item.getCondition().label()
                    + " 收藏=" + item.getFavoriteCount() + " 标签=" + item.getTags());
        }
    }

    public void showCategories() {
        List<Category> categories = categoryService().listEnabled();
        println("可选分类：");
        for (Category category : categories) {
            println("  " + category.getId() + ") " + category.getName());
        }
    }

    /** 把 "3" 这样的菜单输入解析成正数编号，非法输入返回 -1（由命令给出提示）。 */
    public long readId(String prompt) {
        String text = read(prompt);
        if (text.isEmpty()) {
            return -1L;
        }
        try {
            long value = Long.parseLong(text);
            return value > 0 ? value : -1L;
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }
}
