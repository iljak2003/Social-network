package ru.university.krasnoperov;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.university.krasnoperov.controller.CmdController;
import ru.university.krasnoperov.exception.*;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.repository.*;
import ru.university.krasnoperov.service.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SocialNetworkTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private Connection connection;
    private UserRepo users;
    private ProfileSevice profiles;
    private RelationService relations;
    private FotoService photos;

    private void setup(boolean h2) throws SQLException {
        Relations links;
        UserFoto albums;
        if (h2) {
            JdbcDataSource source = new JdbcDataSource();
            source.setURL("jdbc:h2:mem:" + UUID.randomUUID());
            connection = source.getConnection();
            users = new UserRepoInDB(source);
            links = new RelationsInDB(source);
            albums = new UserFotoInDB(source);
        } else {
            users = new UserRepoInMemmory();
            links = new RelationsInMemmory(users);
            albums = new UserFotoInMemmory();
        }
        profiles = new ProfileSevice(users, links);
        relations = new RelationService(links, users);
        photos = new FotoService(users, links, albums);
        profiles.createUser(new User(a, "Иван", true, 23, null));
        profiles.createUser(new User(b, "Анна", false, 25, "-"));
    }

    @AfterEach
    void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void invalidChangesPreserveProfileAndSubscriptions(boolean h2) throws SQLException {
        setup(h2);
        relations.follow(a, b);
        assertThrows(DuplicateUserException.class,
                () -> profiles.createUser(new User(a, "Другой", true, 20, "-")));
        assertThrows(InvalidInputException.class, () -> profiles.updateName(a, "  "));
        assertThrows(InvalidInputException.class, () -> profiles.updateAge(a, -1));
        assertThrows(InvalidInputException.class, () -> profiles.updateZodiacSign(a, "x".repeat(12)));
        assertThrows(InvalidInputException.class, () -> profiles.createUser(null));
        assertEquals(List.of(b), relations.getFollowers(a));
        profiles.updateZodiacSign(a, "Овен");
        profiles.updateZodiacSign(a, "-");
        User saved = profiles.getUserById(a).orElseThrow();
        assertNull(saved.getZodiacSign());
        assertEquals("Иван", saved.getName());
        assertEquals(23, saved.getAge());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void blockCancelsBothDirections(boolean h2) throws SQLException {
        setup(h2);
        assertThrows(SameIdException.class, () -> relations.follow(a, a));
        assertThrows(NotFollowingException.class, () -> relations.unFollow(a, b));
        relations.follow(a, b);
        assertThrows(AlreadyFollowingException.class, () -> relations.follow(a, b));
        relations.follow(b, a);
        assertTrue(relations.isFriends(a, b));
        assertThrows(AlreadyFollowingException.class, () -> relations.follow(a, b));
        relations.addToBlackList(a, b);
        assertTrue(relations.getFollowers(a).isEmpty());
        assertTrue(relations.getFollowers(b).isEmpty());
        assertThrows(FollowBlockedException.class, () -> relations.follow(a, b));
        assertThrows(FollowBlockedException.class, () -> relations.follow(b, a));
        assertThrows(UserAlreadyInBlackListException.class, () -> relations.addToBlackList(a, b));
        relations.removeFromBlackList(a, b);
        assertThrows(UserNotInBlackListException.class, () -> relations.removeFromBlackList(a, b));
        relations.follow(b, a);
        profiles.deleteUser(a);
        assertTrue(relations.getFollowers(b).isEmpty());
        assertThrows(UserNotFoundException.class, () -> profiles.deleteUser(a));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void photoAccessAndMissingPhotos(boolean h2) throws SQLException {
        setup(h2);
        assertThrows(InvalidInputException.class, () -> photos.addFoto(b, " "));
        photos.addFoto(b, "pic");
        assertThrows(CantGetPhotosException.class, () -> photos.getFotos(a, b));
        relations.follow(a, b);
        assertEquals(List.of("pic"), photos.getFotos(a, b));
        assertThrows(CantRateException.class, () -> photos.rateFoto(a, b, "pic"));
        assertThrows(CantViewRatingException.class, () -> photos.getFotoLikes(a, b, "pic"));
        relations.follow(b, a);
        photos.rateFoto(a, b, "pic");
        assertThrows(DuplicateFotoException.class, () -> photos.addFoto(b, "pic"));
        assertEquals(1, photos.getFotoLikes(b, b, "pic").orElseThrow());
        photos.deleteFoto(b, "pic");
        assertTrue(photos.getFotoLikes(a, b, "pic").isEmpty());
        assertThrows(FotoNotFoundException.class, () -> photos.rateFoto(a, b, "pic"));
        assertThrows(FotoNotFoundException.class, () -> photos.deleteFoto(b, "pic"));
    }

    @Test
    void databaseFailureKeepsCause() throws SQLException {
        setup(true);
        try (var statement = connection.createStatement()) {
            statement.execute("DROP TABLE data CASCADE");
        }
        DatabaseException error = assertThrows(DatabaseException.class, () -> users.getUserById(a));
        assertInstanceOf(SQLException.class, error.getCause());
    }

    @Test
    void consoleRecoversFromBadInputAndEndOfStream() throws SQLException {
        setup(false);
        Scanner input = new Scanner("1\nОшибка\nнет\n1\nОшибка\ntrue\nabc\n1\nТест\nfalse\n22\n-\n2\nabc\n");
        new CmdController(profiles, relations, photos, input).run();
        assertEquals(3, users.getData().size());
        assertTrue(users.getData().values().stream().anyMatch(user -> user.getName().equals("Тест")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void consoleListsUsersAndHandlesEmptyList(boolean h2) throws SQLException {
        setup(h2);
        String output = listUsers();
        assertTrue(output.contains("Всего пользователей: 2"));
        assertTrue(output.contains(b.toString()));
        assertTrue(output.indexOf(b.toString()) < output.indexOf(a.toString()));
        profiles.deleteUser(a);
        profiles.deleteUser(b);
        assertTrue(listUsers().contains("Зарегистрированных пользователей пока нет."));
    }

    private String listUsers() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            new CmdController(profiles, relations, photos, new Scanner("10\n0\n")).run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
