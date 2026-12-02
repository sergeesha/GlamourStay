package com.ruzievaepifanova.glamourstay.exception;

// Отдельный тип ошибки позволяет отличать отсутствие записи от нарушения бизнес-правила.
public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String entityName, Long id, String ending) {
        super(entityName + " с идентификатором " + id + " " + ending);
    }
}
