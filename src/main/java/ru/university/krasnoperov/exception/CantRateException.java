package ru.university.krasnoperov.exception;

import java.util.UUID;

public class CantRateException extends BusinessException {
    public CantRateException(UUID id) {
        super("Нельзя оценить фото пользователя " + id);
    }
}
