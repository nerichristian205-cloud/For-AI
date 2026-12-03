package com.dssc.util;

import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Makes the undecorated (custom chrome) windows behave like normal ones.
 *
 * <ul>
 *   <li>Drags the window by its header band (the top 64px).</li>
 *   <li>Resizes it from every edge and corner with the matching cursor,
 *       because an undecorated stage has no OS resize border.</li>
 *   <li>Remembers the maximize / full-screen choice and can re-apply it after
 *       a screen switch, so navigating never restores or iconifies the window
 *       on its own.</li>
 * </ul>
 *
 * A maximized or full-screen window is never dragged or resized.
 */
public class WindowDragHelper {

    /** Height of the draggable header band in the dashboards. */
    private static final double HEADER_HEIGHT = 64;

    /** Thickness of the invisible resize border around the window. */
    private static final double RESIZE_MARGIN = 6;

    /** The window state the user last asked for, per stage. */
    private static final Map<Stage, Boolean> MAXIMIZED_INTENT = new WeakHashMap<>();
    private static final Map<Stage, Boolean> FULL_SCREEN_INTENT = new WeakHashMap<>();

    private enum Edge {
        NONE, TOP, BOTTOM, LEFT, RIGHT, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
    }

    private double dragX;
    private double dragY;
    private boolean dragging;

    private Edge edge = Edge.NONE;
    private boolean resizing;
    private double pressScreenX;
    private double pressScreenY;
    private double pressX;
    private double pressY;
    private double pressWidth;
    private double pressHeight;

    public void makeDraggable(Scene scene, Stage stage) {

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {

            if (resizing) {
                return;
            }
            scene.setCursor(cursorFor(edgeAt(scene, stage, event)));
        });

