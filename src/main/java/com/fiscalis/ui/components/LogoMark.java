package com.fiscalis.ui.components;

import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

/**
 * The Fiscalis mini logo: a duotone square (blue field, white stairs, red disc and half-disc, black bars)
 * with a black frame and a hard black shadow. Geometry only, scales to any size.
 */
public class LogoMark extends Pane {

    private static final Color BLUE = Color.web("#0B2BFF");
    private static final Color RED = Color.web("#EE2B22");
    private static final Color INK = Color.web("#0D0D0F");

    /** @param size side of the square in pixels (the shadow adds about 7% on the right and bottom). */
    public LogoMark(double size) {
        double k = size / 100.0;
        double total = 107 * k;
        setPrefSize(total, total);
        setMinSize(total, total);
        setMaxSize(total, total);

        Rectangle shadow = new Rectangle(7 * k, 7 * k, 100 * k, 100 * k);
        shadow.setFill(INK);
        Rectangle frame = new Rectangle(0, 0, 100 * k, 100 * k);
        frame.setFill(INK);

        double o = 4.5 * k;      // frame thickness
        double s = 91 * k;       // inner square
        Rectangle field = new Rectangle(o, o, s, s);
        field.setFill(BLUE);

        // white staircase from the top-left to the bottom-right
        Polygon stairs = new Polygon();
        int n = 4;
        double step = 0.20 * s;
        double rise = 0.25 * s;
        double band = 0.40 * s;
        for (int i = 0; i < n; i++) {
            stairs.getPoints().addAll(o + i * step, o + i * rise, o + i * step, o + (i + 1) * rise);
        }
        for (int i = n - 1; i >= 0; i--) {
            stairs.getPoints().addAll(o + i * step + band, o + (i + 1) * rise, o + i * step + band, o + i * rise);
        }
        stairs.setFill(Color.WHITE);

        Circle halfDisc = new Circle(o + 0.84 * s, o, 0.27 * s, RED);          // top edge cuts it in half
        Circle disc = new Circle(o + 0.02 * s, o + 0.80 * s, 0.28 * s, RED);
        Rectangle bar1 = new Rectangle(o + 0.58 * s, o + 0.68 * s, 0.12 * s, 0.32 * s);
        Rectangle bar2 = new Rectangle(o + 0.78 * s, o + 0.55 * s, 0.13 * s, 0.45 * s);
        bar1.setFill(INK);
        bar2.setFill(INK);

        Group art = new Group(field, stairs, halfDisc, disc, bar1, bar2);
        art.setClip(new Rectangle(o, o, s, s));
        getChildren().addAll(shadow, frame, art);
    }
}
