package ru.mephi.ozerov.learningplatform.exception;

/** Запрос корректен синтаксически, но нарушает правило предметной области (HTTP 400). */
public class BusinessRuleException extends DomainException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
