package com.dssc.controller.auth.admin;

import com.dssc.model.User;
import com.dssc.util.SessionManager;
import com.dssc.util.WindowDragHelper;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Shell controller for the admin side.
 *
 * Responsibilities
 *   - shows the signed-in administrator in the top bar;
 *   - loads one admin content FXML at a time into contentArea;
 *   - highlights the active sidebar button;
 *   - routes "quick action" requests coming from the dashboard content.
 *
 * FXML: /com.dssc/view/auth/admin/AdminDashboard.fxml
 * Content screens live in .../admin/content/ and construct their own services.
 */
public class AdminDashboardController {

    private static final String CONTENT_PATH = "/com.dssc/view/auth/admin/content/";

    @FXML private Button dashboardButton;
    @FXML private Button classroomButton;
    @FXML private Button equipmentButton;
    @FXML private Button reservationButton;
    @FXML private Button usersButton;
    @FXML private Label pageTitleLabel;
    @FXML private Label userInitialLabel;
    @FXML private Label userInfoLabel;
    @FXML private Label roleLabel;
    @FXML private StackPane contentArea;

    private Button activeButton;

    @FXML
    public void initialize() {
        loadAdministrator();
        handleDashboardNav();
    }

    private void loadAdministrator() {
        User user = SessionManager.getCurrentUser();
        if (user == null) {
            System.err.println("No active administrator session.");
            return;
        }
        String name = user.getFullName() == null ? "Administrator" : user.getFullName().trim();
        userInfoLabel.setText(name);
        userInitialLabel.setText(name.isEmpty() ? "A" : name.substring(0, 1).toUpperCase());
        roleLabel.setText(user.getRoleId() == 3 ? "Admin" : "User");
    }

    // =========================================================
    // NAVIGATION
    // =========================================================

    @FXML
    private void handleDashboardNav() {
        showContent("AdminDashboardContent.fxml", "Admin Dashboard", dashboardButton);
    }

    @FXML
    private void handleClassroomNav() {
        showContent("AdminClassroomContent.fxml", "Classroom Management", classroomButton);
    }

    @FXML
    private void handleEquipmentNav() {
        showContent("AdminEquipmentContent.fxml", "Equipment Management", equipmentButton);
    }

    @FXML
    private void handleReservationNav() {
        showContent("AdminReservationContent.fxml", "Reservation Management", reservationButton);
    }

    @FXML
    private void handleUsersNav() {
        showContent("AdminUsersContent.fxml", "Manage Users", usersButton);
    }

    /**
     * Loads one admin content screen and connects it back to this shell so
     * quick actions (e.g. "Add Classroom") can switch tabs.
     */
    public void showContent(String fileName, String title, Button button) {

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(CONTENT_PATH + fileName));
            Parent content = loader.load();

            Object controller = loader.getController();
            if (controller instanceof AdminDashboardContentController dashboardContent) {
                dashboardContent.setDashboardController(this);
            }
            if (controller instanceof AdminRefreshable refreshable) {
                refreshable.refreshData();
            }

            contentArea.getChildren().setAll(content);
            pageTitleLabel.setText(title);
            setActiveButton(button);

        } catch (Exception exception) {
            System.err.println("Unable to open admin screen " + fileName + ": " + exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void setActiveButton(Button button) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("nav-button-active");
        }
        activeButton = button;
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }

    // Used by the dashboard quick actions.
    public void openClassrooms() {
        handleClassroomNav();
    }

    public void openEquipment() {
        handleEquipmentNav();
    }

    public void openReservations() {
        handleReservationNav();
    }

    public void openUsers() {
        handleUsersNav();
    }

    // =========================================================
    // LOGOUT / WINDOW
    // =========================================================

    @FXML
    private void handleLogout(ActionEvent event) {
        SessionManager.clearSession();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/com.dssc/view/auth/Login.fxml"));
            Stage stage = getStage(event);
            if (stage != null) {
                Scene scene = new Scene(root);
                new WindowDragHelper().makeDraggable(scene, stage);
                stage.setScene(scene);
                stage.centerOnScreen();
            }
        } catch (Exception exception) {
            System.err.println("Unable to return to the login screen.");
        }
    }

    @FXML
    private void handleMinimize(ActionEvent event) {
        Stage stage = getStage(event);
        if (stage != null) {
            stage.setIconified(true);
        }
    }

    @FXML
    private void handleFullscreen(ActionEvent event) {
        Stage stage = getStage(event);
        if (stage != null) {
            stage.setMaximized(!stage.isMaximized());
        }
    }

    @FXML
    private void handleClose(ActionEvent event) {
        Stage stage = getStage(event);
        if (stage != null) {
            stage.close();
        }
    }

    private Stage getStage(ActionEvent event) {
        if (event.getSource() instanceof Node node && node.getScene() != null) {
            return (Stage) node.getScene().getWindow();
        }
        return null;
    }
}
