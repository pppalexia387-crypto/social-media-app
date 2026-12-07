package com.alexia.socialmediaapp.service;

import com.alexia.socialmediaapp.domain.*;
import com.alexia.socialmediaapp.domain.validators.UserAccountValidator;
import com.alexia.socialmediaapp.domain.validators.UserProfileValidator;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.repository.db.PagingRepository;
import com.alexia.socialmediaapp.utils.observer.Observer;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;

import java.util.*;

import static com.alexia.socialmediaapp.domain.UserAccountCriteria.hasEmail;


public class UserServiceImpl implements UserService {
    private final Repository<Integer, UserAccount> accountRepo;
    private final Repository<Integer, UserProfile> profileRepo;
    private final Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo;
    private final Validator<UserAccount> accountValidator;
    private final Validator<UserProfile> profileValidator;
    private final List<Observer> obs = new ArrayList<>();
    /**
     * Constructs a new UserServiceImpl with the necessary repositories and validators.
     *
     * @param accountRepo the repository for managing UserAccount entities
     * @param profileRepo the repository for managing UserProfile entities
     * @param friendshipRepo the repository for managing Friendship entities
     * @param accountValidator the validator for UserAccount entities
     * @param profileValidator the validator for UserProfile entities
     */

        public UserServiceImpl(Repository<Integer, UserAccount> accountRepo,
                               Repository<Integer, UserProfile> profileRepo,
                               Repository<Tuple<Integer, Integer>, Friendship> friendshipRepo,
                               Validator<UserAccount> accountValidator,
                               Validator<UserProfile> profileValidator) {

            this.accountRepo = accountRepo;
            this.profileRepo = profileRepo;
            this.friendshipRepo = friendshipRepo;
            this.accountValidator = accountValidator;
            this.profileValidator = profileValidator;
        }




    /**
     * Adds a new user to the application, creating both an account and a profile.
     *
     * @param email the email address of the user
     * @param phone the phone number of the user
     * @param name the full name of the user
     * @param passwordHash the hashed password of the user
     * @param userName the chosen username for the user
     * @throws ServiceException if the email or username is already taken
     * @throws ValidationException if the created user account or profile is invalid
     * @throws IllegalArgumentException if any of the provided entity fields are null when saving
     * @throws RepoException if a repository error occurs during the save operation
     */
    @Override
    public void addUser(String email, String phone, String name, String passwordHash, String userName) {

        if(!accountRepo.findAll(UserAccountCriteria.hasEmail(email)).isEmpty())
            throw new ServiceException("Email is already taken!");
        if(!profileRepo.findAll(UserProfileCriteria.hasUserName(userName)).isEmpty())
            throw new ServiceException("Username is already taken!");

        UserAccount userA = new UserAccount(email, phone, passwordHash);
        UserProfile userP = new UserProfile(name, userName);

        accountValidator.validate(userA);
        profileValidator.validate(userP);


        accountRepo.save(userA);
        userP.setId(userA.getId());
        profileRepo.save(userP);
        notifyObservers();
    }

    /**
     * Deletes a user and all their associated friendships by their unique ID.
     *
     * @param id the unique identifier of the user to delete
     * @throws IllegalArgumentException if the provided id is null
     * @throws RepoException if a repository error occurs during deletion
     */
    @Override
    public void deleteUser(Integer id) {
        accountRepo.delete(id);
        profileRepo.delete(id);
        deleteAllFriendshipsForUser(id);
        notifyObservers();
    }

    /**
     * Deletes a user and all their associated friendships by their username.
     *
     * @param userName the username of the user to delete
     * @throws ServiceException if no user is found with the given username
     * @throws IllegalArgumentException if the corresponding resolved id is null
     * @throws RepoException if a repository error occurs during deletion
     */
    @Override
    public void deleteUser(String userName) {
        Optional<UserProfile> res = profileRepo.findAll(UserProfileCriteria.hasUserName(userName))
                .stream()
                .findFirst();

        Integer id = res.map(UserProfile::getId)
                .orElseThrow(() -> new ServiceException("Cannot delete: User with username '" + userName + "' not found."));

        accountRepo.delete(id);
        profileRepo.delete(id);
        deleteAllFriendshipsForUser(id);
        notifyObservers();
    }

