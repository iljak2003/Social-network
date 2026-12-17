package ru.university.krasnoperov.exception;

import java.sql.SQLException;

public class DatabaseException extends RuntimeException {
    public DatabaseException(SQLException cause) {
        super("Ошибка базы данных. Проверьте подключение и доступ к файлу базы.", cause);
    }
}
