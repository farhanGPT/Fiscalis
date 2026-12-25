package com.fiscalis.ui.components;

import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

/**
 * Pure-shape duotone artwork for the first page: blue field, white staircase, red disc and half-disc,
 * black bars and an outlined ring.
 */
public class PosterArt extends Pane {

    public static final double W = 500;
    public static final double H = 520;

    private static final Color BLUE = Color.web("#0B2BFF");
    private static final Color RED = Color.web("#EE2B22");
    private static final Color INK = Color.web("#0D0D0F");

    public PosterArt() {
        setPrefSize(W, H);
        setMinSize(W, H);
        setMaxSize(W, H);
        Rectangle clip = new Rectangle(W, H);
        setClip(clip);

        Rectangle field = new Rectangle(W, H, BLUE);

        // white staircase band running from the top-left towards the bottom-right
        Polygon stairs = new Polygon();
        double x = 120;
        double y = 0;
        double step = 62;
        double rise = 86;
        double band = 150;
        int n = 7;
        for (int i = 0; i < n; i++) {
            stairs.getPoints().addAll(x + i * step, y + i * rise, x + i * step, y + (i + 1) * rise);
        }
        for (int i = n - 1; i >= 0; i--) {
            stairs.getPoints().addAll(x + i * step + band, y + (i + 1) * rise, x + i * step + band, y + i * rise);
        }
        stairs.setFill(Color.WHITE);

        // red disc, lower left, half hidden behind the stairs
        Circle disc = new Circle(110, 400, 96, RED);

        // red half-disc, top right
        Arc half = new Arc(400, 120, 86, 86, 0, 180);
        half.setType(ArcType.ROUND);
        half.setFill(RED);

        // black bars
        Rectangle bar1 = new Rectangle(34, 330, 22, 190);
        bar1.setFill(INK);
        Rectangle bar2 = new Rectangle(62, 400, 22, 120);
        bar2.setFill(INK);
        Rectangle block = new Rectangle(W - 150, H - 70, 150, 70);
        block.setFill(RED);

        // outlined ring (no fill), top left
        Circle ring = new Circle(70, 170, 52);
        ring.setFill(Color.TRANSPARENT);
        ring.setStroke(Color.WHITE);
        ring.setStrokeWidth(2);

        getChildren().addAll(field, stairs, ring, disc, half, bar1, bar2, block);
        if (!Boolean.getBoolean("fiscalis.reduceMotion")) {
            settle(stairs, -86, 0);
            settle(bar1, 190, 60);
            settle(bar2, 120, 95);
            settle(disc, 220, 110);
            settle(half, -130, 145);
        }
    }

    private static void settle(Node part, double offset, int delay) {
        part.setTranslateY(offset);
        TranslateTransition move = new TranslateTransition(Duration.millis(330), part);
        move.setDelay(Duration.millis(delay));
        move.setToY(0);
        move.setInterpolator(Interpolator.EASE_OUT);
        move.play();
    }
}
