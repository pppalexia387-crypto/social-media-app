package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.domain.Tuple;
import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database repository for managing Friendship entities in a PostgreSQL database.
 */
public class FriendshipDbRepo implements Repository<Tuple<Integer, Integer>, Friendship> {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final Validator<Friendship> validator;

    /**
     * Constructs a new FriendshipDbRepo.
     *
     * @param dbUrl      the database connection URL
     * @param dbUser     the database username
     * @param dbPassword the database password
     * @param validator  the validator for Friendship entities
     */
    public FriendshipDbRepo(String dbUrl, String dbUser, String dbPassword, Validator<Friendship> validator) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.validator = validator;
    }

    /**
     * Retrieves all Friendship entities from the database.
     *
     * @return an Iterable containing all friendships
     * @throws RepoException if a database error occurs
     */
    @Override
    public Iterable<Friendship> findAll() {
        String sql = "SELECT * FROM friendships";
        List<Friendship> res = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery(sql)) {

            while (rs.next()) {
                int id1 = rs.getInt("id1");
                int id2 = rs.getInt("id2");
                Instant createdAt = rs.getTimestamp("friends_from").toInstant();
                Friendship friendship = new Friendship(id1, id2, createdAt);
                res.add(friendship);
            }
            return res;
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Finds a Friendship by its composite ID.
     *
     * @param id the composite ID (Tuple) of the friendship to search for
     * @return an Optional containing the found friendship, or empty if not found
     * @throws IllegalArgumentException if the ID or its components are null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<Friendship> findOne(Tuple<Integer, Integer> id) {
        if (id == null || id.getLeft() == null || id.getRight() == null) {
            throw new IllegalArgumentException("Ids cannot be null!");
        }

        String sql = "SELECT * FROM friendships WHERE id1=? AND id2=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id.getLeft());
            ps.setInt(2, id.getRight());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Instant createdAt = rs.getTimestamp("friends_from").toInstant();
                    Friendship friendship = new Friendship(id.getLeft(), id.getRight(), createdAt);
                    return Optional.of(friendship);
                } else {
                    return Optional.empty();
                }
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Saves a new Friendship to the database.
     *
     * @param entity the Friendship entity to be saved
     * @return an empty Optional if the save was successful, or an Optional containing the entity if it already exists
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<Friendship> save(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null!");
        }

        validator.validate(entity);
        Tuple<Integer, Integer> id = new Tuple<>(entity.getUser1Id(), entity.getUser2Id());

        if (findOne(id).isPresent()) {
            return Optional.of(entity);
        }

        String sql = "INSERT INTO friendships(id1,id2,friends_from) VALUES (?,?,?)";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, entity.getUser1Id());
            ps.setInt(2, entity.getUser2Id());
            ps.setTimestamp(3, Timestamp.from(entity.getFriendsFrom()));

            if (ps.executeUpdate() == 1) {
                return Optional.empty();
            } else {
                return Optional.of(entity);
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Deletes a Friendship from the database by its composite ID.
     *
     * @param id the composite ID (Tuple) of the friendship to delete
     * @return an Optional containing the deleted friendship, or empty if it did not exist
     * @throws IllegalArgumentException if the ID or its components are null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<Friendship> delete(Tuple<Integer, Integer> id) {
        if (id == null || id.getLeft() == null || id.getRight() == null) {
            throw new IllegalArgumentException("Id cannot be null!");
        }

        Optional<Friendship> res = findOne(id);
        if (res.isEmpty()) {
            return Optional.empty();
        }

        String sql = "DELETE FROM friendships WHERE id1=? AND id2=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id.getLeft());
            ps.setInt(2, id.getRight());

            if (ps.executeUpdate() == 1) {
                return res;
            } else {
                return Optional.empty();
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Updates an existing Friendship in the database.
     *
     * @param entity the Friendship entity with updated fields
     * @return an empty Optional if the update was successful, or an Optional containing the entity if it did not exist
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<Friendship> update(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null");
        }

        validator.validate(entity);

        Tuple<Integer, Integer> id = new Tuple<>(entity.getUser1Id(), entity.getUser2Id());
        if (findOne(id).isEmpty()) {
            return Optional.of(entity);
        }

        String sql = "UPDATE friendships SET friends_from=? WHERE id1=? AND id2=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.from(entity.getFriendsFrom()));
            ps.setInt(2, entity.getUser1Id());
            ps.setInt(3, entity.getUser2Id());

            if (ps.executeUpdate() == 1) {
                return Optional.empty();
            } else {
                return Optional.of(entity);
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Retrieves a paginated list of friends for the specified user.
     *
     * @param id       the ID of the user whose friends are to be retrieved
     * @param pageable pagination parameters (0-indexed page number and page size)
     * @return a {@link Page} containing the user's friends on the requested page and the total friend count
     * @throws IllegalArgumentException if {@code id} or {@code pageable} is null, or if pagination parameters are invalid
     * @throws RepoException            if a database access error occurs
     */
    public Page<UserProfile> findFriendsOnPage(Integer id, Pageable pageable) {
        if (id == null) {
            throw new IllegalArgumentException("User ID cannot be null!");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null!");
        }

        String selectSql = "SELECT u.id, username, name, bio " +
                "FROM friendships " +
                "JOIN user_profiles u ON (id1 = u.id OR id2 = u.id) " +
                "WHERE u.id != ? AND (id1 = ? OR id2 = ?) " +
                "ORDER BY u.id LIMIT ? OFFSET ?";
        String countSql = "SELECT COUNT(*) FROM friendships WHERE (id1 = ? OR id2 = ?)";

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps1 = conn.prepareStatement(selectSql);
             PreparedStatement ps2 = conn.prepareStatement(countSql)) {

            ps1.setInt(1, id);
            ps1.setInt(2, id);
            ps1.setInt(3, id);
            ps1.setInt(4, pageable.getPageSize());
            ps1.setInt(5, pageable.getPageSize() * pageable.getPageNumber());

            ps2.setInt(1, id);
            ps2.setInt(2, id);

            try (ResultSet rs1 = ps1.executeQuery();
                 ResultSet rs2 = ps2.executeQuery()) {

                List<UserProfile> friends = new ArrayList<>();
                while (rs1.next()) {
                    int friendId = rs1.getInt("id");
                    String name = rs1.getString("name");
                    String username = rs1.getString("username");
                    String bio = rs1.getString("bio");

                    UserProfile userP = new UserProfile(name, username, bio, "", false, false, 0, 0, 0);
                    userP.setId(friendId);
                    friends.add(userP);
                }

                int count = 0;
                if (rs2.next()) {
                    count = rs2.getInt(1);
                }

                return new Page<>(friends, count);
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }
}