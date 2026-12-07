package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.UserAccount;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.repository.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database repository for managing UserAccount entities in a PostgreSQL database.
 */
public class UserAccountDbRepo implements Repository<Integer, UserAccount> {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final Validator<UserAccount> validator;

    /**
     * Constructs a new UserAccountDbRepo.
     *
     * @param dbUrl      the database connection URL
     * @param dbUser     the database username
     * @param dbPassword the database password
     * @param validator  the validator for UserAccount entities
     */
    public UserAccountDbRepo(String dbUrl, String dbUser, String dbPassword, Validator<UserAccount> validator) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.validator = validator;
    }

    /**
     * Retrieves all UserAccount entities from the database.
     *
     * @return an Iterable containing all user accounts
     * @throws RepoException if a database error occurs
     */
    @Override
    public Iterable<UserAccount> findAll() {
        String sql = "SELECT * FROM user_accounts";
        List<UserAccount> res = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String email = rs.getString("email");
                String phone = rs.getString("phone_nr");
                String password = rs.getString("password");
                UserAccount userA = new UserAccount(email, phone, password);
                userA.setId(id);
                res.add(userA);
            }
            return res;
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Finds a UserAccount by its ID.
     *
     * @param id the ID of the user account to search for
     * @return an Optional containing the found user account, or empty if not found
     * @throws IllegalArgumentException if the ID is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserAccount> findOne(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null!");
        }

        String sql = "SELECT * FROM user_accounts WHERE id=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String email = rs.getString("email");
                    String phone = rs.getString("phone_nr");
                    String password = rs.getString("password");
                    UserAccount userA = new UserAccount(email, phone, password);
                    userA.setId(id);
                    return Optional.of(userA);
                } else {
                    return Optional.empty();
                }
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Saves a new UserAccount to the database.
     *
     * @param entity the UserAccount entity to be saved
     * @return an empty Optional if the save was successful, or an Optional containing the entity if it already exists
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserAccount> save(UserAccount entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null!");
        }

        validator.validate(entity);
        String sql = "INSERT INTO user_accounts(email,phone_nr,password,created_at) VALUES(?,?,?,?)";

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, entity.getEmail());
            ps.setString(2, entity.getPhoneNr());
            ps.setString(3, entity.getPassword());
            ps.setTimestamp(4, Timestamp.from(entity.getCreatedAt()));

            if (ps.executeUpdate() == 1) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        entity.setId(rs.getInt(1));
                    }
                }
                return Optional.empty();
            } else {
                return Optional.of(entity);
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Deletes a UserAccount from the database by its ID.
     *
     * @param id the ID of the user account to delete
     * @return an Optional containing the deleted user account, or empty if it did not exist
     * @throws IllegalArgumentException if the ID is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserAccount> delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null");
        }

        Optional<UserAccount> res = findOne(id);
        if (res.isEmpty()) {
            return Optional.empty();
        }

        String sql = "DELETE FROM user_accounts WHERE id=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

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
     * Updates an existing UserAccount in the database.
     *
     * @param entity the UserAccount entity with updated fields
     * @return an empty Optional if the update was successful, or an Optional containing the entity if it did not exist
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserAccount> update(UserAccount entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null");
        }

        validator.validate(entity);
        if (entity.getId() == null || findOne(entity.getId()).isEmpty()) {
            return Optional.of(entity);
        }

        String sql = "UPDATE user_accounts SET email=?,phone_nr=?,password=? WHERE id=?";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, entity.getEmail());
            ps.setString(2, entity.getPhoneNr());
            ps.setString(3, entity.getPassword());
            ps.setInt(4, entity.getId());

            if (ps.executeUpdate() == 1) {
                return Optional.empty();
            } else {
                return Optional.of(entity);
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

}