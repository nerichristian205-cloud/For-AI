package com.dssc.controller.auth.admin;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.model.DashboardStatistics;
import com.dssc.model.Reservation;
import com.dssc.service.AdminReservationService;
import com.dssc.service.impl.AdminReservationServiceImpl;
import com.dssc.util.DisplayFormat;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.Comparator;
import java.util.List;

/**
 * Admin dashboard: statistics and recent requests, both read live from MySQL.
 *
 * Flow: AdminDashboardContent.fxml -> this controller ->
 *       AdminReservationService -> ReservationDAO/AdminDAO -> MySQL.
 */
public class AdminDashboardContentController implements AdminRefreshable {

    @FXML private Label totalUsersLabel;
    @FXML private Label totalClassroomsLabel;
    @FXML private Label totalEquipmentLabel;
    @FXML private Label pendingLabel;
    @FXML private Label approvedLabel;
    @FXML private Label rejectedLabel;
    @FXML private Label statusLabel;

    @FXML private TableView<Reservation> recentTable;
    @FXML private TableColumn<Reservation, String> recentIdColumn;
    @FXML private TableColumn<Reservation, String> recentUserColumn;
    @FXML private TableColumn<Reservation, String> recentResourceColumn;
    @FXML private TableColumn<Reservation, String> recentScheduleColumn;
    @FXML private TableColumn<Reservation, String> recentStatusColumn;

    private final AdminReservationService adminReservationService;
    private final ObservableList<Reservation> recentItems = FXCollections.observableArrayList();

    private AdminDashboardController dashboardController;

    public AdminDashboardContentController() {
        ReservationDAO reservationDAO = new ReservationDAOImpl();
        ReservationItemDAO reservationItemDAO = new ReservationItemDAOImpl();
        AdminDAO adminDAO = new AdminDAOImpl();
        this.adminReservationService =
                new AdminReservationServiceImpl(reservationDAO, reservationItemDAO, adminDAO);
    }

    public void setDashboardController(AdminDashboardController dashboardController) {
        this.dashboardController = dashboardController;
    }

    @FXML
    public void initialize() {
        configureColumns();
        recentTable.setItems(recentItems);
        recentTable.setPlaceholder(new Label("No reservation requests yet."));
        refreshData();
    }

    private void configureColumns() {
        recentIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getReservationCode()));

        recentUserColumn.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getUserName() + " · "
                        + DisplayFormat.roleName(roleId(data.getValue()))));

        recentResourceColumn.setCellValueFactory(data -> {
            Reservation reservation = data.getValue();
            String resource = reservation.isEquipmentReservation()
                    ? "Equipment only"
                    : (reservation.getClassroomName() == null ? "-" : reservation.getClassroomName());
            return new SimpleStringProperty(resource);
        });

        recentScheduleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(DisplayFormat.schedule(data.getValue())));

        recentStatusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus()));

        recentStatusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                badge.getStyleClass().addAll(DisplayFormat.statusStyleClass(status).split(", "));
                setGraphic(badge);
                setText(null);
            }
        });
    }

    private int roleId(Reservation reservation) {
        String role = reservation.getUserRole();
        if ("Admin".equalsIgnoreCase(role)) {
            return 3;
        }
        if ("Faculty".equalsIgnoreCase(role)) {
            return 2;
        }
        return 1;
    }

    @Override
    public void refreshData() {
        try {
            DashboardStatistics statistics = adminReservationService.getStatistics();
            totalUsersLabel.setText(String.valueOf(statistics.getTotalUsers()));
            totalClassroomsLabel.setText(String.valueOf(statistics.getTotalClassrooms()));
            totalEquipmentLabel.setText(String.valueOf(statistics.getTotalEquipment()));
            pendingLabel.setText(String.valueOf(statistics.getPendingReservations()));
            approvedLabel.setText(String.valueOf(statistics.getApprovedReservations()));
            rejectedLabel.setText(String.valueOf(statistics.getRejectedReservations()));

            List<Reservation> all = adminReservationService.getAllReservations();
            recentItems.setAll(all.stream()
                    .sorted(Comparator.comparingInt(Reservation::getReservationId).reversed())
                    .limit(8)
                    .toList());
            statusLabel.setText("");
        } catch (Exception exception) {
            System.err.println("Dashboard refresh failed: " + exception.getMessage());
            statusLabel.setText("Unable to load dashboard statistics.");
        }
    }

    // =========================================================
    // QUICK ACTIONS
    // =========================================================

    @FXML
    private void handleAddClassroom() {
        if (dashboardController != null) {
            dashboardController.openClassrooms();
        }
    }

    @FXML
    private void handleAddEquipment() {
        if (dashboardController != null) {
            dashboardController.openEquipment();
        }
    }

    @FXML
    private void handleReviewPending() {
        if (dashboardController != null) {
            dashboardController.openReservations();
        }
    }

    @FXML
    private void handleManageUsers() {
        if (dashboardController != null) {
            dashboardController.openUsers();
        }
    }
}
