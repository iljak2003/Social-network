package ru.university.krasnoperov.repository;

import ru.university.krasnoperov.model.User;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class UserRepoInDB implements UserRepo{
    @Override
    public User addUser(User newUser) {
        return null;
    }

    @Override
    public Optional<User> getUserById(UUID id) {
        return Optional.empty();
    }

    @Override
    public boolean deleteUser(UUID id) {
        return false;
    }

    @Override
    public User updateUser(User updateUser) {
        return null;
    }

    @Override
    public Map<UUID, User> getData() {
        return Map.of();
    }
}
