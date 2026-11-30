package com.dssc.controller.auth.student;

import com.dssc.model.Classroom;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class ClassroomDetailsController {

    @FXML
    private Label classroomNameLabel;

    @FXML
    private Label classroomMetaLabel;

    @FXML
    private Label classroomStatusLabel;

    @FXML
    private Label classroomDescriptionLabel;

    @FXML
    private Label classroomCapacityLabel;

    @FXML
    private Label classroomLocationLabel;


    // =========================================
    // DASHBOARD CONTROLLER
    // =========================================

    private StudentDashboardController dashboardController;

    private Classroom currentClassroom;

    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }


    // =========================================
    // BACK TO CLASSROOM LIST
    // =========================================

    @FXML
    private void handleBack() {

        if (dashboardController != null) {
            dashboardController.showClassroomList();
        }
    }

    @FXML
    private void handleSelectClassroom() {

        if (currentClassroom != null && dashboardController != null) {
            dashboardController.showMakeReservation(currentClassroom);
        }
    }


    // =========================================
    // SET CLASSROOM DATA
    // =========================================

    public void setClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        currentClassroom = classroom;

        classroomNameLabel.setText(
                safe(classroom.getClassroomName())
        );

        classroomMetaLabel.setText(
                safe(classroom.getClassroomCode())
                        + " • "
                        + safe(classroom.getCategoryName())
        );

        String status = safe(classroom.getStatus());

        classroomStatusLabel.setText(status);

        classroomDescriptionLabel.setText(
                safe(classroom.getDescription())
        );

        classroomCapacityLabel.setText(
                String.valueOf(classroom.getCapacity())
        );

        classroomLocationLabel.setText(
                safe(classroom.getBuildingName())
        );

        updateStatusStyle(status);
    }


    // =========================================
    // STATUS STYLE
    // =========================================

    private void updateStatusStyle(String status) {

        String normalizedStatus = status.toLowerCase().trim();

        classroomStatusLabel.getStyleClass()
                .removeAll("status-available", "status-unavailable");

        boolean isAvailable =
                normalizedStatus.equals("available")
                        || normalizedStatus.equals("active");

        if (isAvailable) {

            classroomStatusLabel.getStyleClass()
                    .add("status-available");

        } else {

            classroomStatusLabel.getStyleClass()
                    .add("status-unavailable");
        }
    }


    // =========================================
    // SAFE TEXT
    // =========================================

    private String safe(String value) {

        if (value == null || value.isBlank()) {
            return "Not specified";
        }

        return value;
    }
}