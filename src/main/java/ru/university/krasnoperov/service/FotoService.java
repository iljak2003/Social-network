package ru.university.krasnoperov.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.university.krasnoperov.exception.InvalidInputException;
import ru.university.krasnoperov.exception.CantGetPhotosException;
import ru.university.krasnoperov.exception.CantRateException;
import ru.university.krasnoperov.exception.CantViewRatingException;
import ru.university.krasnoperov.exception.FotoNotFoundException;
import ru.university.krasnoperov.exception.UserNotFoundException;
import ru.university.krasnoperov.repository.Relations;
import ru.university.krasnoperov.repository.UserFoto;
import ru.university.krasnoperov.repository.UserRepo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FotoService {

    private final UserRepo userRepo;
    private final Relations relations;
    private final UserFoto userFoto;

    @Value("${photos.directory:uploads}")
    private Path directory = Path.of("uploads");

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

    private void checkAccess(UUID urId, UUID targetId){
        validate(urId);
        validate(targetId);

        if (urId.equals(targetId)){
            return;
        }

        boolean subscribed = relations.isSub(urId, targetId) || relations.isFriends(urId, targetId);
        if (blocked(urId, targetId) || !subscribed){
            throw new CantGetPhotosException(targetId);
        }
    }

    public void addFoto(UUID id, String fotoName){
        validate(id);
        validateFoto(fotoName);
        userFoto.addFoto(id, fotoName);
    }

    public void addFoto(UUID id, String fotoName, String fileName){
        validate(id);
        validateFoto(fotoName);
        userFoto.addFoto(id, fotoName, fileName);
    }

    public void deleteFoto(UUID id, String fotoName){
        validate(id);
        validateFoto(fotoName);

        Path path = filePath(id, fotoName);
        userFoto.delFoto(id, fotoName);
        if (path != null){
            removeFile(path);
        }
    }

    private void validateRating(UUID urId, UUID targetId, String fotoName){
        validate(urId);
        validate(targetId);

        if (blocked(urId, targetId) || !relations.isFriends(urId, targetId)) {
            throw new CantRateException(targetId);
        }

        validateFoto(fotoName);
    }

    public void rateFoto(UUID urId, UUID targetId, String fotoName){
        validateRating(urId, targetId, fotoName);
        userFoto.rateFoto(urId, targetId, fotoName);
    }

    public void removeLike(UUID urId, UUID targetId, String fotoName){
        validateRating(urId, targetId, fotoName);
        userFoto.removeLike(urId, targetId, fotoName);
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
        checkAccess(urId, targetId);
        return userFoto.getFotos(targetId);
    }

    public boolean hasLiked(UUID urId, UUID targetId, String fotoName){
        checkAccess(urId, targetId);
        validateFoto(fotoName);
        return userFoto.hasLiked(urId, targetId, fotoName);
    }

    public void uploadFoto(UUID id, String fotoName, MultipartFile file) throws IOException {
        validate(id);
        validateFoto(fotoName);

        if (file == null || file.isEmpty()){
            throw new InvalidInputException("Выберите непустой файл.");
        }

        String fileName = UUID.randomUUID().toString();
        Path path = directory.resolve(fileName);
        Files.createDirectories(directory);

        try {
            file.transferTo(path);
            userFoto.addFoto(id, fotoName, fileName);
        } catch (IOException | RuntimeException e) {
            removeFile(path);
            throw e;
        }
    }

    public byte[] download(UUID urId, UUID targetId, String fotoName) throws IOException {
        checkAccess(urId, targetId);
        validateFoto(fotoName);

        Path path = filePath(targetId, fotoName);
        if (path == null || !Files.isRegularFile(path)){
            throw new FotoNotFoundException();
        }
        return Files.readAllBytes(path);
    }

    private Path filePath(UUID id, String fotoName){
        String fileName = userFoto.getFileName(id, fotoName).orElse(null);
        if (fileName == null){
            return null;
        }
        UUID fileId = UUID.fromString(fileName);
        return directory.resolve(fileId.toString());
    }

    public List<Path> albumFiles(UUID id){
        List<Path> files = new ArrayList<>();
        for (String fotoName : userFoto.getFotos(id)){
            Path path = filePath(id, fotoName);
            if (path != null){
                files.add(path);
            }
        }
        return files;
    }

    public void removeFiles(List<Path> files){
        for (Path path : files){
            removeFile(path);
        }
    }

    private void removeFile(Path path){
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            System.err.println("Не удалось удалить файл " + path + ": " + e.getMessage());
        }
    }
}
