package com.dssc.util;

import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

public class WindowDragHelper {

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

            dragging = event.getSceneY() < 60
                    && !stage.isFullScreen();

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