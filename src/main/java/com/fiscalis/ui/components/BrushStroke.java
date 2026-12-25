package com.fiscalis.ui.components;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Smooth, even-weight curved accent positioned in fractions of its pane. */
public class BrushStroke extends Pane {
    private final Color color;
    private final double x0, y0, x1, y1, bend, thickness;
    private final Path path = new Path();

    public BrushStroke(Color color, double x0, double y0, double x1, double y1,
                       double bend, double width, long seed) {
        this.color = color;
        this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1;
        this.bend = bend; this.thickness = width;
        setMouseTransparent(true);
        path.setFill(null);
        path.setStroke(color);
        path.setStrokeWidth(width);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        getChildren().add(path);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        widthProperty().addListener((o, a, b) -> rebuild());
        heightProperty().addListener((o, a, b) -> rebuild());
    }

    private void rebuild() {
        double w = getWidth(), h = getHeight();
        path.getElements().clear();
        if (w <= 0 || h <= 0) return;
        double ax = x0 * w, ay = y0 * h, bx = x1 * w, by = y1 * h;
        double dx = bx - ax, dy = by - ay, len = Math.hypot(dx, dy);
        if (len == 0) return;
        double cx = (ax + bx) / 2 - dy / len * bend * len;
        double cy = (ay + by) / 2 + dx / len * bend * len;
        path.setStroke(color);
        path.setStrokeWidth(thickness);
        path.getElements().addAll(new MoveTo(ax, ay), new QuadCurveTo(cx, cy, bx, by));
    }
}
