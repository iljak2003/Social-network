package ru.university.krasnoperov.exception;

public class UserAlreadyInBlackListException extends BusinessException {
    public UserAlreadyInBlackListException() {
        super("Пользователь уже в чёрном списке.");
    }
}