    /**
     * Private helper method to delete all friendships associated with a specific user ID.
     *
     * @param userId the ID of the user whose friendships should be deleted
     */
    private void deleteAllFriendshipsForUser(Integer userId) {
        friendshipRepo.findAll(
                        FriendshipCriteria.hasFirstUser(userId).or(FriendshipCriteria.hasSecondUser(userId))
                )
                .stream()
                .map(f -> new Tuple<>(f.getUser1Id(), f.getUser2Id()))
                .forEach(friendshipRepo::delete);
    }

    /**
     * Retrieves all user profiles stored in the repository.
     *
     * @return an iterable collection of all UserProfile entities
     * @throws RepoException if a repository error occurs while fetching data
     */
    @Override
    public Iterable<UserProfile> getAllUserProfiles() {
        return profileRepo.findAll();
    }

    /**
     * Retrieves the account details for a specific user.
     *
     * @param id the unique identifier of the user account
     * @return an Optional containing the UserAccount if found, or empty if not found
     * @throws IllegalArgumentException if the provided id is null
     * @throws RepoException if a repository error occurs while fetching data
     */
    @Override
    public Optional<UserAccount> getAccountDetails(Integer id) {
        return accountRepo.findOne(id);
    }

    /**
     * Retrieves the profile details for a specific user.
     *
     * @param id the unique identifier of the user profile
     * @return an Optional containing the UserProfile if found, or empty if not found
     * @throws IllegalArgumentException if the provided id is null
     * @throws RepoException if a repository error occurs while fetching data
     */
    @Override
    public Optional<UserProfile> getProfileDetails(Integer id) {
        return profileRepo.findOne(id);
    }

    /**
     * Verifies the integrity of the stored data, ensuring no duplicate usernames exist.
     *
     * @throws RepoException if corrupt data (like duplicate usernames) is found in the repository
     */
    public void verifyFileIntegrity() {
        profileRepo.iteratorStream()
                .collect( java.util.stream.Collectors.groupingBy(
                        UserProfile::getUserName,
                        java.util.stream.Collectors.counting()
                ))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .findFirst()
                .ifPresent(userName -> {
                    throw new RepoException("Corrupt data: Duplicate username '" + userName + "' found in file.");
                });
    }
    @Override
    public Page<UserProfile> getUsersOnPage(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null!");
        }
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Page number must be >= 0 and page size must be > 0.");
        }
        if (profileRepo instanceof PagingRepository<Integer, UserProfile> pagingRepo) {
            return pagingRepo.findAllOnPage(pageable);
        }
        throw new UnsupportedOperationException("Pagination is only supported for DATABASE repositories.");
    }

    /**
     * Updates the profile details (name, username, and bio) of an existing user.
     *
     * @param id       the unique identifier of the user profile to update
     * @param name     the new full name of the user
     * @param userName the new username for the user (must be unique among all users)
     * @param bio      the new biography text for the user
     * @throws IllegalArgumentException if {@code id} is {@code null}
     * @throws ServiceException         if no user exists with the given {@code id},
     *                                  or if {@code userName} is already taken by another user
     * @throws ValidationException      if the updated user profile fails validation
     * @throws RepoException            if a repository error occurs during lookup or update
     */
    @Override
    public void updateUserProfile(Integer id, String name, String userName, String bio) {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null!");
        }

        UserProfile user = profileRepo.findOne(id)
                .orElseThrow(() -> new ServiceException("User does not exist!"));

        boolean usernameTaken = profileRepo.findAll(UserProfileCriteria.hasUserName(userName))
                .stream()
                .anyMatch(p -> !p.getId().equals(id));
        if (usernameTaken) {
            throw new ServiceException("Username is already taken!");
        }

        user.setName(name);
        user.setUserName(userName);
        user.setBio(bio);

        profileValidator.validate(user);
        profileRepo.update(user);
        notifyObservers();
    }

    @Override
    public void addObserver(Observer o) {
        if(o!=null && !obs.contains(o))obs.add(o);
    }

    @Override
    public void removeObserver(Observer o) {
        if(o!=null)obs.remove(o);

    }

    @Override
    public void notifyObservers() {
        obs.forEach(observer -> observer.update("Users have been updated!"));
    }
}