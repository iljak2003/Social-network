package ru.university.krasnoperov.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserFotoInDB implements UserFoto{
    @Override
    public void addFoto(UUID id, String name) {

    }

    @Override
    public void delFoto(UUID id, String name) {

    }

    @Override
    public void rateFoto(UUID id, String name) {

    }

    @Override
    public Optional<Integer> getLikes(UUID id, String name) {
        return Optional.empty();
    }

    @Override
    public List<String> getFotos(UUID id) {
        return List.of();
    }
}
