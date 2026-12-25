package com.fiscalis.ui.components;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.Node;

import java.util.function.Function;

/** Helpers to build table columns from simple getters (text, right-aligned numbers, or a node). */
public final class Tables {

    private Tables() { }

    public static <T> TableColumn<T, String> text(String title, Function<T, String> getter) {
        TableColumn<T, String> col = new TableColumn<>(title.toUpperCase());
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        return col;
    }

    public static <T> TableColumn<T, String> numeric(String title, Function<T, String> getter) {
        TableColumn<T, String> col = text(title, getter);
        col.getStyleClass().add("numeric-cell");
        col.setCellFactory(c -> {
            TableCell<T, String> cell = new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : item);
                }
            };
            cell.getStyleClass().add("numeric-cell");
            return cell;
        });
        return col;
    }

    /** Column that shows a node per row (pills, action buttons). Not sortable. */
    public static <T> TableColumn<T, String> node(String title, Function<T, Node> builder) {
        TableColumn<T, String> col = new TableColumn<>(title.toUpperCase());
        col.setSortable(false);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                T row = empty || getTableRow() == null ? null : getTableRow().getItem();
                setGraphic(row == null ? null : builder.apply(row));
                setText(null);
            }
        });
        col.setCellValueFactory(c -> new SimpleStringProperty(""));
        return col;
    }

    public static <T> TableView<T> table() {
        TableView<T> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return t;
    }
}
