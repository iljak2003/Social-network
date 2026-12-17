package ru.university.krasnoperov.exception;

public class FollowBlockedException extends BusinessException {
    public FollowBlockedException() {
        super("Подписка невозможна из-за блокировки.");
    }
}
