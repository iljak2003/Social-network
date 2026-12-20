package ru.university.krasnoperov.repository;

import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.stereotype.Repository;
import ru.university.krasnoperov.exception.DatabaseException;
import ru.university.krasnoperov.exception.DuplicateUserException;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepoInDB implements UserRepo {

    private final DataSource dataSource;

    public UserRepoInDB(DataSource dataSource) {
        this.dataSource = new TransactionAwareDataSourceProxy(dataSource);
        initializationTable();
    }

    private void initializationTable() {
        String sql = """
                Create table if not exists data(
                id UUID Primary key,
                name VARCHAR(100) not null,
                sex BOOLEAN not null,
                age INT not null,
                zodiac_sign VARCHAR(11)
                );
                """;

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public User addUser(User newUser) {
        String sql = """
                INSERT INTO data(id, name, sex, age, zodiac_sign)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setObject(1, newUser.getId());
            preparedStatement.setObject(2, newUser.getName());
            preparedStatement.setObject(3, newUser.getSex());
            preparedStatement.setObject(4, newUser.getAge());
            preparedStatement.setObject(5, newUser.getZodiacSign());

            preparedStatement.executeUpdate();

            return newUser;

        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateUserException();
            }
            throw new DatabaseException(e);
        }

    }

    @Override
    public Optional<User> getUserById(UUID id) {
        String sql = """
                SELECT * FROM data
                where id = ?
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {

            preparedStatement.setObject(1, id);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (!resultSet.next()) {
                return Optional.empty();
            }

            User user = new User(
                    resultSet.getObject("id", UUID.class),
                    resultSet.getString("name"),
                    resultSet.getBoolean("sex"),
                    resultSet.getInt("age"),
                    resultSet.getString("zodiac_sign")
            );
            return Optional.of(user);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public boolean deleteUser(UUID id) {
        String sql = """
                DELETE FROM data
                where id = ?
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, id);

            return preparedStatement.executeUpdate() != 0;
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public User updateUser(User updateUser) {
        String sql = """
                UPDATE data
                set name = ?,
                    sex = ?,
                    age = ?,
                    zodiac_sign = ?
                    where id = ?;
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setObject(1, updateUser.getName());
            preparedStatement.setObject(2, updateUser.getSex());
            preparedStatement.setObject(3, updateUser.getAge());
            preparedStatement.setObject(4, updateUser.getZodiacSign());
            preparedStatement.setObject(5, updateUser.getId());

            if (preparedStatement.executeUpdate() == 0) {
                throw new UserNotFoundException(updateUser.getId());
            }


            return updateUser;


        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }


    @Override
    public Map<UUID, User> getData() {
        String sql = """
                SELECT * FROM data
                """;

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {


            Map<UUID, User> data = new HashMap<>();
            while (resultSet.next()) {
                User user = new User(
                        resultSet.getObject("id", UUID.class),
                        resultSet.getString("name"),
                        resultSet.getBoolean("sex"),
                        resultSet.getInt("age"),
                        resultSet.getString("zodiac_sign")
                );
                data.put(user.getId(), user);
            }
            return data;
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }
}
