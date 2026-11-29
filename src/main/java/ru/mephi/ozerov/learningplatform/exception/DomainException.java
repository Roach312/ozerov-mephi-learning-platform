package ru.mephi.ozerov.learningplatform.exception;

/** Базовое исключение бизнес-логики; сообщение предназначено для клиента API. */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
