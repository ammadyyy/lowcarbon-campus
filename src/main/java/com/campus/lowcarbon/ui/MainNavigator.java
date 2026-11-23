package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.domain.Item;

/** 面板发起的页面跳转（由主窗口实现，避免面板直接操作标签页）。 */
public interface MainNavigator {

    /** 跳到"发布闲置"并把该物品填入表单进入编辑模式。 */
    void editItem(Item item);

    /** 跳到"流转中心"。 */
    void showExchanges();
}
