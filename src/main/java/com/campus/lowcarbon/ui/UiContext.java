package com.campus.lowcarbon.ui;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.campus.lowcarbon.ApplicationContext;
import com.campus.lowcarbon.common.Money;
import com.campus.lowcarbon.domain.Category;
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
 * 界面上下文：把服务层与"当前登录用户"打包传递给各个面板。
 * <p>
 * 面板只依赖本类，不直接 new 服务；退出登录时重建上下文即可。
 * 迭代四重构：服务引用统一来自 {@link ApplicationContext}，本类只保留"当前用户 + 分类缓存 + 事件总线"，
 * 不再重复持有 8 个服务字段。
 * </p>
 */
public final class UiContext {

    private final ApplicationContext application;
    private final AppEventBus eventBus = new AppEventBus();

    private User currentUser;
    private Map<Long, String> categoryNames = new HashMap<Long, String>();

    public UiContext(ApplicationContext application, User currentUser) {
        this.application = application;
        this.currentUser = currentUser;
        reloadCategories();
    }

    public ApplicationContext application() {
        return application;
    }

    public void reloadCategories() {
        Map<Long, String> names = new HashMap<Long, String>();
        List<Category> categories;
        try {
            categories = categoryService().listAll();
        } catch (RuntimeException ex) {
            categories = categoryService().listEnabled();
        }
        for (Category category : categories) {
            names.put(category.getId(), category.getName());
        }
        this.categoryNames = names;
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

    public AppEventBus events() {
        return eventBus;
    }

    public User currentUser() {
        return currentUser;
    }

    public long userId() {
        return currentUser.getId();
    }

    public boolean isAdmin() {
        return currentUser.isAdmin();
    }

    /** 重新从库里加载当前用户（信用分、封禁状态可能已变化）。 */
    public User reloadCurrentUser() {
        if (currentUser != null && currentUser.isPersisted()) {
            currentUser = userService().requireUser(currentUser.getId());
        }
        return currentUser;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public Map<Long, String> categoryNames() {
        return categoryNames;
    }

    public String categoryName(long categoryId) {
        String name = categoryNames.get(categoryId);
        return name == null ? "分类#" + categoryId : name;
    }

    public String userName(long userId) {
        try {
            return userService().requireUser(userId).getUsername();
        } catch (RuntimeException ex) {
            return "用户#" + userId;
        }
    }

    public String itemTitle(long itemId) {
        try {
            return itemService().requireItem(itemId).getTitle();
        } catch (RuntimeException ex) {
            return "物品#" + itemId;
        }
    }

    /**
     * 价格展示：整数不带小数，其余保留两位。
     * <p>迭代四重构：规则收敛到 {@link Money#format}，界面/控制台/报表只有一份实现。</p>
     */
    public static String money(BigDecimal price) {
        return Money.format(price);
    }
}
