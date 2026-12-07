package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database repository for managing UserProfile entities in a PostgreSQL database.
 */
public class UserProfileDbRepo implements PagingRepository<Integer, UserProfile> {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final Validator<UserProfile> validator;

    /**
     * Constructs a new UserProfileDbRepo.
     *
     * @param dbUrl      the database connection URL
     * @param dbUser     the database username
     * @param dbPassword the database password
     * @param validator  the validator for UserProfile entities
     */
    public UserProfileDbRepo(String dbUrl, String dbUser, String dbPassword, Validator<UserProfile> validator) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.validator = validator;
    }

    /**
     * Retrieves all UserProfile entities from the database.
     *
     * @return an Iterable containing all user profiles
     * @throws RepoException if a database error occurs
     */
    @Override
    public Iterable<UserProfile> findAll() {
        List<UserProfile> users = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
            String sql = "SELECT * FROM user_profiles";

            try (Statement s = conn.createStatement()) {
                try (ResultSet rs = s.executeQuery(sql)) {

                    while (rs.next()) {
                        int id = rs.getInt("id");
                        String name = rs.getString("name");
                        String username = rs.getString("username");

                        UserProfile user = new UserProfile(name, username);
                        user.setId(id);
                        users.add(user);
                    }
                }
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }

        return users;
    }

    /**
     * Finds a UserProfile by its ID.
     *
     * @param id the ID of the user profile to search for
     * @return an Optional containing the found user profile, or empty if not found
     * @throws IllegalArgumentException if the ID is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserProfile> findOne(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null!");
        }

        String sql = "SELECT * FROM user_profiles WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int retrievedId = rs.getInt("id");
                    String name = rs.getString("name");
                    String userName = rs.getString("username");

                    UserProfile userP = new UserProfile(name, userName);
                    userP.setId(retrievedId);

                    return Optional.of(userP);
                } else {
                    return Optional.empty();
                }
            }

        } catch (SQLException exp) {
            throw new RepoException("Error finding user by ID: " + id, exp);
        }
    }

    /**
     * Saves a new UserProfile to the database.
     *
     * @param entity the UserProfile entity to be saved
     * @return an empty Optional if the save was successful, or an Optional containing the entity if it already exists
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserProfile> save(UserProfile entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must be not null");
        }

        validator.validate(entity);

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
            String sql = "INSERT INTO user_profiles(id,name,username) VALUES (?,?,?)";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, entity.getId());
                ps.setString(2, entity.getName());
                ps.setString(3, entity.getUserName());

                if (ps.executeUpdate() == 1) {
                    return Optional.empty();
                } else {
                    return Optional.of(entity);
                }
            }
        } catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }

    /**
     * Deletes a UserProfile from the database by its ID.
     *
     * @param id the ID of the user profile to delete
     * @return an Optional containing the deleted user profile, or empty if it did not exist
     * @throws IllegalArgumentException if the ID is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserProfile> delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null!");
        }

        Optional<UserProfile> res = findOne(id);
        if (res.isPresent()) {
            String sql = "DELETE FROM user_profiles WHERE id=?";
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
        } else {
            return Optional.empty();
        }
    }

    /**
     * Updates an existing UserProfile in the database.
     * As per the repository contract, returns the entity if the ID is not found.
     *
     * @param entity the UserProfile entity with updated fields
     * @return an empty Optional if the update was successful, or an Optional containing the entity if it did not exist
     * @throws IllegalArgumentException if the entity is null
     * @throws RepoException          if a database error occurs
     */
    @Override
    public Optional<UserProfile> update(UserProfile entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity cannot be null!");
        }

        validator.validate(entity);

        if (findOne(entity.getId()).isEmpty()) {
            return Optional.of(entity);
        }

        String sql = "UPDATE user_profiles SET name=?,username=? WHERE id=?;";
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, entity.getName());
            ps.setString(2, entity.getUserName());
            ps.setInt(3, entity.getId());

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
     * {@inheritDoc}
     *
     * <p>Records are ordered by {@code id} in ascending order using zero-based page indexing.
     *
     * @throws RepoException if a database access error occurs while executing the queries
     */
    @Override
    public Page<UserProfile> findAllOnPage(Pageable pageable)  {
        if(pageable==null)
            throw new IllegalArgumentException("pageable cannot be null!");

        try(Connection conn= DriverManager.getConnection(dbUrl,dbUser,dbPassword);
            PreparedStatement ps1 = conn.prepareStatement("SELECT * FROM user_profiles ORDER BY id LIMIT ? OFFSET ?");
            PreparedStatement ps2=conn.prepareStatement("SELECT COUNT(*) FROM user_profiles");
        ){
            ps1.setInt(1,pageable.getPageSize());
            ps1.setInt(2,pageable.getPageSize()*pageable.getPageNumber());
            try(ResultSet rs1= ps1.executeQuery();
            ResultSet rs2=ps2.executeQuery();
            )
            {
                List<UserProfile> userList= new ArrayList<>();
                while(rs1.next()){
                    int id=rs1.getInt("id");
                    String name=rs1.getString("name");
                    String username=rs1.getString("username");
                    UserProfile userP= new UserProfile(name,username);
                    userP.setId(id);
                    userList.add(userP);
                }

                int count=0;
                if(rs2.next())
                    count=rs2.getInt(1);

                return new Page<>(userList,count);
            }


        }
        catch (SQLException exp) {
            throw new RepoException(exp.getMessage(), exp);
        }
    }
}