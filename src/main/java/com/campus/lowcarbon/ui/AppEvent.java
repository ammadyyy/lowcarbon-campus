package com.campus.lowcarbon.ui;

/** 界面层的"数据已变更"事件类型（观察者模式中的主题）。 */
public enum AppEvent {

    /** 物品新增/修改/上下架/删除。 */
    ITEMS_CHANGED,
    /** 收藏关系变化。 */
    FAVORITES_CHANGED,
    /** 流转记录变化。 */
    EXCHANGES_CHANGED,
    /** 评价提交。 */
    REVIEWS_CHANGED,
    /** 留言提交。 */
    MESSAGES_CHANGED,
    /** 当前用户资料或信用分变化。 */
    USER_CHANGED
}
