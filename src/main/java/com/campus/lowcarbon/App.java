package com.campus.lowcarbon;

import java.awt.GraphicsEnvironment;

import com.campus.lowcarbon.console.ConsoleApp;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.dao.Database;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.DataSeeder;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ExportService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.UserService;
import com.campus.lowcarbon.ui.LoginFrame;
import com.campus.lowcarbon.ui.UiSupport;

/**
 * 程序入口：装配数据库、DAO、服务与界面。
 * <p>
 * 启动方式（jar 已内置 SQLite 驱动与全部依赖）：
 * </p>
 * <ul>
 *   <li>{@code java -jar lowcarbon-campus-1.0.0.jar}：启动 Swing 界面（主入口）</li>
 *   <li>{@code java -jar lowcarbon-campus-1.0.0.jar demo}：跑无界面的业务演示（答辩用）</li>
 *   <li>{@code java -jar lowcarbon-campus-1.0.0.jar console}：启动控制台版本（命令模式）</li>
 * </ul>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        Database database = Database.getInstance();
        database.initialize();

        DaoFactory factory = new DaoFactory(database);
        UserService userService = new UserService(factory.userDao());
        CategoryService categoryService = new CategoryService(factory.categoryDao());
        ItemService itemService = new ItemService(factory.userDao(), factory.itemDao(), factory.categoryDao());
        ExchangeService exchangeService = new ExchangeService(factory.userDao(), factory.itemDao(),
                factory.exchangeRecordDao());
        ReviewService reviewService = new ReviewService(factory.reviewDao(), factory.exchangeRecordDao(),
                userService);
        MessageService messageService = new MessageService(factory.userDao(), factory.itemDao(),
                factory.itemMessageDao());
        StatisticsService statisticsService = new StatisticsService(factory.itemDao(), factory.userDao(),
                factory.exchangeRecordDao(), factory.reviewDao(), factory.statisticsDao());
        ExportService exportService = new ExportService(factory.itemDao(), factory.userDao(),
                factory.exchangeRecordDao(), statisticsService);

        new DataSeeder(userService, categoryService).bootstrap();

        ApplicationContext context = new ApplicationContext(userService, itemService, categoryService,
                exchangeService, reviewService, messageService, statisticsService, exportService);

        String mode = args.length > 0 ? args[0].toLowerCase() : "gui";
        if ("demo".equals(mode) || "--demo".equals(mode)) {
            System.out.println("数据库文件：" + safePath(database));
            new DemoRunner(context).run();
            return;
        }
        if ("console".equals(mode) || "--console".equals(mode)) {
            System.out.println("数据库文件：" + safePath(database));
            new ConsoleApp(context).start();
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("当前环境没有图形界面，自动切换到控制台版本。");
            System.out.println("数据库文件：" + safePath(database));
            new ConsoleApp(context).start();
            return;
        }
        UiSupport.installLookAndFeel();
        LoginFrame loginFrame = new LoginFrame(context);
        loginFrame.setVisible(true);
    }

    private static String safePath(Database database) {
        return database.getFilePath() == null ? "(内存数据库)" : database.getFilePath().toString();
    }
}
