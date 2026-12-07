package com.alexia.socialmediaapp.service;

import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.domain.Tuple;
import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.repository.db.FriendshipDbRepo;
import com.alexia.socialmediaapp.utils.observer.Observer;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Implementation of the FriendshipService interface that manages friendship connections
 * between users in the social network.
 */
public class FriendshipServiceImpl implements FriendshipService {
    private final Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo;
    private final Repository<Integer, UserProfile> profileRepo;
    private final Validator<Friendship> friendshipValidator;
    private final List<Observer> obs= new ArrayList<>();
    /**
     * Constructs a FriendshipServiceImpl with the required repositories and validator.
     *
     * @param friendshipRepo the repository for managing Friendship entities
     * @param profileRepo the repository for retrieving UserProfile entities
     * @param friendshipValidator the validator for Friendship entities
     */
    public FriendshipServiceImpl(Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo,
                                 Repository<Integer, UserProfile> profileRepo,
                                 Validator<Friendship> friendshipValidator) {
        this.friendshipRepo = friendshipRepo;
        this.profileRepo = profileRepo;
        this.friendshipValidator = friendshipValidator;
    }

    /**
     * Helper method to find a user's ID based on their username.
     *
     * @param userName the username to search for
     * @return the unique ID of the matching user
     * @throws ServiceException if no user is found with the given username
     * @throws RepoException if a repository error occurs while retrieving user data
     */
    private Integer findUserIdByUserName(String userName) {
        return profileRepo.iteratorStream().filter(user -> user.getUserName().equals(userName)).findFirst().map(UserProfile::getId).orElseThrow(()->new ServiceException("User with username '" + userName + "' not found."));
    }

    /**
     * Creates a new friendship between two users identified by their usernames.
     *
     * @param user1 the username of the first user
     * @param user2 the username of the second user
     * @throws ServiceException if either user does not exist or if they are already friends
     * @throws ValidationException if the resulting friendship entity is invalid
     * @throws IllegalArgumentException if the constructed entity is null
     * @throws RepoException if a repository error occurs during the save operation
     */
    @Override
    public void addFriend(String user1, String user2) {
        Integer id1 = findUserIdByUserName(user1);
        Integer id2 = findUserIdByUserName(user2);

        Friendship friendship = new Friendship(id1, id2);
        friendshipValidator.validate(friendship);

        Optional<Friendship> result = friendshipRepo.save(friendship);
        if (result.isPresent()) {
            throw new ServiceException("These users are already friends.");
        }
        notifyObservers();
    }

    /**
     * Removes an existing friendship between two users identified by their usernames.
     *
     * @param userName1 the username of the first user
     * @param userName2 the username of the second user
     * @throws ServiceException if either user does not exist or if the friendship does not exist
     * @throws IllegalArgumentException if the constructed ID tuple is null
     * @throws RepoException if a repository error occurs during the deletion operation
     */
    @Override
    public void removeFriend(String userName1, String userName2) {
        Integer id1 = findUserIdByUserName(userName1);
        Integer id2 = findUserIdByUserName(userName2);

        Tuple<Integer, Integer> friendshipId = new Tuple<>(Math.min(id1, id2), Math.max(id1, id2));
        Optional<Friendship> result = friendshipRepo.delete(friendshipId);
        if (result.isEmpty()) {
            throw new ServiceException("Friendship does not exist.");
        }
        notifyObservers();
    }

    /**
     * Retrieves all friendships currently stored in the application.
     *
     * @return an iterable collection of all Friendship entities
     * @throws RepoException if a repository error occurs while retrieving friendship data
     */
    @Override
    public Iterable<Friendship> getAllFriendships() {
        return friendshipRepo.findAll();
    }

    /**
     * Verifies the referential integrity of the friendship data, ensuring no friendships
     * exist for deleted or non-existent user IDs.
     *
     * @throws RepoException if corrupt data (friendships with missing users) is found in the repository
     */
    public void verifyFileIntegrity() {
        Predicate<Friendship> firstUserMissing = f -> profileRepo.findOne(f.getUser1Id()).isEmpty();
        Predicate<Friendship> secondUserMissing = f -> profileRepo.findOne(f.getUser2Id()).isEmpty();

        friendshipRepo.findAll(firstUserMissing.or(secondUserMissing))
                .stream()
                .findFirst()
                .ifPresent(f -> {
                    throw new RepoException("Corrupt data: Friendship " + f.getUser1Id() + "/" + f.getUser2Id() + " contains deleted or fake user IDs.");
                });
    }
    @Override
    public Page<UserProfile> getFriendsOnPage(Integer userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null!");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null!");
        }
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Page number must be >= 0 and page size must be > 0.");
        }
        if (profileRepo.findOne(userId).isEmpty()) {
            throw new ServiceException("User with ID " + userId + " does not exist!");
        }
        if (friendshipRepo instanceof FriendshipDbRepo friendshipDbRepo) {
            return friendshipDbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new UnsupportedOperationException("Pagination is only supported for DATABASE repositories.");
    }

    @Override
    public void addObserver(Observer o) {
        if(o!=null && !obs.contains(o))
            obs.add(o);
    }

    @Override
    public void removeObserver(Observer o) {
        if(o!=null)obs.remove(o);
    }

    @Override
    public void notifyObservers() {
        obs.forEach(observer -> observer.update("Friendships have been updated!"));
    }
}