package com.alexia.socialmediaapp;

import com.alexia.socialmediaapp.controller.UserControllers;
import com.alexia.socialmediaapp.domain.*;
import com.alexia.socialmediaapp.domain.validators.*;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.repository.RepoFactory;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.service.*;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Properties;

public class MainApp extends Application {

    private static Properties loadProperties(String configFileName) {
        Properties props = new Properties();
        try (InputStream input = MainApp.class.getClassLoader().getResourceAsStream(configFileName)) {
            if (input == null) {
                throw new IllegalArgumentException("Unable to find '" + configFileName + "' in resources.");
            }
            props.load(input);
        } catch (IOException e) {
            throw new RepoException("Error reading config file: " + e.getMessage(), e);
        }
        return props;
    }

    private static int getPageSize(Properties props) {
        String pageSizeStr = props.getProperty("page.size");
        if (pageSizeStr == null || pageSizeStr.isBlank()) {
            throw new IllegalArgumentException("Missing 'page.size' property in configuration.");
        }

        int pageSize = Integer.parseInt(pageSizeStr.trim());
        if (pageSize <= 0) {
            throw new IllegalArgumentException("'page.size' must be greater than 0.");
        }
        return pageSize;
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        // config
        Properties props = loadProperties("config.properties");
        int pageSize = getPageSize(props);

        // validators
        Validator<UserProfile> profileValidator = new UserProfileValidator();
        Validator<UserAccount> accountValidator = new UserAccountValidator();
        Validator<Friendship> friendshipValidator = new FriendshipValidator();
        Validator<FriendRequest> requestValidator=new FriendRequestValidator();
        Validator<UserProfile> profile = entity -> {
            if (entity.getUserName().length() > 25)
                throw new ValidationException("Username cannot exceed 25 characters!");
        };

        Validator<UserAccount> account = entity -> {
            if (!entity.getPassword().matches(".*[A-Z].*")) {
                throw new ValidationException("Password must contain an uppercase letter!");
            }
            if (!entity.getPassword().matches(".*[!#$<>_].*")) {
                throw new ValidationException("Password must contain a special character (!, #, $, _, <, or >)!");
            }
        };

        Validator<Friendship> friend = entity -> {
            if (entity.getFriendsFrom().isAfter(Instant.now()))
                throw new ValidationException("A friendship cannot be from the future!");
        };

        profileValidator = profileValidator.andThen(profile);
        accountValidator = accountValidator.andThen(account);
        friendshipValidator = friendshipValidator.andThen(friend);

        // factory & repos
        RepoFactory factory = RepoFactory.createFactory(props);
        Repository<Integer, UserProfile> profileRepo = factory.createUserProfileRepo(profileValidator);
        Repository<Integer, UserAccount> accountRepo = factory.createUserAccountRepo(accountValidator);
        Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo = factory.createFriendshipRepo(friendshipValidator);
        Repository<Integer, FriendRequest> requestRepo =factory.createFriendRequestRepo(requestValidator);

        // service
        UserServiceImpl userServiceImpl = new UserServiceImpl(accountRepo, profileRepo, friendshipRepo, accountValidator, profileValidator);
        userServiceImpl.verifyFileIntegrity();
        UserService userService = userServiceImpl;
        FriendshipService friendshipService=new FriendshipServiceImpl(friendshipRepo,profileRepo,friendshipValidator);
        FriendRequestService requestService=new FriendRequestServiceImpl(requestRepo,requestValidator,friendshipRepo);
        // fxml & controller wiring
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/users-view.fxml"));
        Scene scene = new Scene(loader.load());

        UserControllers controller = loader.getController();
        controller.setService(userService,friendshipService,requestService, pageSize);

        primaryStage.setScene(scene);
        primaryStage.setTitle("Users");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}