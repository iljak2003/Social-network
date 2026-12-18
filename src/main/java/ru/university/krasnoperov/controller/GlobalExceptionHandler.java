package ru.university.krasnoperov.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.university.krasnoperov.exception.BusinessException;
import ru.university.krasnoperov.exception.DatabaseException;

public class GlobalExceptionHandler {
    @ExceptionHandler({BusinessException.class, DatabaseException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void handleBusinessException() {}
}
