package ru.university.krasnoperov.repository;

import ru.university.krasnoperov.exception.DuplicateFotoException;
import ru.university.krasnoperov.exception.FotoNotFoundException;

import java.util.*;

public class UserFotoInMemmory implements UserFoto {

    private final Map<UUID, Map<String, Integer>> fotos = new HashMap<>();

    @Override
    public void addFoto(UUID id, String name) {
        Map<String, Integer> userFoto = fotos.computeIfAbsent(id, k -> new HashMap<>());

        if (userFoto.putIfAbsent(name, 0) != null) {
            throw new DuplicateFotoException();
        }
    }

    @Override
    public void delFoto(UUID id, String name) {
        Map<String, Integer> userFoto = fotos.get(id);

        if (userFoto == null || userFoto.remove(name) == null) {
            throw new FotoNotFoundException();
        }
    }

    @Override
    public void rateFoto(UUID id, String name) {
        Map<String, Integer> userFoto = fotos.get(id);

        if (userFoto == null || userFoto.computeIfPresent(name, (key, likes) -> likes + 1) == null) {
            throw new FotoNotFoundException();
        }
    }

    @Override
    public Optional<Integer> getLikes(UUID id, String name) {
        Map<String, Integer> userFoto = fotos.get(id);
        if (userFoto == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(userFoto.get(name));
    }

    @Override
    public List<String> getFotos(UUID id) {
        Map<String, Integer> userFoto = fotos.get(id);
        if (userFoto == null) {
            return List.of();
        }
        return userFoto.keySet().stream().toList();
    }
}
