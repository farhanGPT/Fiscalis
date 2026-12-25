package com.fiscalis.ui.components;

import javafx.scene.layout.StackPane;

/**
 * The window root is a StackPane with three layers: content, modal and toast.
 * Toast and Modal find their layer here, so screens do not have to pass the root around.
 */
public final class UiRoot {

    private static StackPane modalLayer;
    private static StackPane toastLayer;

    private UiRoot() { }

    public static void init(StackPane modal, StackPane toast) {
        modalLayer = modal;
        toastLayer = toast;
    }

    public static StackPane modalLayer() { return modalLayer; }
    public static StackPane toastLayer() { return toastLayer; }
}
