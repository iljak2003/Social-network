package ru.university.krasnoperov.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import ru.university.krasnoperov.exception.*;

import java.io.IOException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handle(BusinessException error) {
        HttpStatus status = switch (error) {
            case UserNotFoundException e -> HttpStatus.NOT_FOUND;
            case FotoNotFoundException e -> HttpStatus.NOT_FOUND;
            case InvalidInputException e -> HttpStatus.BAD_REQUEST;
            case SameIdException e -> HttpStatus.BAD_REQUEST;
            case CantGetPhotosException e -> HttpStatus.FORBIDDEN;
            case CantViewPhotosException e -> HttpStatus.FORBIDDEN;
            case CantRateException e -> HttpStatus.FORBIDDEN;
            case CantViewRatingException e -> HttpStatus.FORBIDDEN;
            case FollowBlockedException e -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, error.getMessage());
    }

    @ExceptionHandler({DatabaseException.class, IOException.class})
    public ProblemDetail storageFailure(Exception error) {
        System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR, "Ошибка хранения данных", error);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Ошибка хранения данных.");
    }
}
