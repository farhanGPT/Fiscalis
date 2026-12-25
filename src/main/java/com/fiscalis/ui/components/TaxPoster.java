package com.fiscalis.ui.components;

import com.fiscalis.domain.UserRole;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Group;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

/** A moving print in the same geometric language as the Fiscalis mark. */
public final class TaxPoster extends Region {
    private static final Color BLUE = Color.web("#0B2BFF");
    private static final Color RED = Color.web("#EE2B22");
    private static final Color INK = Color.web("#0D0D0F");
    private static final Color PAPER = Color.web("#FBFAF7");
    private final Canvas sheet = new Canvas(260, 320);
    private final Canvas seal = new Canvas(140, 140);
    private final Canvas field = new Canvas(500, 500);
    private final Group print;
    private final SequentialTransition motion;

    public TaxPoster() {
        setMouseTransparent(true);
        setMinSize(390, 390);
        setPrefSize(548, 548);
        setMaxSize(760, 580);

        GraphicsContext g = field.getGraphicsContext2D();
        g.setFill(BLUE);
        g.fillRect(0, 0, 500, 500);
        g.setFill(RED);
        g.fillOval(296, -98, 238, 238);
        g.setFill(Color.WHITE);
        for (int i = 0; i < 5; i++) {
            g.fillRect(0, 248 + 52 * i, 46 + 52 * i, 52);
        }
        g.setFill(INK);
        for (int i = 0; i < 3; i++) {
            g.fillRect(382 + 46 * i, 402 - 41 * i, 26, 140 + 41 * i);
        }
        g.setStroke(Color.WHITE);
        g.setLineWidth(2);
        g.strokeOval(-52, 52, 124, 124);
        sheet.relocate(118, 84);
        seal.relocate(280, 276);
        seal.setRotate(12);
        print = new Group(field, sheet, seal);
        setClip(new Rectangle());
        getChildren().add(print);

        TranslateTransition feed = new TranslateTransition(Duration.millis(210), sheet);
        feed.setFromY(48);
        feed.setToY(0);
        feed.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition press = new ScaleTransition(Duration.millis(110), seal);
        press.setFromX(1.35);
        press.setFromY(1.35);
        press.setToX(1);
        press.setToY(1);
        press.setInterpolator(Interpolator.EASE_IN);
        feed.setOnFinished(e -> seal.setVisible(true));
        motion = new SequentialTransition(feed, press);
    }

    @Override protected void layoutChildren() {
        double scale = Math.min(getWidth(), getHeight()) / 500;
        if (scale <= 0) return;
        // Stretch only the background so the seal and type keep their proportions.
        field.setScaleX(getWidth() / (500 * scale));
        field.setScaleY(getHeight() / (500 * scale));
        Rectangle frame = (Rectangle) getClip();
        frame.setWidth(getWidth());
        frame.setHeight(getHeight());
        print.setScaleX(scale);
        print.setScaleY(scale);
        print.relocate((getWidth() - 500) / 2, (getHeight() - 500) / 2);
    }

    public void showRole(UserRole role, boolean animate) {
        switch (role) {
            case TAXPAYER -> showDocument("INCOME TAX RETURN", "114", role, animate);
            case CONSULTANT -> showDocument("CLIENT REGISTER", "NTN", role, animate);
            case FBR_OFFICER -> showDocument("AUDIT NOTICE", "§ 177", role, animate);
        }
    }

    public void showDocument(String title, String code, UserRole role, boolean animate) {
        motion.stop();
        seal.setVisible(true);
        seal.setScaleX(1);
        seal.setScaleY(1);
        sheet.setTranslateY(0);
        GraphicsContext g = sheet.getGraphicsContext2D();
        g.clearRect(0, 0, 260, 320);
        sheet.setRotate(role == UserRole.CONSULTANT ? 8 : -9);
        g.setFill(INK);
        g.fillRect(11, 11, 249, 309);
        g.setFill(PAPER);
        g.fillRect(0, 0, 248, 308);
        g.setStroke(INK);
        g.setLineWidth(4);
        g.strokeRect(2, 2, 244, 304);
        g.setFill(INK);
        g.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        g.fillText(title, 22, 39, 206);
        g.setFont(Font.font("Arial", FontWeight.BOLD, 80));
        g.fillText(code, 18, 121, 208);
        g.fillRect(22, 140, 204, 5);
        for (int i = 0; i < 4; i++) {
            int top = 165 + 29 * i;
            g.fillRect(22, top, 12, 12);
            g.fillRect(46, top + 2, i == 3 ? 84 : 126, 8);
            g.fillRect(188, top + 2, 38, 8);
        }
        g.setFill(BLUE);
        g.fillRect(22, 275, 100, 10);
        drawSeal(role);
        if (animate) {
            seal.setVisible(false);
            motion.playFromStart();
        }
    }

    private void drawSeal(UserRole role) {
        GraphicsContext g = seal.getGraphicsContext2D();
        g.clearRect(0, 0, 140, 140);
        g.setFill(RED);
        g.fillOval(0, 0, 140, 140);
        g.setStroke(Color.WHITE);
        g.setLineWidth(3);
        g.strokeOval(9, 9, 122, 122);
        g.setLineWidth(12);
        switch (role) {
            case TAXPAYER -> g.strokePolyline(new double[]{36, 61, 103}, new double[]{69, 94, 45}, 3);
            case CONSULTANT -> {
                g.setFill(Color.WHITE);
                g.fillOval(55, 33, 30, 30);
                g.fillRoundRect(38, 71, 64, 31, 30, 30);
            }
            case FBR_OFFICER -> {
                g.strokeOval(37, 36, 50, 50);
                g.strokeLine(80, 79, 104, 103);
            }
        }
    }
}

