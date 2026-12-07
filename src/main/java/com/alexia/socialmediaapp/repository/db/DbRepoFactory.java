package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.*;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.repository.*;

public class DbRepoFactory implements RepoFactory {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;

    public DbRepoFactory(String dbUrl, String dbUser, String dbPassword) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    @Override
    public Repository<Integer, UserProfile> createUserProfileRepo(Validator<UserProfile> validator) {
        return new UserProfileDbRepo(dbUrl, dbUser, dbPassword, validator);
    }

    @Override
    public Repository<Integer, UserAccount> createUserAccountRepo(Validator<UserAccount> validator) {
        return new UserAccountDbRepo(dbUrl, dbUser, dbPassword,validator);
    }

    @Override
    public Repository<Tuple<Integer, Integer>, Friendship> createFriendshipRepo(Validator<Friendship> validator) {
        return new FriendshipDbRepo(dbUrl, dbUser, dbPassword, validator);
    }

    @Override
    public Repository<Integer, FriendRequest> createFriendRequestRepo(Validator<FriendRequest> validator){
        return new FriendRequestDbRepo(dbUrl,dbUser,dbPassword,validator);
    }
}