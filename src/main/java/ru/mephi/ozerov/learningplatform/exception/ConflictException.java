package ru.mephi.ozerov.learningplatform.exception;

/** Операция конфликтует с текущим состоянием данных: дубликат, удаление при наличии зависимостей (HTTP 409). */
public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(message);
    }
}
