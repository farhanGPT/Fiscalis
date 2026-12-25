package com.fiscalis.ui.components;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

/** Faint squared-paper grid drawn once behind the landing pages (static, no animation). */
public class GridBackground extends Pane {

    private static final double CELL = 44;
    private final Canvas canvas = new Canvas();

    public GridBackground() {
        setMouseTransparent(true);
        getChildren().add(canvas);
        widthProperty().addListener((o, a, b) -> redraw());
        heightProperty().addListener((o, a, b) -> redraw());
    }

    private void redraw() {
        double w = getWidth();
        double h = getHeight();
        canvas.setWidth(w);
        canvas.setHeight(h);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        g.setStroke(Color.web("#4B55E8", 0.16));
        g.setLineWidth(1);
        for (double x = 0.5; x < w; x += CELL) {
            g.strokeLine(x, 0, x, h);
        }
        for (double y = 0.5; y < h; y += CELL) {
            g.strokeLine(0, y, w, y);
        }
    }
}
