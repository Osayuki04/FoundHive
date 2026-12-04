package com.foundhive.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * One page of results, in the shape our API promises to send.
 *
 * <p>We copy Spring's {@link Page} into our own record instead of sending it as it is, so the JSON
 * stays the same even if Spring changes its class one day.
 *
 * @param content       the items on this page
 * @param page          which page this is, counting from 0
 * @param size          how many items fit on one page
 * @param totalElements how many items there are on all pages together
 * @param totalPages    how many pages there are
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> convert) {
        return new PageResponse<>(
                page.getContent().stream().map(convert).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
