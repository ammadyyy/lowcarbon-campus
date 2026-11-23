package com.campus.lowcarbon.ui;

/** 需要"重新拉一次数据"的面板：主窗口在切换标签页时统一调用。 */
public interface Refreshable {

    void refresh();
}
