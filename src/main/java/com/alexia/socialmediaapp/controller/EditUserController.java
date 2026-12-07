package com.alexia.socialmediaapp.controller;

import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.service.UserService;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * JavaFX controller for the modal user creation and profile editing dialog.
 *
 * <p>Operates in two mutually exclusive modes determined by the {@link UserProfile}
 * passed to {@link #setService(UserService, Stage, UserProfile)}:
 * <ul>
 *   <li><b>Create mode ({@code user == null}):</b> Displays account credential fields
 *       (email, phone, password) alongside name and username, hiding the bio section.</li>
 *   <li><b>Edit mode ({@code user != null}):</b> Displays the profile bio section and
 *       pre-populates existing user details, hiding account credential fields.</li>
 * </ul>
 *
 * @see UserService
 * @see UserControllers
 */
public class EditUserController {

    @FXML
    private TextField nameField;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField phoneField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextArea bioField;

    @FXML
    private VBox bioBox;

    @FXML
    private GridPane accountBox;

    private UserService service;
    private Stage dialogStage;
    private UserProfile user;

    /**
     * Injects dependencies and configures the dialog layout for either user creation
     * or profile editing.
     *
     * <p>When {@code user} is {@code null}, account registration inputs are shown and
     * the bio section is hidden and excluded from layout calculations. Otherwise, the
     * bio section is shown, account registration inputs are hidden, and the form fields
     * are populated with the user's current profile data.
     *
     * @param service     the service used to persist new users or profile updates
     * @param dialogStage the modal stage hosting this dialog, closed upon save or cancel
     * @param user        the {@link UserProfile} to edit, or {@code null} to create a new user
     */
    public void setService(UserService service, Stage dialogStage, UserProfile user) {
        this.service = service;
        this.dialogStage = dialogStage;
        this.user = user;

        if (user == null) {
            bioBox.setVisible(false);
            bioBox.setManaged(false);
            accountBox.setVisible(true);
            accountBox.setManaged(true);
        } else {
            bioBox.setVisible(true);
            bioBox.setManaged(true);
            accountBox.setVisible(false);
            accountBox.setManaged(false);

            nameField.setText(user.getName());
            usernameField.setText(user.getUserName());
            bioField.setText(user.getBio() != null ? user.getBio() : "");
        }
    }

    /**
     * Handles the "Save" button action.
     *
     * <p>Collects and trims form inputs (preserving whitespace in passwords), then either
     * registers a new user via {@link UserService#addUser(String, String, String, String, String)}
     * or updates the existing profile via {@link UserService#updateUserProfile}. Closes the
     * dialog on success, or displays an error alert if validation or persistence fails.
     */
    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        String username = usernameField.getText().trim();

        try {
            if (user == null) {
                String email = emailField.getText().trim();
                String phone = phoneField.getText().trim();
                String password = passwordField.getText();
                service.addUser(email, phone, name, password, username);
            } else {
                String bio = bioField.getText().trim();
                service.updateUserProfile(user.getId(), name, username, bio);
            }
            dialogStage.close();
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Handles the "Cancel" button action by closing the dialog without saving changes.
     */
    @FXML
    private void onCancel() {
        dialogStage.close();
    }
}