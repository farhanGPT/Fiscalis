package com.fiscalis.ui.components;

import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.util.function.Consumer;

/** Text field with a search icon; Enter triggers the callback, typing can filter live. */
public class SearchField extends HBox {

    private final TextField field = new TextField();

    public SearchField(String prompt) {
        super(6);
        getStyleClass().add("search-field");
        field.setPromptText(prompt);
        HBox.setHgrow(field, Priority.ALWAYS);
        getChildren().addAll(Icons.of("fas-search", 13, "icon-neutral"), field);
    }

    public void onSearch(Consumer<String> callback) {
        field.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                callback.accept(field.getText());
            }
        });
    }

    public void onTyping(Consumer<String> callback) {
        field.textProperty().addListener((obs, o, n) -> callback.accept(n));
    }

    public String getText() {
        return field.getText();
    }

    public TextField getField() {
        return field;
    }
}
