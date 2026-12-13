package com.utn.chapterone.services;

import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

final class ServiceValidationHelper {

    private ServiceValidationHelper() {
    }

    static String requireNonBlank(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(errorMessage);
        }
        return value.trim();
    }

    static <T> void ensureUniqueName(
            Optional<T> existing,
            Function<T, Integer> idExtractor,
            Integer currentId,
            String conflictMessage
    ) {
        existing
                .filter(found -> currentId == null || !Objects.equals(idExtractor.apply(found), currentId))
                .ifPresent(found -> {
                    throw new ConflictException(conflictMessage);
                });
    }
}
