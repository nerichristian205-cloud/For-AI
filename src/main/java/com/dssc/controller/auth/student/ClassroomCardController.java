package com.dssc.controller.auth.student;

import com.dssc.model.Classroom;
import com.dssc.service.ImageService;
import com.dssc.service.impl.ImageServiceImpl;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;


public class ClassroomCardController {

    @FXML
    private StackPane classroomImage;

    @FXML
    private ImageView classroomImageView;

    @FXML
    private Label classroomNoImageLabel;

    @FXML
    private Label classroomNameLabel;

    @FXML
    private Label classroomCodeLabel;

    @FXML
    private Label classroomInfoLabel;

    @FXML
    private Label classroomStatusLabel;


    // =========================================
    // CURRENT CLASSROOM
    // =========================================

    private Classroom currentClassroom;

    private StudentDashboardController dashboardController;

    //Sa Image
    private final ImageService imageService = new ImageServiceImpl();

    // =========================================
    // SET DASHBOARD CONTROLLER
    // =========================================

    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }


    // =========================================
    // VIEW CLASSROOM DETAILS
    // =========================================

    @FXML
    private void handleViewDetails() {

        if (currentClassroom == null || dashboardController == null) {
            return;
        }

        dashboardController.showClassroomDetails(currentClassroom);
    }

    public void handleSelectClassroom() {
        if (currentClassroom != null && dashboardController != null) {
            dashboardController.showMakeReservation(currentClassroom);
        }
    }

    // =========================================
    // SET CLASSROOM INFORMATION
    // =========================================

    /**
     * Sets the classroom information displayed in this card.
     */
    public void setClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        currentClassroom = classroom;

        setClassroomImage(classroom.getImagePath());

        classroomNameLabel.setText(
                safeText(classroom.getClassroomName())
        );

        classroomCodeLabel.setText(
                safeText(classroom.getClassroomCode())
        );

        classroomInfoLabel.setText(
                safeText(classroom.getCategoryName())
                        + " | "
                        + safeText(classroom.getBuildingName())
                        + " | Capacity: "
                        + classroom.getCapacity()
        );

        String status = safeText(classroom.getStatus());

        classroomStatusLabel.setText(status);

        classroomStatusLabel.getStyleClass().removeAll(
                "status-available",
                "status-unavailable"
        );

        if ("Active".equalsIgnoreCase(status)) {

            classroomStatusLabel.getStyleClass()
                    .add("status-available");

        } else {

            classroomStatusLabel.getStyleClass()
                    .add("status-unavailable");
        }
    }


    // SET CLASSROOM IMAGE

    private void setClassroomImage(String imagePath) {

        Image image = imageService.loadImage(imagePath);

        if (image != null) {

            classroomImageView.setImage(image);

            classroomImageView.setVisible(true);
            classroomImageView.setManaged(true);

            classroomNoImageLabel.setVisible(false);
            classroomNoImageLabel.setManaged(false);

        } else {

            classroomImageView.setImage(null);

            classroomImageView.setVisible(false);
            classroomImageView.setManaged(false);

            classroomNoImageLabel.setVisible(true);
            classroomNoImageLabel.setManaged(true);
        }
    }

    // =========================================
    // SAFE TEXT
    // =========================================

    private String safeText(String value) {

        return value == null ? "" : value;
    }


}