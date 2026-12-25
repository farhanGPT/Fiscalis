package com.fiscalis.ui.components;

import com.fiscalis.util.Money;
import javafx.animation.PauseTransition;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.util.function.Consumer;

/**
 * Right-aligned amount field. Accepts "1,234,567"; formats on focus lost; negative or non-numeric
 * input is marked invalid (crimson border + inline error) and is NOT passed on.
 * onAmountChanged fires 250 ms after the user stops typing, with null for an empty field.
 */
public class MoneyField extends TextField {

    private final PauseTransition debounce = new PauseTransition(Duration.millis(250));
    private Consumer<BigDecimal> listener;
    private FormRow row;
    private boolean silent;
    private boolean valid = true;

    public MoneyField() {
        getStyleClass().add("money-field");
        setPromptText("0");
        textProperty().addListener((obs, oldText, newText) -> {
            validateNow();
            if (!silent) {
                debounce.playFromStart();
            }
        });
        debounce.setOnFinished(e -> {
            if (valid && listener != null) {
                listener.accept(getAmount());
            }
        });
        focusedProperty().addListener((obs, was, isNow) -> {
            if (!isNow && valid && getAmount() != null) {
                silent = true;
                setText(Money.format(getAmount()));
                silent = false;
            }
        });
    }

    /** The FormRow whose error label shows this field's message. */
    public void bindRow(FormRow formRow) {
        this.row = formRow;
    }

    public void onAmountChanged(Consumer<BigDecimal> callback) {
        this.listener = callback;
    }

    /** Null when empty or invalid. */
    public BigDecimal getAmount() {
        try {
            return Money.parse(getText());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean isValid() {
        return valid;
    }

    /** Sets the value without firing onAmountChanged. */
    public void setAmount(BigDecimal amount) {
        silent = true;
        setText(amount == null || amount.signum() == 0 ? "" : Money.format(amount));
        silent = false;
        validateNow();
    }

    private void validateNow() {
        String text = getText();
        String error = null;
        if (text != null && !text.isBlank()) {
            try {
                BigDecimal v = Money.parse(text);
                if (v.signum() < 0) {
                    error = "Amount cannot be negative";
                }
            } catch (NumberFormatException e) {
                error = "Enter a number, e.g. 1,250,000";
            }
        }
        valid = error == null;
        if (valid) {
            getStyleClass().remove("invalid");
            if (row != null) {
                row.clearError();
            }
        } else {
            if (!getStyleClass().contains("invalid")) {
                getStyleClass().add("invalid");
            }
            if (row != null) {
                row.setError(error);
            }
        }
    }
}
