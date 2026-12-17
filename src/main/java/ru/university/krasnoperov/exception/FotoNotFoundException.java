package ru.university.krasnoperov.exception;

public class FotoNotFoundException extends BusinessException {
    public FotoNotFoundException() {
        super("Фото с таким названием не найдено.");
    }
}
