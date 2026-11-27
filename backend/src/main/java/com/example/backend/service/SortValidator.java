package com.example.backend.service;

import com.example.backend.exception.BadRequestException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

public final class SortValidator {

    private SortValidator() {}

    public static void requireSortableBy(Pageable pageable, List<String> allowedFields) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowedFields.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '" + order.getProperty()
                        + "'. Allowed fields: " + String.join(", ", allowedFields));
            }
        }
    }
}