package ru.university.krasnoperov.exception;

public class UserNotInBlackListException extends BusinessException {
    public UserNotInBlackListException() {
        super("Пользователя нет в чёрном списке.");
    }
}
