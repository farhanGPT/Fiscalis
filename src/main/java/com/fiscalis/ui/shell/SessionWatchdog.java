package com.fiscalis.ui.shell;

import com.fiscalis.domain.Session;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.animation.Timeline;
import javafx.util.Duration;

/**
 * Logs the user out after 15 minutes without input. Every mouse press or key press "touches" the
 * session; a timeline checks isExpired() every 30 seconds.
 * For a quick demo start with -Dfiscalis.sessionTimeoutSeconds=20 (checks every 5 seconds).
 */
public class SessionWatchdog {

    private final Session session;
    private final Scene scene;
    private final Runnable onExpired;
    private final EventHandler<InputEvent> touch;
    private Timeline timeline;

    public SessionWatchdog(Scene scene, Session session, Runnable onExpired) {
        this.scene = scene;
        this.session = session;
        this.onExpired = onExpired;
        this.touch = e -> session.touch();
    }

    public void start() {
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, touch);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, touch);
        double seconds = Integer.getInteger("fiscalis.sessionTimeoutSeconds") == null ? 30 : 5;
        timeline = new Timeline(new KeyFrame(Duration.seconds(seconds), e -> check()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }

    private void check() {
        if (session.isExpired()) {
            stop();
            onExpired.run();
        }
    }

    public void stop() {
        if (timeline != null) {
            timeline.stop();
        }
        scene.removeEventFilter(MouseEvent.MOUSE_PRESSED, touch);
        scene.removeEventFilter(KeyEvent.KEY_PRESSED, touch);
    }
}
