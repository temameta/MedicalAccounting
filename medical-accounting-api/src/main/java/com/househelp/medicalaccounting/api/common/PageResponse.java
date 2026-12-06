package com.househelp.medicalaccounting.api.common;

import java.util.List;

/**
 * Page envelope returned by all list endpoints of the REST API.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean hasNext,
        boolean hasPrevious
) {
}
