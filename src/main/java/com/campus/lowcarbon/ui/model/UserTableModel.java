package com.campus.lowcarbon.ui.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import com.campus.lowcarbon.domain.User;

/** 用户表格模型（管理员后台用）。 */
public final class UserTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"编号", "用户名", "角色", "信用分", "联系方式", "状态"};

    private List<User> users = new ArrayList<User>();

    public void setUsers(List<User> users) {
        this.users = users == null ? new ArrayList<User>() : new ArrayList<User>(users);
        fireTableDataChanged();
    }

    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    public User userAt(int row) {
        if (row < 0 || row >= users.size()) {
            return null;
        }
        return users.get(row);
    }

    @Override
    public int getRowCount() {
        return users.size();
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
        User user = users.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return user.getId();
            case 1:
                return user.getUsername();
            case 2:
                return user.isAdmin() ? "管理员" : "学生";
            case 3:
                return user.getCreditScore();
            case 4:
                return user.getContact();
            case 5:
                return user.isBanned() ? "已封禁" : "正常";
            default:
                return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 0) {
            return Long.class;
        }
        return columnIndex == 3 ? Integer.class : String.class;
    }
}
