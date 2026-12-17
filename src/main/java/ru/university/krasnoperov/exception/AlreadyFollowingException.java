package ru.university.krasnoperov.exception;

public class AlreadyFollowingException extends BusinessException {
    public AlreadyFollowingException() {
        super("Вы уже подписаны на этого пользователя.");
    }
}
