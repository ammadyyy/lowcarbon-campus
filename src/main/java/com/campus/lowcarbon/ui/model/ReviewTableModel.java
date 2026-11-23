package com.campus.lowcarbon.ui.model;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

import com.campus.lowcarbon.domain.Review;

/** 评价表格模型：我收到的评价 / 待评价流转的评分展示都用它。 */
public final class ReviewTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"流转编号", "评分", "评价人", "评价内容", "评价时间"};

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private List<Review> reviews = new ArrayList<Review>();
    private final Function<Long, String> userNames;

    public ReviewTableModel(Function<Long, String> userNames) {
        this.userNames = userNames;
    }

    public void setReviews(List<Review> reviews) {
        this.reviews = reviews == null ? new ArrayList<Review>() : new ArrayList<Review>(reviews);
        fireTableDataChanged();
    }

    public List<Review> getReviews() {
        return Collections.unmodifiableList(reviews);
    }

    public Review reviewAt(int row) {
        if (row < 0 || row >= reviews.size()) {
            return null;
        }
        return reviews.get(row);
    }

    @Override
    public int getRowCount() {
        return reviews.size();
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
        Review review = reviews.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return review.getRecordId();
            case 1:
                return stars(review.getScore());
            case 2:
                return userNames.apply(review.getRaterId());
            case 3:
                return review.getComment();
            case 4:
                return review.getCreatedAt() == null ? "" : TIME.format(review.getCreatedAt());
            default:
                return "";
        }
    }

    /** 分数渲染成星星，界面上一眼能看出好坏。 */
    public static String stars(int score) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            builder.append(i < score ? '★' : '☆');
        }
        return builder.toString();
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 ? Long.class : String.class;
    }
}
