package ru.university.krasnoperov.service;

import org.springframework.stereotype.Service;
import ru.university.krasnoperov.exception.InvalidInputException;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.repository.Relations;
import ru.university.krasnoperov.repository.UserRepo;

import java.util.*;

@Service
public class ProfileSevice {
    private final UserRepo userRepo;
    private final Relations relations;

    public ProfileSevice(UserRepo userRepo, Relations relations) {
        this.userRepo = userRepo;
        this.relations = relations;
    }


    public User createUser(User newUser) {
        if (newUser == null || newUser.getId() == null) {
            throw new InvalidInputException("Укажите пользователя и его ID.");
        }
        validateName(newUser.getName());
        validateAge(newUser.getAge());
        validateZodiac(newUser.getZodiacSign());
        User created = userRepo.addUser(newUser);
        relations.addUser(created.getId());
        return created;
    }

    private void validateName(String name) {
        if (name == null || name.isBlank() || name.length() > 100) {
            throw new InvalidInputException("Введите непустое имя длиной до 100 символов.");
        }
    }

    private void validateAge(int age) {
        if (age < 0) {
            throw new InvalidInputException("Возраст не может быть отрицательным.");
        }
    }

    private void validateZodiac(String sign) {
        if (sign != null && sign.length() > 11) {
            throw new InvalidInputException("Знак зодиака должен содержать не более 11 символов.");
        }
    }

    public void deleteUser(UUID id) {
        if (id == null || !userRepo.deleteUser(id)) {
            throw new UserNotFoundException(id);
        }
        relations.removeUser(id);
    }

    private User validate(UUID id) {
        if (id == null) {
            throw new UserNotFoundException(id);
        }
        return getUserById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    public User updateName(UUID id, String name) {
        User user = validate(id);
        validateName(name);
        user.setName(name);
        return userRepo.updateUser(user);
    }

    public User updateAge(UUID id, int age) {
        User user = validate(id);
        validateAge(age);
        user.setAge(age);
        return userRepo.updateUser(user);
    }

    public User updateSex(UUID id, boolean sex) {
        User user = validate(id);
        user.setSex(sex);
        return userRepo.updateUser(user);
    }

    public User updateZodiacSign(UUID id, String zodiacSign) {
        User user = validate(id);
        validateZodiac(zodiacSign);
        user.setZodiacSign(zodiacSign);
        return userRepo.updateUser(user);
    }

    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();

        for (User user : userRepo.getData().values()) {
            users.add(user);
        }

        return users;
    }

    public Optional<User> getUserById(UUID id) {
        return userRepo.getUserById(id);
    }

}
