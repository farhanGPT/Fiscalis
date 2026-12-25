package com.fiscalis.ui.components;

import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Runs database / gateway work on a background thread and hands the result back on the FX thread,
 * so the window never freezes (CLAUDE.md rule 10).
 */
public final class Async {

    private Async() { }

    public static <T> void run(Supplier<T> work, Consumer<T> onDone) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> onDone.accept(task.getValue()));
        task.setOnFailed(e -> {
            Throwable error = task.getException();
            System.err.println("Background task failed: " + error);
            Toast.show("Something went wrong. Please try again.", Variant.DANGER);
        });
        Thread thread = new Thread(task, "fiscalis-worker");
        thread.setDaemon(true);
        thread.start();
    }

    /** Runs code on the FX thread (now if already there). */
    public static void ui(Runnable r) {
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }
}
