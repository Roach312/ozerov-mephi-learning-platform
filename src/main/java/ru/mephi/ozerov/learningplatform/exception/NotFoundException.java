package ru.mephi.ozerov.learningplatform.exception;

/** Запрошенный объект не существует (HTTP 404). */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String entity, Object id) {
        return new NotFoundException("Не найдено: %s с id=%s".formatted(entity, id));
    }
}
