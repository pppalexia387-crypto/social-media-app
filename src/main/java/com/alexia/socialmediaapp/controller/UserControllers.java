package com.alexia.socialmediaapp.controller;

import com.alexia.socialmediaapp.domain.FriendRequest;
import com.alexia.socialmediaapp.domain.FriendRequestStatus;
import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.service.FriendRequestService;
import com.alexia.socialmediaapp.service.FriendshipService;
import com.alexia.socialmediaapp.service.UserService;
import com.alexia.socialmediaapp.utils.observer.Observer;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Main JavaFX controller for managing user profiles, friendships, and friend requests.
 *
 * <p>This controller coordinates three synchronized views:
 * <ul>
 *   <li>A paginated table of all registered {@link UserProfile} entities with CRUD actions.</li>
 *   <li>A paginated table of friends belonging to the currently selected user.</li>
 *   <li>A table of incoming {@link FriendRequest} entries for the currently selected user,
 *       supporting sending, approving, and rejecting requests.</li>
 * </ul>
 *
 * <p>Implements {@link Observer} to reactively refresh view models whenever underlying
 * user, friendship, or friend request data changes in the service layer.
 *
 * @see UserService
 * @see FriendshipService
 * @see FriendRequestService
 */
public class UserControllers implements Observer {

    // Users table UI components
    @FXML
    private TableView<UserProfile> usersTable;

    @FXML
    private TableColumn<UserProfile, String> nameColumn;

    @FXML
    private TableColumn<UserProfile, String> usernameColumn;

    @FXML
    private TableColumn<UserProfile, String> bioColumn;

    @FXML
    private Button prevButton;

    @FXML
    private Button nextButton;

    @FXML
    private Label pageLabel;

    // Friends table UI components
    @FXML
    private TableView<UserProfile> friendsTable;

    @FXML
    private TableColumn<UserProfile, String> fNameColumn;

    @FXML
    private TableColumn<UserProfile, String> fUsernameColumn;

    @FXML
    private TableColumn<UserProfile, String> fBioColumn;

    @FXML
    private Button fPrevButton;

    @FXML
    private Button fNextButton;

    @FXML
    private Label fPageLabel;

    // Users pagination state
    private final ObservableList<UserProfile> usersModel = FXCollections.observableArrayList();
    private UserService service;
    private int pageSize;
    private int pageNumber = 0;
    private int totalPages = 1;

    // Friends pagination state
    private FriendshipService fServ;
    private final ObservableList<UserProfile> friendsModel = FXCollections.observableArrayList();
    private int fPageNumber = 0;
    private int fPageSize;
    private int fTotalPages = 1;

    // Friend requests UI components
    @FXML
    private TableView<FriendRequest> requestsTable;

    @FXML
    private TableColumn<FriendRequest, String> reqFromColumn;

    @FXML
    private TableColumn<FriendRequest, FriendRequestStatus> reqStatusColumn;

    @FXML
    private TableColumn<FriendRequest, String> reqDateColumn;

    @FXML
    private TextField targetUsernameField;

    // Friend requests state
    private FriendRequestService frServ;
    private final ObservableList<FriendRequest> requestsModel = FXCollections.observableArrayList();

    /**
     * Injects the required application services, registers this controller as an observer,
     * and triggers the initial data load for all tables.
     *
     * @param serv     the service handling user profile operations
     * @param fServ    the service handling friendship queries and mutations
     * @param frServ   the service handling friend request workflows
     * @param pageSize the maximum number of records displayed per page in both the
     *                 users table and the friends table
     */
    public void setService(UserService serv, FriendshipService fServ, FriendRequestService frServ, int pageSize) {
        this.service = serv;
        this.fServ = fServ;
        this.frServ = frServ;
        this.pageSize = pageSize;
        this.fPageSize = pageSize;

        service.addObserver(this);
        fServ.addObserver(this);
        frServ.addObserver(this);

        loadPage();
        loadPageFriend();
        loadRequests();
    }

