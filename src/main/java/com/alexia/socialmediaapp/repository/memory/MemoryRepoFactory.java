package com.alexia.socialmediaapp.repository.memory;

import com.alexia.socialmediaapp.domain.*;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.repository.RepoFactory;
import com.alexia.socialmediaapp.repository.Repository;

import java.util.Set;

public class MemoryRepoFactory implements RepoFactory {
    @Override
    public Repository<Integer, UserProfile> createUserProfileRepo(Validator<UserProfile> validator) {
        return new InMemoryRepo<>((Set<Integer> keys)-> keys.stream().mapToInt(id->id).max().orElse(0)+1);
    }

    @Override
    public Repository<Integer, UserAccount> createUserAccountRepo(Validator<UserAccount> validator) {
        return new InMemoryRepo<>((Set<Integer> keys)-> keys.stream().mapToInt(id->id).max().orElse(0)+1);
    }

    @Override
    public Repository<Integer, FriendRequest> createFriendRequestRepo(Validator<FriendRequest> validator) {
        return null;
    }

    @Override
    public Repository<Tuple<Integer, Integer>, Friendship> createFriendshipRepo(Validator<Friendship> validator) {
        return new InMemoryRepo<>();
    }
}
