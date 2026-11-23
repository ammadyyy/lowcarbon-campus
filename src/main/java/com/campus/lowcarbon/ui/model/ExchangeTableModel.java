package com.campus.lowcarbon.ui.model;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

import com.campus.lowcarbon.domain.ExchangeRecord;

/** 流转记录表格模型（收到的申请 / 我发起的申请共用）。 */
public final class ExchangeTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "编号", "物品", "申请人", "发布者", "状态", "申请留言", "发起时间", "完成时间"
    };

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private List<ExchangeRecord> records = new ArrayList<ExchangeRecord>();
    private final Function<Long, String> itemTitles;
    private final Function<Long, String> userNames;

    public ExchangeTableModel(Function<Long, String> itemTitles, Function<Long, String> userNames) {
        this.itemTitles = itemTitles;
        this.userNames = userNames;
    }

    public void setRecords(List<ExchangeRecord> records) {
        this.records = records == null ? new ArrayList<ExchangeRecord>() : new ArrayList<ExchangeRecord>(records);
        fireTableDataChanged();
    }

    public List<ExchangeRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public ExchangeRecord recordAt(int row) {
        if (row < 0 || row >= records.size()) {
            return null;
        }
        return records.get(row);
    }

    @Override
    public int getRowCount() {
        return records.size();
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
        ExchangeRecord record = records.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return record.getId();
            case 1:
                return itemTitles.apply(record.getItemId());
            case 2:
                return userNames.apply(record.getRequesterId());
            case 3:
                return userNames.apply(record.getOwnerId());
            case 4:
                return record.getStatus().label();
            case 5:
                return record.getMessage();
            case 6:
                return record.getCreatedAt() == null ? "" : TIME.format(record.getCreatedAt());
            case 7:
                return record.getFinishedAt() == null ? "" : TIME.format(record.getFinishedAt());
            default:
                return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 ? Long.class : String.class;
    }

    /** 便于测试：把 Map 包成查表函数。 */
    public static Function<Long, String> lookup(final Map<Long, String> values, final String prefix) {
        return id -> {
            String value = values.get(id);
            return value == null ? prefix + id : value;
        };
    }
}
