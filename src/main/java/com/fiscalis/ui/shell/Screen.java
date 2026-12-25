package com.fiscalis.ui.shell;

import javafx.scene.Node;

/** One page inside the shell. onShow() (re)loads its data; called again when the year or client changes. */
public interface Screen {

    Node getView();

    void onShow();

    String getTitle();

    default String getBreadcrumb() {
        return "";
    }

    /**
     * Called before leaving the screen. Return true to leave now; return false to stay and call
     * proceed.run() later (e.g. after a "Save draft / Discard / Stay" question).
     */
    default boolean confirmLeave(Runnable proceed) {
        return true;
    }
}
