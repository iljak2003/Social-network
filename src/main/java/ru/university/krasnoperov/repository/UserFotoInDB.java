package ru.university.krasnoperov.repository;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Repository;
import ru.university.krasnoperov.exception.DatabaseException;
import ru.university.krasnoperov.exception.DuplicateFotoException;
import ru.university.krasnoperov.exception.FotoNotFoundException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@DependsOn("userRepoInDB")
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
                file_name VARCHAR(100),
                PRIMARY KEY (user_id, name),
                FOREIGN KEY (user_id) REFERENCES  data(id) ON DELETE CASCADE
                );
                """;

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();) {
            statement.execute(sql);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS photo_likes (
                        owner_id UUID NOT NULL,
                        photo_name VARCHAR(100) NOT NULL,
                        viewer_id UUID NOT NULL REFERENCES data(id) ON DELETE CASCADE,
                        PRIMARY KEY (owner_id, photo_name, viewer_id),
                        FOREIGN KEY (owner_id, photo_name) REFERENCES fotos(user_id, name) ON DELETE CASCADE
                    )
                    """);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }


    @Override
    public void addFoto(UUID id, String name) {
        addFoto(id, name, null);
    }

    @Override
    public void addFoto(UUID id, String name, String fileName) {
        String sql = """
                INSERT INTO fotos(user_id, name, file_name)
                values(?, ?, ?)
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);
            preparedStatement.setObject(3, fileName);

            preparedStatement.executeUpdate();

        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateFotoException();
            }
            throw new DatabaseException(e);
        }
    }



    @Override
    public Optional<String> getFileName(UUID id, String name) {
        String sql = "SELECT file_name FROM fotos WHERE user_id = ? AND name = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            statement.setString(2, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.ofNullable(rows.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void delFoto(UUID id, String name) {
        String sql = """
                DELETE FROM fotos
                where user_id = ? AND name = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);

            if (preparedStatement.executeUpdate() == 0) {
                throw new FotoNotFoundException();
            }

        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void rateFoto(UUID viewer, UUID id, String name) {
        String sql = "INSERT INTO photo_likes(owner_id, photo_name, viewer_id) VALUES (?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            statement.setString(2, name);
            statement.setObject(3, viewer);
            statement.executeUpdate();
        } catch (SQLException e) {
            // The primary key also handles simultaneous clicks from different sessions.
            if ("23505".equals(e.getSQLState())) return;
            if ("23506".equals(e.getSQLState())) throw new FotoNotFoundException();
            throw new DatabaseException(e);
        }
    }

    @Override
    public void removeLike(UUID viewer, UUID id, String name) {
        String sql = "DELETE FROM photo_likes WHERE owner_id = ? AND photo_name = ? AND viewer_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            statement.setString(2, name);
            statement.setObject(3, viewer);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public boolean hasLiked(UUID viewer, UUID id, String name) {
        String sql = "SELECT 1 FROM photo_likes WHERE owner_id = ? AND photo_name = ? AND viewer_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            statement.setString(2, name);
            statement.setObject(3, viewer);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public Optional<Integer> getLikes(UUID id, String name) {
        String sql = """
                SELECT (SELECT COUNT(*) FROM photo_likes l
                        WHERE l.owner_id = f.user_id AND l.photo_name = f.name) AS likes
                FROM fotos f WHERE f.user_id = ? AND f.name = ?
                """;

        try (Connection connection = dataSource.getConnection();
        PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);
            preparedStatement.setObject(2, name);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                return Optional.of(resultSet.getInt("likes"));
            }

            return Optional.empty();

        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public List<String> getFotos(UUID id) {
        String sql = """
                SELECT name FROM fotos
                where user_id = ?
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)){

            preparedStatement.setObject(1, id);

            ResultSet resultSet = preparedStatement.executeQuery();

            List<String> fotos = new ArrayList<>();
            while (resultSet.next()){
                fotos.add(resultSet.getString("name"));
            }

            return fotos;

        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }
}
