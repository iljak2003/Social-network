package ru.university.krasnoperov.exception;

public class DuplicateUserException extends BusinessException {
    public DuplicateUserException() {
        super("Пользователь с таким ID уже существует.");
    }
}
