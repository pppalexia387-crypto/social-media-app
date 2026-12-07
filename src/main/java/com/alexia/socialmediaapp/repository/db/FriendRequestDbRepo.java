package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.FriendRequest;
import com.alexia.socialmediaapp.domain.FriendRequestStatus;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.repository.Repository;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-backed implementation of {@link Repository} for managing {@link FriendRequest} entities.
 * <p>
 * Performs CRUD operations against the {@code friend_requests} relational database table
 * and validates entities using the configured {@link Validator} before persisting changes.
 */
public class FriendRequestDbRepo implements Repository<Integer, FriendRequest> {

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final Validator<FriendRequest> validator;

    /**
     * Constructs a new {@code FriendRequestDbRepo} with the specified database credentials and validator.
     *
     * @param dbUrl      the JDBC URL of the target database
     * @param dbUser     the username for database authentication
     * @param dbPassword the password for database authentication
     * @param validator  the validator used to validate {@link FriendRequest} entities prior to persistence
     */
    public FriendRequestDbRepo(String dbUrl, String dbUser, String dbPassword, Validator<FriendRequest> validator) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.validator = validator;
    }

    /**
     * Retrieves all friend requests stored in the database.
     *
     * @return an {@link Iterable} containing all {@link FriendRequest} entities
     * @throws RepoException if a database access error occurs
     */
    @Override
    public Iterable<FriendRequest> findAll() {
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM friend_requests");
             ResultSet rs = ps.executeQuery();
        ) {
            List<FriendRequest> res = new ArrayList<>();
            while (rs.next()) {
                Integer id = rs.getInt("id");
                Integer fromId = rs.getInt("from_id");
                Integer toId = rs.getInt("to_id");
                FriendRequestStatus status = FriendRequestStatus.valueOf(rs.getString("status"));
                Instant date = rs.getTimestamp("date").toInstant();
                FriendRequest req = new FriendRequest(fromId, toId, status, date);
                req.setId(id);
                res.add(req);
            }
            return res;
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Retrieves a friend request by its unique identifier.
     *
     * @param integer the ID of the friend request to retrieve; must not be {@code null}
     * @return an {@link Optional} containing the matching {@link FriendRequest},
     *         or {@link Optional#empty()} if no record exists with the given ID
     * @throws IllegalArgumentException if {@code integer} is {@code null}
     * @throws RepoException            if a database access error occurs
     */
    @Override
    public Optional<FriendRequest> findOne(Integer integer) {
        if (integer == null)
            throw new IllegalArgumentException("id cannot be null!");
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM friend_requests WHERE id=?");
        ) {
            ps.setInt(1, integer);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Integer id = rs.getInt("id");
                    Integer fromId = rs.getInt("from_id");
                    Integer toId = rs.getInt("to_id");
                    FriendRequestStatus status = FriendRequestStatus.valueOf(rs.getString("status"));
                    Instant date = rs.getTimestamp("date").toInstant();
                    FriendRequest req = new FriendRequest(fromId, toId, status, date);
                    req.setId(id);
                    return Optional.of(req);
                }
                return Optional.empty();
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Validates and persists a new friend request in the database.
     * <p>
     * If the insert succeeds, the database-generated ID is assigned to the given {@code entity}.
     *
     * @param entity the {@link FriendRequest} to save; must not be {@code null}
     * @return {@link Optional#empty()} if the entity was successfully saved,
     *         or an {@link Optional} containing the {@code entity} if the insert failed
     * @throws IllegalArgumentException if {@code entity} is {@code null}
     * @throws RepoException            if a database access error occurs
     */
    @Override
    public Optional<FriendRequest> save(FriendRequest entity) {
        if (entity == null)
            throw new IllegalArgumentException("Request cannot be null!");
        validator.validate(entity);

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement("INSERT INTO friend_requests(from_id, to_id, status, date) VALUES (?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
        ) {
            ps.setInt(1, entity.getFromId());
            ps.setInt(2, entity.getToId());
            ps.setTimestamp(4, Timestamp.from(entity.getDate()));
            ps.setString(3, entity.getStatus().name());
            if (ps.executeUpdate() == 1) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next())
                        entity.setId(rs.getInt(1));
                    return Optional.empty();
                }
            } else return Optional.of(entity);
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Deletes the friend request with the specified ID from the database.
     *
     * @param integer the ID of the friend request to delete; must not be {@code null}
     * @return an {@link Optional} containing the deleted {@link FriendRequest} if it existed and was removed,
     *         or {@link Optional#empty()} if no matching record was found or deleted
     * @throws IllegalArgumentException if {@code integer} is {@code null}
     * @throws RepoException            if a database access error occurs
     */
    @Override
    public Optional<FriendRequest> delete(Integer integer) {
        if (integer == null)
            throw new IllegalArgumentException("Id cannot be null!");
        Optional<FriendRequest> res = findOne(integer);
        if (res.isEmpty())
            return res;
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement("DELETE FROM friend_requests WHERE id=?");
        ) {
            ps.setInt(1, integer);
            if (ps.executeUpdate() == 1) {
                return res;
            } else return Optional.empty();
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Validates and updates an existing friend request in the database.
     *
     * @param entity the {@link FriendRequest} with updated fields; must not be {@code null} and must have a non-null ID
     * @return {@link Optional#empty()} if the entity was successfully updated,
     *         or an {@link Optional} containing the {@code entity} if no record with its ID exists
     * @throws IllegalArgumentException if {@code entity} or its ID is {@code null}
     * @throws RepoException            if a database access error occurs
     */
    @Override
    public Optional<FriendRequest> update(FriendRequest entity) {
        if (entity == null || entity.getId() == null)
            throw new IllegalArgumentException("Friend request cannot be null!");
        validator.validate(entity);
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement("UPDATE friend_requests SET from_id=?, to_id=?,status=?,date=? WHERE id=?");
        ) {
            ps.setInt(1, entity.getFromId());
            ps.setInt(2, entity.getToId());
            ps.setString(3, entity.getStatus().name());
            ps.setTimestamp(4, Timestamp.from(entity.getDate()));
            ps.setInt(5, entity.getId());
            if (ps.executeUpdate() == 1)
                return Optional.empty();
            else return Optional.of(entity);
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }
}