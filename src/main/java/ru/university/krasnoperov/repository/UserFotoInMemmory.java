package ru.university.krasnoperov.repository;

import ru.university.krasnoperov.exception.DuplicateFotoException;
import ru.university.krasnoperov.exception.FotoNotFoundException;

import java.util.*;

public class UserFotoInMemmory implements UserFoto {

    private record Key(UUID id, String name) {}
    private final Map<Key, String> files = new HashMap<>();
    private final Map<UUID, Map<String, Set<UUID>>> fotos = new HashMap<>();

    @Override
    public void addFoto(UUID id, String name) {
        Map<String, Set<UUID>> userFoto = fotos.computeIfAbsent(id, k -> new HashMap<>());

        if (userFoto.putIfAbsent(name, new HashSet<>()) != null) {
            throw new DuplicateFotoException();
        }
    }

    @Override
    public void addFoto(UUID id, String name, String fileName) {
        addFoto(id, name);
        if (fileName != null) {
            files.put(new Key(id, name), fileName);
        }
    }

    @Override
    public Optional<String> getFileName(UUID id, String name) {
        return Optional.ofNullable(files.get(new Key(id, name)));
    }

    @Override
    public void delFoto(UUID id, String name) {
        Map<String, Set<UUID>> userFoto = fotos.get(id);

        if (userFoto == null || userFoto.remove(name) == null) {
            throw new FotoNotFoundException();
        }
        files.remove(new Key(id, name));
    }

    @Override
    public void rateFoto(UUID viewer, UUID id, String name) {
        Set<UUID> likes = fotos.getOrDefault(id, Map.of()).get(name);
        if (likes == null) throw new FotoNotFoundException();
        likes.add(viewer);
    }

    @Override
    public void removeLike(UUID viewer, UUID id, String name) {
        Set<UUID> likes = fotos.getOrDefault(id, Map.of()).get(name);
        if (likes != null) {
            likes.remove(viewer);
        }
    }

    @Override
    public boolean hasLiked(UUID viewer, UUID id, String name) {
        return fotos.getOrDefault(id, Map.of()).getOrDefault(name, Set.of()).contains(viewer);
    }

    @Override
    public Optional<Integer> getLikes(UUID id, String name) {
        return Optional.ofNullable(fotos.getOrDefault(id, Map.of()).get(name)).map(Set::size);
    }

    @Override
    public List<String> getFotos(UUID id) {
        Map<String, Set<UUID>> userFoto = fotos.get(id);
        if (userFoto == null) {
            return List.of();
        }
        return userFoto.keySet().stream().toList();
    }
}
