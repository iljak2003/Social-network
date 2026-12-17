package ru.university.krasnoperov.exception;

public class DuplicateFotoException extends BusinessException {
    public DuplicateFotoException() {
        super("Фото с таким названием уже есть.");
    }
}
