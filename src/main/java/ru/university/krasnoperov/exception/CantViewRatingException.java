package ru.university.krasnoperov.exception;

import java.util.UUID;

public class CantViewRatingException extends BusinessException {
    public CantViewRatingException(UUID id) {
        super("Нет доступа к лайкам пользователя " + id);
    }
}
