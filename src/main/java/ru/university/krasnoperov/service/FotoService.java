package ru.university.krasnoperov.service;

import org.springframework.stereotype.Service;
import ru.university.krasnoperov.exception.InvalidInputException;
import ru.university.krasnoperov.exception.CantGetPhotosException;
import ru.university.krasnoperov.exception.CantRateException;
import ru.university.krasnoperov.exception.CantViewRatingException;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.repository.Relations;
import ru.university.krasnoperov.repository.UserFoto;
import ru.university.krasnoperov.repository.UserRepo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FotoService {

    private final UserRepo userRepo;
    private final Relations relations;
    private final UserFoto userFoto;

    public FotoService(UserRepo userRepo, Relations relations, UserFoto userFoto) {
        this.userRepo = userRepo;
        this.relations = relations;
        this.userFoto = userFoto;
    }

    private void validate(UUID id){
        if (id == null || userRepo.getUserById(id).isEmpty()){
            throw new UserNotFoundException(id);
        }
    }

    private boolean blocked(UUID viewer, UUID owner) {
        return relations.isInBL(viewer, owner) || relations.isInBL(owner, viewer);
    }

    private void validateFoto(String name) {
        if (name == null || name.isBlank() || name.length() > 100) {
            throw new InvalidInputException("Введите непустое название фото длиной до 100 символов.");
        }
    }

    public void addFoto(UUID id, String fotoName){
        validate(id);
        validateFoto(fotoName);
        userFoto.addFoto(id, fotoName);
    }

    public void deleteFoto(UUID id, String fotoName){
        validate(id);
        validateFoto(fotoName);
        userFoto.delFoto(id, fotoName);
    }

    public void rateFoto(UUID urId, UUID targetId, String fotoName){
        validate(urId);
        validate(targetId);

        if (blocked(urId, targetId) || !relations.isFriends(urId, targetId)) {
            throw new CantRateException(targetId);
        }

        validateFoto(fotoName);
        userFoto.rateFoto(targetId, fotoName);

    }

    public Optional<Integer> getFotoLikes(UUID urId, UUID targetId, String fotoName){
        validate(urId);
        validate(targetId);

        if (!urId.equals(targetId) && (blocked(urId, targetId) || !relations.isFriends(urId, targetId))) {
            throw new CantViewRatingException(targetId);
        }

        validateFoto(fotoName);
        return userFoto.getLikes(targetId, fotoName);
    }

    public List<String> getFotos(UUID urId, UUID targetId){
        validate(urId);
        validate(targetId);

        if (!urId.equals(targetId) && (blocked(urId, targetId)
                || (!relations.isSub(urId, targetId) && !relations.isFriends(urId, targetId)))) {
            throw new CantGetPhotosException(targetId);
        }

        return userFoto.getFotos(targetId);
    }
}
