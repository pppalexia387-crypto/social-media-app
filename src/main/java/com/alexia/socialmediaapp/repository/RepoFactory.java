package com.alexia.socialmediaapp.repository;

import com.alexia.socialmediaapp.domain.*;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.repository.db.DbRepoFactory;
import com.alexia.socialmediaapp.repository.file.FileRepoFactory;
import com.alexia.socialmediaapp.repository.memory.MemoryRepoFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Supplier;

/**
 * Factory interface for abstracting repository creation.
 */
public interface RepoFactory {
    /**
     * Creates a repository for managing user profiles.
     *
     * @param validator the validator used to enforce user profile rules
     * @return a configured repository instance for UserProfile entities
     */
    Repository<Integer, UserProfile> createUserProfileRepo(Validator<UserProfile> validator);

    /**
     * Creates a repository for managing user accounts.
     *
     * @param validator the validator used to enforce user account rules
     * @return a configured repository instance for UserAccount entities
     */
    Repository<Integer, UserAccount> createUserAccountRepo(Validator<UserAccount> validator);

    /**
     * Creates a repository for managing friend requests.
     *
     * @param validator the validator used to enforce request rules
     * @return a configured repository instance for FriendRequest entities
     */
    Repository<Integer, FriendRequest> createFriendRequestRepo(Validator<FriendRequest> validator);

    /**
     * Creates a repository for managing friendships.
     *
     * @param validator the validator used to enforce friendship rules
     * @return a configured repository instance for Friendship entities
     */
    Repository<Tuple<Integer, Integer>, Friendship> createFriendshipRepo(Validator<Friendship> validator);
    /**
     * Instantiates the appropriate RepoFactory implementation (Memory, File, or Database)
     * based on the provided configuration properties.
     *
     * @param props the loaded configuration properties
     * @return a configured instance of RepoFactory based on the 'repo.type' property
     * @throws RepoException if properties are null, missing required keys, or contain an invalid repository type
     */
    static RepoFactory createFactory(Properties props) {
        if (props == null) {
            throw new RepoException("Configuration properties cannot be null.");
        }

        String typeStr = props.getProperty("repo.type");
        if (typeStr == null) {
            throw new RepoException("Missing 'repo.type' property in configuration.");
        }

        RepoType repoType;
        try {
            repoType = RepoType.valueOf(typeStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RepoException("Unknown 'repo.type' value in config: '" + typeStr + "'", e);
        }

        Map<RepoType, Supplier<RepoFactory>> suppliers = new HashMap<>();

        suppliers.put(RepoType.MEMORY, MemoryRepoFactory::new);

        suppliers.put(RepoType.DATABASE, () -> {
            String dbUrl = props.getProperty("db.url");
            String dbUser = props.getProperty("db.user");
            String dbPass = props.getProperty("db.password");

            if (dbUrl == null || dbUser == null || dbPass == null || dbUrl.isBlank() || dbUser.isBlank() || dbPass.isBlank()) {
                throw new RepoException("Missing or empty mandatory properties for DATABASE strategy in config.properties. Required: db.url, db.user, db.password");
            }

            return new DbRepoFactory(dbUrl, dbUser, dbPass);
        });

        suppliers.put(RepoType.FILE, () -> {
            String profileFileName = props.getProperty("file.profiles");
            String accountFileName = props.getProperty("file.accounts");
            String friendshipFileName = props.getProperty("file.friendships");

            if (profileFileName == null || accountFileName == null || friendshipFileName == null || profileFileName.isBlank() || accountFileName.isBlank() || friendshipFileName.isBlank()) {
                throw new RepoException("Missing or empty mandatory properties for FILE strategy in config.properties. Required: file.profiles, file.accounts, file.friendships");
            }

            return new FileRepoFactory(profileFileName, accountFileName, friendshipFileName);
        });

        Supplier<RepoFactory> selectedSupplier = suppliers.get(repoType);

        if (selectedSupplier == null) {
            throw new RepoException("No factory configured for RepoType: " + repoType);
        }

        return selectedSupplier.get();
    }
}