    /**
     * Initializes FXML table column bindings, observable list attachments, and selection listeners.
     *
     * <p>Invoked automatically by the {@link FXMLLoader} after all {@code @FXML}-annotated fields
     * have been injected. Selecting a user in {@code usersTable} resets friend pagination and
     * reloads both the friends and received friend requests tables for that user.
     */
    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("userName"));
        bioColumn.setCellValueFactory(new PropertyValueFactory<>("bio"));
        usersTable.setItems(usersModel);

        fNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        fUsernameColumn.setCellValueFactory(new PropertyValueFactory<>("userName"));
        fBioColumn.setCellValueFactory(new PropertyValueFactory<>("bio"));
        friendsTable.setItems(friendsModel);

        reqFromColumn.setCellValueFactory(cellData -> {
            Integer fromId = cellData.getValue().getFromId();
            String display = service.getProfileDetails(fromId)
                    .map(UserProfile::getUserName)
                    .orElse("User #" + fromId);
            return new SimpleStringProperty(display);
        });
        reqStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        reqDateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        requestsTable.setItems(requestsModel);

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldUser, newUser) -> {
            if (newUser != null) {
                fPageNumber = 0;
                loadPageFriend();
                loadRequests();
            } else {
                friendsModel.clear();
                requestsModel.clear();
            }
        });
    }

    /**
     * Loads the current page of user profiles from {@link UserService} and updates the
     * users table model and pagination controls.
     *
     * <p>If the current {@code pageNumber} exceeds the recalculated total page count
     * (for example, after deleting the last user on a page), the page index is clamped
     * to the last valid page and reloaded.
     */
    private void loadPage() {
        Page<UserProfile> page = service.getUsersOnPage(new Pageable(pageNumber, pageSize));

        int totalElements = page.getTotalNumberOfElements();
        totalPages = Math.max(1, (int) Math.ceil((double) totalElements / pageSize));

        if (pageNumber >= totalPages) {
            pageNumber = totalPages - 1;
            loadPage();
            return;
        }

        usersModel.clear();
        for (UserProfile user : page.getElementsOnPage()) {
            usersModel.add(user);
        }

        pageLabel.setText("Page " + (pageNumber + 1) + " of " + totalPages);
        prevButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber >= totalPages - 1);
    }

    /**
     * Loads the current page of friends for the user selected in {@code usersTable}
     * and updates the friends table model and pagination controls.
     *
     * <p>Does nothing if no user is currently selected. If {@code fPageNumber} exceeds
     * the recalculated total page count, the page index is clamped and reloaded.
     */
    private void loadPageFriend() {
        UserProfile selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;
        Page<UserProfile> page = fServ.getFriendsOnPage(selected.getId(), new Pageable(fPageNumber, fPageSize));

        int totalElements = page.getTotalNumberOfElements();
        fTotalPages = Math.max(1, (int) Math.ceil((double) totalElements / fPageSize));

        if (fPageNumber >= fTotalPages) {
            fPageNumber = fTotalPages - 1;
            loadPageFriend();
            return;
        }

        friendsModel.clear();
        for (UserProfile user : page.getElementsOnPage()) {
            friendsModel.add(user);
        }

        fPageLabel.setText("Page " + (fPageNumber + 1) + " of " + fTotalPages);
        fPrevButton.setDisable(fPageNumber == 0);
        fNextButton.setDisable(fPageNumber >= fTotalPages - 1);
    }

    /**
     * Reloads all incoming friend requests for the currently selected user into {@code requestsModel}.
     * Clears the model if no user is selected.
     */
    private void loadRequests() {
        UserProfile selected = usersTable.getSelectionModel().getSelectedItem();
        requestsModel.clear();
        if (selected == null) {
            return;
        }
        for (FriendRequest req : frServ.findReceivedRequests(selected.getId())) {
            requestsModel.add(req);
        }
    }

    /**
     * Handles the "Send Request" button action.
     *
     * <p>Validates that a sender is selected in {@code usersTable} and that the username
     * entered in {@code targetUsernameField} resolves to an existing user (case-insensitive),
     * then delegates creation to {@link FriendRequestService#addFriendRequest(Integer, Integer)}.
     * Displays an error or confirmation alert based on the outcome.
     */
    @FXML
    private void onSendRequest() {
        Stage owner = (Stage) usersTable.getScene().getWindow();
        UserProfile sender = usersTable.getSelectionModel().getSelectedItem();

        if (sender == null) {
            MessageAlert.showErrorMessage(owner, "Select a user from the Users table first!");
            return;
        }

        String targetUsername = targetUsernameField.getText().trim();
        if (targetUsername.isEmpty()) {
            MessageAlert.showErrorMessage(owner, "Enter a username to send a friend request to!");
            return;
        }

        UserProfile target = null;
        for (UserProfile u : service.getAllUserProfiles()) {
            if (u.getUserName().equalsIgnoreCase(targetUsername)) {
                target = u;
                break;
            }
        }

        if (target == null) {
            MessageAlert.showErrorMessage(owner, "User '" + targetUsername + "' does not exist!");
            return;
        }

        try {
            frServ.addFriendRequest(sender.getId(), target.getId());
            targetUsernameField.clear();
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.initOwner(owner);
            alert.setTitle("Success");
            alert.setHeaderText(null);
            alert.setContentText("Friend request sent to " + target.getUserName() + "!");
            alert.showAndWait();
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(owner, e.getMessage());
        }
    }

    /**
     * Handles the "Accept Request" button action by approving the selected incoming
     * friend request on behalf of the currently selected user.
     * Displays an error dialog if selection is incomplete or the operation fails.
     */
    @FXML
    private void onAcceptRequest() {
        Stage owner = (Stage) usersTable.getScene().getWindow();
        UserProfile responder = usersTable.getSelectionModel().getSelectedItem();
        FriendRequest selectedReq = requestsTable.getSelectionModel().getSelectedItem();

        if (responder == null || selectedReq == null) {
            MessageAlert.showErrorMessage(owner, "Select a user and a received friend request first!");
            return;
        }

        try {
            frServ.approveFriendRequest(selectedReq.getId(), responder.getId());
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(owner, e.getMessage());
        }
    }

    /**
     * Handles the "Reject Request" button action by rejecting the selected incoming
     * friend request on behalf of the currently selected user.
     * Displays an error dialog if selection is incomplete or the operation fails.
     */
    @FXML
    private void onRejectRequest() {
        Stage owner = (Stage) usersTable.getScene().getWindow();
        UserProfile responder = usersTable.getSelectionModel().getSelectedItem();
        FriendRequest selectedReq = requestsTable.getSelectionModel().getSelectedItem();

        if (responder == null || selectedReq == null) {
            MessageAlert.showErrorMessage(owner, "Select a user and a received friend request first!");
            return;
        }

        try {
            frServ.rejectFriendRequest(selectedReq.getId(), responder.getId());
        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(owner, e.getMessage());
        }
    }

    /**
     * Navigates to the previous page of the users table, if available.
     */
    @FXML
    private void onPrevPage() {
        if (pageNumber > 0) {
            pageNumber--;
            loadPage();
        }
    }

    /**
     * Navigates to the previous page of the friends table, if available.
     */
    @FXML
    private void onPrevPageFriend() {
        if (fPageNumber > 0) {
            fPageNumber--;
            loadPageFriend();
        }
    }

    /**
     * Navigates to the next page of the users table, if available.
     */
    @FXML
    private void onNextPage() {
        if (pageNumber < totalPages - 1) {
            pageNumber++;
            loadPage();
        }
    }

    /**
     * Navigates to the next page of the friends table, if available.
     */
    @FXML
    private void onNextPageFriend() {
        if (fPageNumber < fTotalPages - 1) {
            fPageNumber++;
            loadPageFriend();
        }
    }

    /**
     * Handles the "Add User" button action by opening the user form dialog in creation mode.
     */
    @FXML
    private void onAddUser() {
        showEditUserDialog(null);
    }

    /**
     * Handles the "Edit User" button action by opening the user form dialog populated
     * with the currently selected user. Shows an error alert if no user is selected.
     */
    @FXML
    private void onEditUser() {
        UserProfile selected = usersTable.getSelectionModel().getSelectedItem();
        Stage owner = (Stage) usersTable.getScene().getWindow();
        if (selected == null) {
            MessageAlert.showErrorMessage(owner, "You must select a user before editing!");
            return;
        }
        showEditUserDialog(selected);
    }

    /**
     * Loads and displays the modal user add/edit dialog ({@code /views/edit-user-view.fxml}).
     *
     * @param user the {@link UserProfile} to edit, or {@code null} to create a new user
     */
    private void showEditUserDialog(UserProfile user) {
        Stage owner = (Stage) usersTable.getScene().getWindow();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/edit-user-view.fxml"));
            Parent root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Add User" : "Edit User");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(owner);
            dialogStage.setScene(new Scene(root));

            EditUserController controller = loader.getController();
            controller.setService(service, dialogStage, user);

            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(owner, "Could not open user form: " + e.getMessage());
        }
    }

    /**
     * Handles the "Delete User" button action.
     *
     * <p>Prompts the operator for confirmation before deleting the currently selected user
     * via {@link UserService#deleteUser(Integer)}. Displays an error alert if no user is
     * selected or if deletion fails.
     */
    @FXML
    private void onDeleteUser() {
        UserProfile selected = usersTable.getSelectionModel().getSelectedItem();
        Stage owner = (Stage) usersTable.getScene().getWindow();
        if (selected == null) {
            MessageAlert.showErrorMessage(owner, "You must select an user before deleting!");
            return;
        }
        if (MessageAlert.showConfirmationMessage(owner, "Confirmation", "Are you sure you want to delete " + selected.getUserName() + "?"))
            try {
                service.deleteUser(selected.getId());
            } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException e) {
                MessageAlert.showErrorMessage(owner, e.getMessage());
            }
    }

    /**
     * Refreshes the users and friends tables in response to an observed service event,
     * preserving the current user selection if the previously selected user remains on
     * the active page.
     *
     * @param message event descriptor emitted by the observed service
     */
    @Override
    public void update(String message) {
        UserProfile selected = usersTable.getSelectionModel().getSelectedItem();
        Integer selectedId = (selected != null) ? selected.getId() : null;

        loadPage();

        if (selectedId != null) {
            for (UserProfile u : usersModel) {
                if (u.getId().equals(selectedId)) {
                    usersTable.getSelectionModel().select(u);
                    break;
                }
            }
        }
        loadPageFriend();
    }
}