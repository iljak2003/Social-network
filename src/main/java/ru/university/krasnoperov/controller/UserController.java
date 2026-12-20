package ru.university.krasnoperov.controller;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.university.krasnoperov.api.CreateUserRequest;
import ru.university.krasnoperov.api.UpdateUserRequest;
import ru.university.krasnoperov.exception.InvalidInputException;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.service.ProfileSevice;
import ru.university.krasnoperov.service.FotoService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
public class UserController {
    private final ProfileSevice profiles;

    private final FotoService photos;

    public UserController(ProfileSevice profiles, FotoService photos) {
        this.photos = photos;
        this.profiles = profiles;
    }

    @PostMapping
    public User create(@RequestBody CreateUserRequest request) {
        if (request.getAge() == null || request.getSex() == null) {
            throw new InvalidInputException("Укажите возраст и пол.");
        }
        return profiles.createUser(new User(UUID.randomUUID(), request.getName(),
                request.getSex(), request.getAge(), request.getZodiacSign()));
    }

    @GetMapping
    public List<User> list() {
        return profiles.getAllUsers();
    }

    @GetMapping("/{id}")
    public User get(@PathVariable UUID id) {
        return profiles.getUserById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    @PatchMapping("/{id}")
    @Transactional
    public User update(@PathVariable UUID id, @RequestBody UpdateUserRequest request) {
        User user = null;
        if (request.getName() != null) {
            user = profiles.updateName(id, request.getName());
        }
        if (request.getAge() != null) {
            user = profiles.updateAge(id, request.getAge());
        }
        if (request.getSex() != null) {
            user = profiles.updateSex(id, request.getSex());
        }
        if (request.getZodiacSign() != null) {
            user = profiles.updateZodiacSign(id, request.getZodiacSign());
        }
        if (user == null) {
            throw new InvalidInputException("Укажите хотя бы одно изменение.");
        }
        return user;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        var files = photos.albumFiles(id);
        profiles.deleteUser(id);
        photos.removeFiles(files);
    }
}
