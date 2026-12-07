package com.alexia.socialmediaapp;

import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.domain.Tuple;
import com.alexia.socialmediaapp.domain.UserAccount;
import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.domain.validators.FriendshipValidator;
import com.alexia.socialmediaapp.domain.validators.UserAccountValidator;
import com.alexia.socialmediaapp.domain.validators.UserProfileValidator;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.repository.*;
import com.alexia.socialmediaapp.service.*;
import com.alexia.socialmediaapp.ui.ConsoleUI;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Properties;

public class Main {

    private static Properties loadProperties(String configFileName) {
        Properties props = new Properties();
        try (InputStream input = Main.class.getClassLoader().getResourceAsStream(configFileName)) {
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

    public static void main(String[] args) {
        try {
            // config
            Properties props = loadProperties("config.properties");

            // validators
            Validator<UserProfile> profileValidator = new UserProfileValidator();
            Validator<UserAccount> accountValidator = new UserAccountValidator();
            Validator<Friendship> friendshipValidator = new FriendshipValidator();

            // lambda validators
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

            // final validators
            profileValidator = profileValidator.andThen(profile);
            accountValidator = accountValidator.andThen(account);
            friendshipValidator = friendshipValidator.andThen(friend);

            // factory
            RepoFactory factory = RepoFactory.createFactory(props);

            // repos
            Repository<Integer, UserProfile> profileRepo = factory.createUserProfileRepo(profileValidator);
            Repository<Integer, UserAccount> accountRepo = factory.createUserAccountRepo(accountValidator);
            Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo = factory.createFriendshipRepo(friendshipValidator);

            // service
            UserServiceImpl userService = new UserServiceImpl(accountRepo, profileRepo, friendshipRepo, accountValidator, profileValidator);
            FriendshipServiceImpl friendshipService = new FriendshipServiceImpl(friendshipRepo, profileRepo, friendshipValidator);
            NetworkServiceImpl networkService = new NetworkServiceImpl(profileRepo, friendshipRepo);

            // integrity checks
            userService.verifyFileIntegrity();
            friendshipService.verifyFileIntegrity();

            // console
            int pageSize = getPageSize(props);
            ConsoleUI consoleUI = new ConsoleUI(userService, friendshipService, networkService, pageSize);
            consoleUI.run();

        } catch (ValidationException | RepoException | ServiceException | IllegalArgumentException | UnsupportedOperationException exp) {
            System.out.println("Application Error: " + exp.getMessage());
            System.exit(1);
        }
    }
}