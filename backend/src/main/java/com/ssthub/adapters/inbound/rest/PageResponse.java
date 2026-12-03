package com.ssthub.adapters.inbound.rest;

import com.ssthub.application.common.PageResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Pagination envelope shared by every list endpoint (api-conventions). */
public class PageResponse<T> {

    private List<T> items = new ArrayList<>();
    private int page;
    private int size;
    private long totalItems;
    private int totalPages;

    public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> mapper) {
        PageResponse<T> response = new PageResponse<>();
        for (S item : result.getItems()) {
            response.items.add(mapper.apply(item));
        }
        response.page = result.getPage();
        response.size = result.getSize();
        response.totalItems = result.getTotalItems();
        response.totalPages = result.getTotalPages();
        return response;
    }

    public List<T> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public int getTotalPages() {
        return totalPages;
    }
}
