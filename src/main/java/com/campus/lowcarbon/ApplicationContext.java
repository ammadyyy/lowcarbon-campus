package com.campus.lowcarbon;

import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ExportService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.UserService;

/**
 * 应用上下文（迭代四重构新增）：把全部服务装配一次，界面、控制台、演示脚本共用。
 * <p>
 * 重构前 {@code LoginFrame}、{@code ConsoleApp}、{@code DemoRunner} 各自吃 3~6 个服务参数，
 * 每加一个服务就要改三处构造调用；现在只有 {@code App} 负责装配，其余角色只依赖本类。
 * 这同时是"依赖注入 + 参数对象"两种手法的合并：新增服务只改装配点，不改调用方。
 * </p>
 */
public final class ApplicationContext {

    private final UserService userService;
    private final ItemService itemService;
    private final CategoryService categoryService;
    private final ExchangeService exchangeService;
    private final ReviewService reviewService;
    private final MessageService messageService;
    private final StatisticsService statisticsService;
    private final ExportService exportService;

    public ApplicationContext(UserService userService,
                              ItemService itemService,
                              CategoryService categoryService,
                              ExchangeService exchangeService,
                              ReviewService reviewService,
                              MessageService messageService,
                              StatisticsService statisticsService,
                              ExportService exportService) {
        this.userService = userService;
        this.itemService = itemService;
        this.categoryService = categoryService;
        this.exchangeService = exchangeService;
        this.reviewService = reviewService;
        this.messageService = messageService;
        this.statisticsService = statisticsService;
        this.exportService = exportService;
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

    public StatisticsService statisticsService() {
        return statisticsService;
    }

    public ExportService exportService() {
        return exportService;
    }
}
