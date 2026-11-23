package com.campus.lowcarbon.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 事件总线（观察者模式）。
 * <p>
 * 一个面板改了数据（例如在"物品广场"收藏了一件物品），只需发布事件，
 * 其它已订阅的面板各自刷新——面板之间不直接持有对方引用，
 * 新增一个订阅者也不用改发布者代码。
 * </p>
 */
public final class AppEventBus {

    private final List<Consumer<AppEvent>> subscribers = new ArrayList<Consumer<AppEvent>>();

    /** 订阅全部事件。 */
    public void subscribe(Consumer<AppEvent> subscriber) {
        if (subscriber != null) {
            subscribers.add(subscriber);
        }
    }

    /** 只订阅某几类事件。 */
    public void subscribe(Consumer<AppEvent> subscriber, AppEvent... events) {
        if (subscriber == null) {
            return;
        }
        final List<AppEvent> watched = new ArrayList<AppEvent>();
        for (AppEvent event : events) {
            watched.add(event);
        }
        subscribe(event -> {
            if (watched.contains(event)) {
                subscriber.accept(event);
            }
        });
    }

    /** 发布事件：订阅者异常只记录，不影响发布方（界面不能因为刷新失败而崩溃）。 */
    public void publish(AppEvent event) {
        for (Consumer<AppEvent> subscriber : new ArrayList<Consumer<AppEvent>>(subscribers)) {
            try {
                subscriber.accept(event);
            } catch (RuntimeException ex) {
                System.err.println("界面刷新失败：" + event + " -> " + ex.getMessage());
            }
        }
    }
}
