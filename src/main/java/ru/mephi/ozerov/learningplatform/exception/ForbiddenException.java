package ru.mephi.ozerov.learningplatform.exception;

/** Аутентификация есть, но роль или владелец объекта не позволяют выполнить операцию (HTTP 403). */
public class ForbiddenException extends DomainException {

    public ForbiddenException(String message) {
        super(message);
    }
}
