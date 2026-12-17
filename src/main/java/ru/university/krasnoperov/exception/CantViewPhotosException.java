package ru.university.krasnoperov.exception;

import java.util.UUID;

public class CantViewPhotosException extends BusinessException {
    public CantViewPhotosException(UUID id) {
        super("Нет доступа к фото пользователя " + id);
    }
}
