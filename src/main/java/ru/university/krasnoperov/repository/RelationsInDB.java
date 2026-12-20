package ru.university.krasnoperov.repository;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Repository;
import ru.university.krasnoperov.exception.DatabaseException;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
@DependsOn("userRepoInDB")
public class RelationsInDB implements Relations {

    private final DataSource dataSource;

    public RelationsInDB(DataSource dataSource) {
        this.dataSource = dataSource;
        initializationTable();
    }

    private void initializationTable() {
        String sql = """
                Create table if not exists relations(
                user_id UUID not null,
                another_user_id UUID not null,
                status VARCHAR(50) not null,
                PRIMARY KEY (user_id, another_user_id, status),
                FOREIGN KEY (user_id) REFERENCES data(id) ON DELETE CASCADE,
                FOREIGN KEY (another_user_id) REFERENCES data(id) ON DELETE CASCADE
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
    public void removeUser(UUID id) {

    }

    @Override
    public void addUser(UUID id) {

    }

    @Override
    public void follow(UUID yourId, UUID idToFollow) {
        String sql = """
                MERGE INTO relations(user_id, another_user_id, status)
                KEY(user_id, another_user_id, status)
                VALUES (?, ?, 'follow')
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, yourId);
            preparedStatement.setObject(2, idToFollow);

            preparedStatement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void unFollow(UUID yourId, UUID idToUnfollow) {
        String sql = """
                DELETE FROM relations
                WHERE user_id = ? AND another_user_id = ? AND status = 'follow'
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, yourId);
            preparedStatement.setObject(2, idToUnfollow);

            preparedStatement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void addToBlackList(UUID yourId, UUID idToAddToBL) {
        String addSql = """
                MERGE INTO relations(user_id, another_user_id, status)
                KEY(user_id, another_user_id, status)
                VALUES (?, ?, 'black_list')
                """;
        String unfollowSql = """
                DELETE FROM relations
                WHERE status = 'follow' AND ((user_id = ? AND another_user_id = ?)
                    OR (user_id = ? AND another_user_id = ?))
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement addStatement = connection.prepareStatement(addSql);
             PreparedStatement unfollowStatement = connection.prepareStatement(unfollowSql)) {
            connection.setAutoCommit(false);
            try {
                addStatement.setObject(1, yourId);
                addStatement.setObject(2, idToAddToBL);
                addStatement.executeUpdate();

                unfollowStatement.setObject(1, yourId);
                unfollowStatement.setObject(2, idToAddToBL);
                unfollowStatement.setObject(3, idToAddToBL);
                unfollowStatement.setObject(4, yourId);
                unfollowStatement.executeUpdate();
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public void removeFromBlackList(UUID yourId, UUID idToRemFrBL) {
        String sql = """
                DELETE FROM relations
                WHERE user_id = ? AND another_user_id = ? AND status = 'black_list'
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, yourId);
            preparedStatement.setObject(2, idToRemFrBL);

            preparedStatement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public boolean isInBL(UUID firstId, UUID secondId) {
        String sql = """
                SELECT 1 FROM relations
                WHERE user_id = ? AND another_user_id = ? AND status = 'black_list'
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, firstId);
            preparedStatement.setObject(2, secondId);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public boolean isFriends(UUID firstId, UUID secondId) {
        if (firstId == null || secondId == null || firstId.equals(secondId)) {
            return false;
        }
        String sql = """
                SELECT COUNT(*) FROM relations
                WHERE status = 'follow'
                AND ((user_id = ? AND another_user_id = ?)
                  OR (user_id = ? AND another_user_id = ?))
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, firstId);
            preparedStatement.setObject(2, secondId);
            preparedStatement.setObject(3, secondId);
            preparedStatement.setObject(4, firstId);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1) == 2;
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public boolean isSub(UUID firstId, UUID secondId) {
        if (firstId == null || secondId == null || firstId.equals(secondId)) {
            return false;
        }

        String sql = """
                SELECT 1 FROM relations
                WHERE user_id = ? AND another_user_id = ? AND status = 'follow'
                AND NOT EXISTS (
                    SELECT 1 FROM relations
                    WHERE user_id = ? AND another_user_id = ? AND status = 'follow'
                )
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, firstId);
            preparedStatement.setObject(2, secondId);
            preparedStatement.setObject(3, secondId);
            preparedStatement.setObject(4, firstId);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public List<UUID> getFol(UUID user) {
        String sql = """
                SELECT another_user_id FROM relations
                WHERE user_id = ? AND status = 'follow'
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, user);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                List<UUID> result = new ArrayList<>();
                while (resultSet.next()) {
                    result.add(resultSet.getObject("another_user_id", UUID.class));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    @Override
    public List<UUID> getBL(UUID user) {
        String sql = """
                SELECT another_user_id FROM relations
                WHERE user_id = ? AND status = 'black_list'
                """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setObject(1, user);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                List<UUID> result = new ArrayList<>();
                while (resultSet.next()) {
                    result.add(resultSet.getObject("another_user_id", UUID.class));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }
}
