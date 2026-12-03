package com.dssc.controller.auth.student;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;

/**
 * Controller for the modern "Reservation Cancelled" success dialog.
 *
 * FXML: /com.dssc/view/auth/dialog/cancel-success.fxml
 * Stylesheet: /com.dssc/css/dialog/cancel-success.css
 *
 * The dialog has a single OK action: it closes the transparent modal window it
 * is shown in. No data is read or written here.
 */
public class CancelSuccessDialogController {

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }
}
