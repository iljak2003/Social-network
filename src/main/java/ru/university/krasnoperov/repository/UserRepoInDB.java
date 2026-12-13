package ru.university.krasnoperov.repository;

import ru.university.krasnoperov.model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class UserRepoInDB implements UserRepo {

    private final DataSource dataSource;

    public UserRepoInDB(DataSource dataSource) {
        this.dataSource = dataSource;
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
             Statement statement = connection.createStatement();) {
            statement.execute(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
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

        } catch (Exception e) {

            throw new RuntimeException(e);

        }

    }

    @Override
    public Optional<User> getUserById(UUID id) {
        String sql = """
                SELECT * FROM data
                where id = ?
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql);
        ) {

            preparedStatement.setObject(1, id);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (!resultSet.next()) {
                return Optional.empty();
            }

            String zoidiacSign = resultSet.getObject("zodiac_sign", String.class);

            if (zoidiacSign == null) {
                zoidiacSign = "-";
            }
            User user = new User(
                    resultSet.getObject("id", UUID.class),
                    resultSet.getObject("name", String.class),
                    resultSet.getObject("sex", boolean.class),
                    resultSet.getObject("age", int.class),
                    zoidiacSign
            );
            return Optional.of(user);
        } catch (Exception e) {
            throw new RuntimeException(e);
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
        } catch (Exception e) {
            throw new RuntimeException(e);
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

            preparedStatement.executeUpdate();


            return updateUser;


        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    //дописать кастомный экзепшен и доделать часть кэтч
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
                String zoidiacSign = resultSet.getObject("zodiac_sign", String.class);
                if (zoidiacSign == null) {
                    zoidiacSign = "-";
                }
                User user = new User(
                        resultSet.getObject("id", UUID.class),
                        resultSet.getObject("name", String.class),
                        resultSet.getObject("sex", boolean.class),
                        resultSet.getObject("age", int.class),
                        zoidiacSign
                );
                data.put(user.getId(), user);
            }
            return data;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
