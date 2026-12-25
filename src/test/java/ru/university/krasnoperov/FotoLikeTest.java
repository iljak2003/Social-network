package ru.university.krasnoperov;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.repository.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FotoLikeTest {
    private final UUID owner = UUID.randomUUID();
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @Test
    void removeLikeInMemory() {
        checkLikes(new UserFotoInMemmory());
    }

    @Test
    void removeLikeInDatabase() throws SQLException {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:" + UUID.randomUUID());
        try (Connection connection = source.getConnection()) {
            UserRepo users = new UserRepoInDB(source);
            users.addUser(new User(owner, "Иван", true, 25, null));
            users.addUser(new User(first, "Анна", false, 24, null));
            users.addUser(new User(second, "Олег", true, 23, null));
            checkLikes(new UserFotoInDB(source));
        }
    }

    private void checkLikes(UserFoto photos) {
        photos.addFoto(owner, "pic");
        photos.addFoto(owner, "other");
        photos.rateFoto(first, owner, "pic");
        photos.rateFoto(second, owner, "pic");
        photos.rateFoto(first, owner, "other");

        photos.removeLike(first, owner, "pic");
        photos.removeLike(first, owner, "pic");
        assertFalse(photos.hasLiked(first, owner, "pic"));
        assertTrue(photos.hasLiked(second, owner, "pic"));
        assertTrue(photos.hasLiked(first, owner, "other"));
        assertEquals(1, photos.getLikes(owner, "pic").orElseThrow());

        photos.rateFoto(first, owner, "pic");
        assertEquals(2, photos.getLikes(owner, "pic").orElseThrow());
    }
}
