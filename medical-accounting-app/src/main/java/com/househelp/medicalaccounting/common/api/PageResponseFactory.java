package com.househelp.medicalaccounting.common.api;

import com.househelp.medicalaccounting.api.common.PageResponse;
import org.springframework.data.domain.Page;

public final class PageResponseFactory {

    private PageResponseFactory() {
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                page.hasNext(),
                page.hasPrevious()
        );
    }
}
