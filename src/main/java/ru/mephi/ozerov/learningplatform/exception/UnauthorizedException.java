package ru.mephi.ozerov.learningplatform.exception;

/** Нет аутентификации или учётные данные неверны (HTTP 401). */
public class UnauthorizedException extends DomainException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