        scene.addEventFilter(MouseEvent.MOUSE_EXITED, event -> {

            if (!resizing) {
                scene.setCursor(Cursor.DEFAULT);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {

            // The resize border wins over whatever control sits underneath it.
            edge = edgeAt(scene, stage, event);

            if (edge != Edge.NONE) {
                resizing = true;
                dragging = false;
                pressScreenX = event.getScreenX();
                pressScreenY = event.getScreenY();
                pressX = stage.getX();
                pressY = stage.getY();
                pressWidth = stage.getWidth();
                pressHeight = stage.getHeight();
                return;
            }

            resizing = false;

            if (event.getTarget() instanceof ButtonBase
                    || event.getTarget() instanceof TextInputControl
                    || event.getTarget() instanceof ComboBoxBase<?>) {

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

            if (resizing) {
                resize(stage, event);
                return;
            }

            if (dragging) {
                stage.setX(event.getScreenX() - dragX);
                stage.setY(event.getScreenY() - dragY);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            dragging = false;
            resizing = false;
            edge = Edge.NONE;
        });
    }

    // =========================================================
    // RESIZE
    // =========================================================

    private Edge edgeAt(Scene scene, Stage stage, MouseEvent event) {

        if (stage.isMaximized() || stage.isFullScreen() || !stage.isResizable()) {
            return Edge.NONE;
        }

        double width = scene.getWidth();
        double height = scene.getHeight();
        double x = event.getSceneX();
        double y = event.getSceneY();

        boolean left = x <= RESIZE_MARGIN;
        boolean right = x >= width - RESIZE_MARGIN;
        boolean top = y <= RESIZE_MARGIN;
        boolean bottom = y >= height - RESIZE_MARGIN;

        if (top && left) {
            return Edge.TOP_LEFT;
        }
        if (top && right) {
            return Edge.TOP_RIGHT;
        }
        if (bottom && left) {
            return Edge.BOTTOM_LEFT;
        }
        if (bottom && right) {
            return Edge.BOTTOM_RIGHT;
        }
        if (top) {
            return Edge.TOP;
        }
        if (bottom) {
            return Edge.BOTTOM;
        }
        if (left) {
            return Edge.LEFT;
        }
        if (right) {
            return Edge.RIGHT;
        }
        return Edge.NONE;
    }

    private Cursor cursorFor(Edge edge) {

        return switch (edge) {
            case TOP, BOTTOM -> Cursor.V_RESIZE;
            case LEFT, RIGHT -> Cursor.H_RESIZE;
            case TOP_LEFT, BOTTOM_RIGHT -> Cursor.NW_RESIZE;
            case TOP_RIGHT, BOTTOM_LEFT -> Cursor.NE_RESIZE;
            case NONE -> Cursor.DEFAULT;
        };
    }

    private void resize(Stage stage, MouseEvent event) {

        double deltaX = event.getScreenX() - pressScreenX;
        double deltaY = event.getScreenY() - pressScreenY;

        double minWidth = Math.max(stage.getMinWidth(), 320);
        double minHeight = Math.max(stage.getMinHeight(), 240);

        boolean fromLeft = edge == Edge.LEFT || edge == Edge.TOP_LEFT || edge == Edge.BOTTOM_LEFT;
        boolean fromRight = edge == Edge.RIGHT || edge == Edge.TOP_RIGHT || edge == Edge.BOTTOM_RIGHT;
        boolean fromTop = edge == Edge.TOP || edge == Edge.TOP_LEFT || edge == Edge.TOP_RIGHT;
        boolean fromBottom = edge == Edge.BOTTOM || edge == Edge.BOTTOM_LEFT
                || edge == Edge.BOTTOM_RIGHT;

        double newX = pressX;
        double newY = pressY;
        double newWidth = pressWidth;
        double newHeight = pressHeight;

        if (fromLeft) {
            newWidth = pressWidth - deltaX;
            newX = pressX + deltaX;
        } else if (fromRight) {
            newWidth = pressWidth + deltaX;
        }

        if (fromTop) {
            newHeight = pressHeight - deltaY;
            newY = pressY + deltaY;
        } else if (fromBottom) {
            newHeight = pressHeight + deltaY;
        }

        if (newWidth < minWidth) {
            if (fromLeft) {
                newX = pressX + (pressWidth - minWidth);
            }
            newWidth = minWidth;
        }

        if (newHeight < minHeight) {
            if (fromTop) {
                newY = pressY + (pressHeight - minHeight);
            }
            newHeight = minHeight;
        }

        stage.setX(newX);
        stage.setY(newY);
        stage.setWidth(newWidth);
        stage.setHeight(newHeight);
    }

    // =========================================================
    // MAXIMIZE / FULL SCREEN STATE
    // =========================================================

    /** Maximize / restore, remembering the choice for later screen switches. */
    public static void toggleMaximize(Stage stage) {

        if (stage == null) {
            return;
        }

        boolean maximize = !stage.isMaximized();

        MAXIMIZED_INTENT.put(stage, maximize);

        if (maximize) {
            FULL_SCREEN_INTENT.put(stage, false);
            if (stage.isFullScreen()) {
                stage.setFullScreen(false);
            }
        }

        stage.setMaximized(maximize);
    }

    /** Enter / leave full screen, remembering the choice as well. */
    public static void toggleFullScreen(Stage stage) {

        if (stage == null) {
            return;
        }

        boolean fullScreen = !stage.isFullScreen();

        FULL_SCREEN_INTENT.put(stage, fullScreen);

        if (fullScreen) {
            MAXIMIZED_INTENT.put(stage, false);
            if (stage.isMaximized()) {
                stage.setMaximized(false);
            }
        }

        stage.setFullScreen(fullScreen);
    }

    /**
     * Re-applies the state the user last chose. Call it after swapping the
     * screen content, so switching frames never leaves the window restored or
     * minimized by the window manager.
     */
    public static void restoreState(Stage stage) {

        if (stage == null || !stage.isShowing()) {
            return;
        }

        if (Boolean.TRUE.equals(FULL_SCREEN_INTENT.get(stage))) {
            if (!stage.isFullScreen()) {
                stage.setFullScreen(true);
            }
            return;
        }

        if (Boolean.TRUE.equals(MAXIMIZED_INTENT.get(stage)) && !stage.isMaximized()) {
            stage.setMaximized(true);
        }
    }
}
