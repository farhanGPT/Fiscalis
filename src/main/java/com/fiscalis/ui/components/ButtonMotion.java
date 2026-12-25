package com.fiscalis.ui.components;

import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

/** Small, quick pointer feedback shared by the app's buttons. */
public final class ButtonMotion {
    private static final Object TRANSITION_KEY = new Object();

    private ButtonMotion() { }

    public static void attach(Button button) {
        button.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            animate(button, 1.02);
            moveGraphic(button, 2.5);
        });
        button.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            animate(button, 1.0);
            moveGraphic(button, 0);
        });
        button.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> animate(button, 0.975));
        button.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
            if (button.isDisabled()) return;
            Object previous = button.getProperties().get(TRANSITION_KEY);
            if (previous instanceof ScaleTransition transition) transition.stop();
            ScaleTransition followThrough = scale(button, 1.035, 125);
            ScaleTransition settle = scale(button, button.isHover() ? 1.02 : 1.0, 100);
            SequentialTransition sequence = new SequentialTransition(followThrough, settle);
            button.getProperties().put(TRANSITION_KEY, sequence);
            sequence.play();
        });
    }

    private static void animate(Button button, double scale) {
        if (button.isDisabled()) return;
        Object previous = button.getProperties().get(TRANSITION_KEY);
        if (previous instanceof javafx.animation.Animation transition) transition.stop();
        ScaleTransition transition = scale(button, scale, 130);
        button.getProperties().put(TRANSITION_KEY, transition);
        transition.play();
    }

    private static ScaleTransition scale(Button button, double scale, double duration) {
        ScaleTransition transition = new ScaleTransition(Duration.millis(duration), button);
        transition.setToX(scale);
        transition.setToY(scale);
        transition.setInterpolator(Interpolator.EASE_OUT);
        return transition;
    }

    private static void moveGraphic(Button button, double x) {
        if (button.getGraphic() == null) return;
        var graphic = button.getGraphic();
        Object previous = graphic.getProperties().get(TRANSITION_KEY);
        if (previous instanceof javafx.animation.Animation animation) animation.stop();
        TranslateTransition transition = new TranslateTransition(Duration.millis(130), graphic);
        transition.setToX(x);
        transition.setInterpolator(Interpolator.EASE_OUT);
        graphic.getProperties().put(TRANSITION_KEY, transition);
        transition.play();
    }
}
