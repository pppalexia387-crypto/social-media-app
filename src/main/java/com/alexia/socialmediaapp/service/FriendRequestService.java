package com.alexia.socialmediaapp.service;

import com.alexia.socialmediaapp.domain.FriendRequest;
import com.alexia.socialmediaapp.domain.FriendRequestStatus;
import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.utils.observer.Observable;

import java.util.Optional;

/**
 * Service interface for managing {@link FriendRequest} operations between users.
 *
 * <p>Defines the contract for creating, querying, removing, approving, and rejecting
 * friend requests.
 */
public interface FriendRequestService extends Observable {

    /**
     * Creates and sends a new friend request from one user to another.
     *
     * @param fromId the unique identifier of the user sending the request
     * @param toId   the unique identifier of the user receiving the request
     * @throws ServiceException if a pending request already exists between the users,
     *                          or if the users are already friends
     */
    void addFriendRequest(Integer fromId, Integer toId);

    /**
     * Removes a friend request by its unique identifier.
     *
     * @param requestId the unique identifier of the friend request to remove
     * @return an {@link Optional} containing the removed {@link FriendRequest} if found,
     *         or {@link Optional#empty()} if no matching request exists
     */
    Optional<FriendRequest> removeFriendRequest(Integer requestId);

    /**
     * Approves a pending friend request and establishes a {@link Friendship} between the users.
     *
     * @param requestId   the unique identifier of the friend request to approve
     * @param responderId the unique identifier of the user responding to the request
     * @throws IllegalArgumentException if {@code requestId} or {@code responderId} is {@code null}
     * @throws ServiceException         if the request does not exist, if {@code responderId} is not
     *                                  the recipient, or if the request is not {@link FriendRequestStatus#PENDING}
     */
    void approveFriendRequest(Integer requestId, Integer responderId);

    /**
     * Rejects a pending friend request.
     *
     * @param requestId   the unique identifier of the friend request to reject
     * @param responderId the unique identifier of the user responding to the request
     * @throws IllegalArgumentException if {@code requestId} or {@code responderId} is {@code null}
     * @throws ServiceException         if the request does not exist, if {@code responderId} is not
     *                                  the recipient, or if the request is not {@link FriendRequestStatus#PENDING}
     */
    void rejectFriendRequest(Integer requestId, Integer responderId);

    /**
     * Retrieves a friend request by its unique identifier.
     *
     * @param requestId the unique identifier of the friend request to find
     * @return an {@link Optional} containing the matching {@link FriendRequest},
     *         or {@link Optional#empty()} if not found
     */
    Optional<FriendRequest> findFriendRequest(Integer requestId);

    /**
     * Retrieves all friend requests received by a specific user.
     *
     * @param userId the unique identifier of the recipient user
     * @return an {@link Iterable} of {@link FriendRequest} instances addressed to {@code userId}
     * @throws IllegalArgumentException if {@code userId} is {@code null}
     */
    Iterable<FriendRequest> findReceivedRequests(Integer userId);
}