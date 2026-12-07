package com.alexia.socialmediaapp.service;

import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.utils.observer.Observable;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;


public interface FriendshipService extends Observable {

    /**
     * Creates a new friendship between two users.
     *
     * @param user1 the username of the first user
     * @param user2 the username of the second user
     * @throws exceptions.ServiceException if the friendship is invalid
     * @throws ServiceException if either user does not exist
     */
    void addFriend(String user1, String user2);

    /**
     * Removes an existing friendship between two users.
     *
     * @param user1 the username of the first user
     * @param user2 the username of the second user
     * @throws ServiceException  if either user or the friendship does not exist
     */
    void removeFriend(String user1, String user2);

    /**
     * Retrieves all active friendships in the network.
     *
     * @return an {@code Iterable} of all friendships
     */
    Iterable<Friendship> getAllFriendships();

    /**
     * Retrieves a paginated list of friends for the specified user.
     *
     * @param userId   the ID of the user whose friends are to be retrieved
     * @param pageable pagination parameters (0-indexed page number and page size)
     * @return a {@link Page} containing the user's friends on the requested page
     * @throws IllegalArgumentException      if {@code userId} or {@code pageable} is null or invalid
     * @throws UnsupportedOperationException if the underlying repository does not support pagination
     */
    Page<UserProfile> getFriendsOnPage(Integer userId, Pageable pageable);
}
