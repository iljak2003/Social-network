package ru.university.krasnoperov;

import org.junit.jupiter.api.Test;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.repository.RelationsInMemmory;
import ru.university.krasnoperov.repository.UserRepoInMemmory;
import ru.university.krasnoperov.service.ProfileSevice;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ProfileSeviceTest {

    @Test
    void testCreateAndValidateUser() {
        UserRepoInMemmory userRepo = new UserRepoInMemmory();
        RelationsInMemmory relations = new RelationsInMemmory(userRepo);
        ProfileSevice service = new ProfileSevice(userRepo, relations);

        String name = "Иван";
        boolean sex = true;
        int age = 25;
        String zodiacSign = "";

        User user = new User(UUID.randomUUID(), name, sex, age, zodiacSign);

        User created = service.createUser(user);

        assertTrue(service.getUserById(created.getId()).isPresent());

        assertThrows(UserNotFoundException.class, () -> {
            service.updateName(UUID.randomUUID(), "Новое имя");
        });
    }
}
