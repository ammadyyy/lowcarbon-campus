package com.campus.lowcarbon.ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.UserService;

/**
 * 界面上下文：把服务层与"当前登录用户"打包传递给各个面板。
 * <p>
 * 面板只依赖本类，不直接 new 服务；退出登录时重建上下文即可，
 * 也便于将来把界面换成 Web 时复用同一套服务。
 * </p>
 */
public final class UiContext {

    private final UserService userService;
    private final ItemService itemService;
    private final CategoryService categoryService;
    private final ExchangeService exchangeService;
    private final ReviewService reviewService;
    private final MessageService messageService;
    private final AppEventBus eventBus = new AppEventBus();

    private User currentUser;
    private Map<Long, String> categoryNames = new HashMap<Long, String>();

    public UiContext(UserService userService,
                     ItemService itemService,
                     CategoryService categoryService,
                     ExchangeService exchangeService,
                     ReviewService reviewService,
                     MessageService messageService,
                     User currentUser) {
        this.userService = userService;
        this.itemService = itemService;
        this.categoryService = categoryService;
        this.exchangeService = exchangeService;
        this.reviewService = reviewService;
        this.messageService = messageService;
        this.currentUser = currentUser;
        reloadCategories();
    }

    public void reloadCategories() {
        Map<Long, String> names = new HashMap<Long, String>();
        List<Category> categories;
        try {
            categories = categoryService.listAll();
        } catch (RuntimeException ex) {
            categories = categoryService.listEnabled();
        }
        for (Category category : categories) {
            names.put(category.getId(), category.getName());
        }
        this.categoryNames = names;
    }

    public UserService userService() {
        return userService;
    }

    public ItemService itemService() {
        return itemService;
    }

    public CategoryService categoryService() {
        return categoryService;
    }

    public ExchangeService exchangeService() {
        return exchangeService;
    }

    public ReviewService reviewService() {
        return reviewService;
    }

    public MessageService messageService() {
        return messageService;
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
            currentUser = userService.requireUser(currentUser.getId());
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
            return userService.requireUser(userId).getUsername();
        } catch (RuntimeException ex) {
            return "用户#" + userId;
        }
    }

    public String itemTitle(long itemId) {
        try {
            return itemService.requireItem(itemId).getTitle();
        } catch (RuntimeException ex) {
            return "物品#" + itemId;
        }
    }

    /** 价格展示：整数不带小数，其余保留两位。 */
    public static String money(BigDecimal price) {
        if (price == null) {
            return "-";
        }
        if (price.stripTrailingZeros().scale() <= 0) {
            return price.stripTrailingZeros().toPlainString() + " 元";
        }
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + " 元";
    }
}
