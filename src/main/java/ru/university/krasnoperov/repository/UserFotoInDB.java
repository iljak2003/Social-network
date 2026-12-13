package ru.university.krasnoperov.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserFotoInDB implements UserFoto{

    private final DataSource dataSource;

    public UserFotoInDB(DataSource dataSource) {
        this.dataSource = dataSource;
        initializationTable();
    }

    private void initializationTable() {
        String sql = """
                Create table if not exists fotos(
                user_id UUID not null,
                name VARCHAR(100) not null,
                likes INT not null,
                PRIMARY KEY (user_id, name),
                FOREIGN KEY (user_id) REFERENCES  data(id) ON DELETE CASCADE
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
    public void addFoto(UUID id, String name) {
        String sql = """
                INSERT INTO fotos(user_id, name, likes)
                values(?, ?, ?)
                """
                ;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);
            preparedStatement.setObject(3, 0);

            preparedStatement.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delFoto(UUID id, String name) {
        String sql = """
                DELETE FROM fotos
                where user_id = ? AND name = ?
                """
                ;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);

            preparedStatement.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void rateFoto(UUID id, String name) {
        String sql = """
                UPDATE fotos
                set likes = likes + 1
                where user_id = ? AND name = ?
                """
                ;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);

            preparedStatement.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public Optional<Integer> getLikes(UUID id, String name) {
        String sql = """
                SELECT likes FROM fotos
                where user_id = ? AND name = ?
                """
                ;

        try (Connection connection = dataSource.getConnection();
        PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                return Optional.of(resultSet.getInt("likes"));
            }

            return Optional.empty();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<String> getFotos(UUID id) {
        String sql = """
                SELECT name FROM fotos
                where user_id = ?
                """
                ;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);

            ResultSet resultSet = preparedStatement.executeQuery();

            List<String> fotos = new ArrayList<>();
            while (resultSet.next()){
                fotos.add(resultSet.getString("name"));
            }

            return fotos;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
