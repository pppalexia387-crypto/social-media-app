package com.alexia.socialmediaapp.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Utility class for displaying standardized, modal JavaFX {@link Alert} dialogs.
 *
 * <p>All methods in this class block execution until the user dismisses the dialog
 * (via {@link Alert#showAndWait()}) and must be invoked on the JavaFX Application Thread.
 */
public class MessageAlert {

    /**
     * Displays a modal error alert dialog with a default {@code "Error"} header.
     *
     * @param owner the parent {@link Stage} that owns this dialog, or {@code null}
     *              to display an unowned dialog
     * @param text  the detailed error message to display in the dialog content area
     */
    public static void showErrorMessage(Stage owner, String text) {
        Alert msg = new Alert(Alert.AlertType.ERROR);
        msg.setContentText(text);
        msg.setHeaderText("Error");
        if (owner != null) {
            msg.initOwner(owner);
        }
        msg.showAndWait();
    }

    /**
     * Displays a modal confirmation dialog and waits for the user's response.
     *
     * @param owner  the parent {@link Stage} that owns this dialog, or {@code null}
     *               to display an unowned dialog
     * @param header the header text summarizing the confirmation prompt, or {@code null}
     *               to omit the header
     * @param text   the detailed message describing the action to confirm
     * @return {@code true} if the user clicked {@link ButtonType#OK}; {@code false} if
     *         the user canceled or closed the dialog
     */
    public static boolean showConfirmationMessage(Stage owner, String header, String text) {
        Alert msg = new Alert(Alert.AlertType.CONFIRMATION);
        msg.setContentText(text);
        msg.setHeaderText(header);
        if (owner != null) {
            msg.initOwner(owner);
        }
        Optional<ButtonType> res = msg.showAndWait();

        return res.isPresent() && res.get() == ButtonType.OK;
    }

    /**
     * Displays a modal alert dialog of the specified {@link Alert.AlertType}.
     *
     * @param owner  the parent {@link Stage} that owns this dialog, or {@code null}
     *               to display an unowned dialog
     * @param type   the {@link Alert.AlertType} determining the dialog's icon and default buttons
     * @param header the header text for the dialog, or {@code null} to omit the header
     * @param text   the detailed message to display in the dialog content area
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert msg = new Alert(type);
        msg.setHeaderText(header);
        msg.setContentText(text);

        if (owner != null) {
            msg.initOwner(owner);
        }
        msg.showAndWait();
    }
    private MessageAlert() {}
}