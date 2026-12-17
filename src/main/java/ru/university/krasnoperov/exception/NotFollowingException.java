package ru.university.krasnoperov.exception;

public class NotFollowingException extends BusinessException {
    public NotFollowingException() {
        super("Вы не подписаны на этого пользователя.");
    }
}
