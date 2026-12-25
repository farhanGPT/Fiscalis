package com.fiscalis.app;

import javafx.application.Application;

/**
 * Plain entry point. It does not extend Application, so the app also starts from
 * Eclipse or a fat classpath without "JavaFX runtime components are missing".
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(FiscalisApp.class, args);
    }
}
