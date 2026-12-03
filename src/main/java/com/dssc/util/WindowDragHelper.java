package com.dssc.util;

import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

public class WindowDragHelper {

    /** Height of the draggable header band in the dashboards. */
    private static final double HEADER_HEIGHT = 64;

    private double dragX;
    private double dragY;
    private boolean dragging;

    public void makeDraggable(Scene scene, Stage stage) {

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {

            if (event.getTarget() instanceof ButtonBase ||
                    event.getTarget() instanceof TextInputControl) {

                dragging = false;
                return;
            }

            // Only the header band drags the window, and a maximized or
            // full-screen window must not be dragged out of place.
            dragging = event.getSceneY() < HEADER_HEIGHT
                    && !stage.isFullScreen()
                    && !stage.isMaximized();

            dragX = event.getScreenX() - stage.getX();
            dragY = event.getScreenY() - stage.getY();
        });

        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {

            if (dragging) {
                stage.setX(event.getScreenX() - dragX);
                stage.setY(event.getScreenY() - dragY);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            dragging = false;
        });
    }
}