package com.househelp.medicalaccounting.common.api;

import com.househelp.medicalaccounting.common.error.BadRequestException;
import lombok.experimental.UtilityClass;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Maps a Spring {@link Pageable} (page/size/sort request parameters) onto a whitelist of API sort
 * names and JPA property paths. This keeps clients from passing arbitrary entity properties and
 * yields predictable 400 errors.
 */
@UtilityClass
public class PageableFactory {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    public static Pageable map(Pageable requested,
                               Map<String, String> allowedSorts,
                               String defaultProperty) {
        int page = requested.isPaged() ? requested.getPageNumber() : 0;
        int size = requested.isPaged() ? requested.getPageSize() : DEFAULT_PAGE_SIZE;

        if (page < 0) {
            throw new BadRequestException("Параметр page не может быть отрицательным");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Параметр size должен быть от 1 до " + MAX_PAGE_SIZE);
        }

        List<Sort.Order> orders = new ArrayList<>();
        if (requested.getSort().isUnsorted()) {
            orders.add(Sort.Order.asc(defaultProperty));
        } else {
            for (Sort.Order order : requested.getSort()) {
                String entityProperty = allowedSorts.get(order.getProperty());
                if (entityProperty == null) {
                    throw new BadRequestException(
                            "Сортировка по полю '" + order.getProperty()
                                    + "' не поддерживается. Доступные поля: "
                                    + String.join(", ", allowedSorts.keySet()));
                }
                orders.add(new Sort.Order(order.getDirection(), entityProperty));
            }
        }

        boolean idIsSorted = orders.stream().anyMatch(order -> "id".equals(order.getProperty()));
        if (!idIsSorted) {
            orders.add(Sort.Order.asc("id"));
        }

        return PageRequest.of(page, size, Sort.by(orders));
    }
}
