package com.campus.lowcarbon.ui.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.swing.table.AbstractTableModel;

import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.ui.UiContext;
import com.campus.lowcarbon.ui.UiSupport;

/**
 * 物品表格模型。
 * <p>单独拆出来是为了能在无界面环境（headless）下用 JUnit 直接断言列值与格式化，
 * 不必启动 Swing 窗口。</p>
 */
public final class ItemTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "编号", "标题", "分类", "价格", "流转方式", "成色", "状态", "收藏"
    };

    private List<Item> items = new ArrayList<Item>();
    private final Map<Long, String> categoryNames;

    public ItemTableModel(Map<Long, String> categoryNames) {
        this.categoryNames = categoryNames;
    }

    public void setItems(List<Item> items) {
        this.items = items == null ? new ArrayList<Item>() : new ArrayList<Item>(items);
        fireTableDataChanged();
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** 取某行对应的实体；行号越界返回 null。 */
    public Item itemAt(int row) {
        if (row < 0 || row >= items.size()) {
            return null;
        }
        return items.get(row);
    }

    @Override
    public int getRowCount() {
        return items.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = items.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return item.getId();
            case 1:
                return item.getTitle();
            case 2:
                String name = categoryNames.get(item.getCategoryId());
                return name == null ? "分类#" + item.getCategoryId() : name;
            case 3:
                return UiContext.money(item.getPrice());
            case 4:
                return UiSupport.tradeTypeLabel(item.getTradeType());
            case 5:
                return UiSupport.conditionLabel(item.getCondition());
            case 6:
                return item.getStatus().label();
            case 7:
                return item.getFavoriteCount();
            default:
                return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        switch (columnIndex) {
            case 0:
                return Long.class;
            case 7:
                return Integer.class;
            default:
                return String.class;
        }
    }
}
