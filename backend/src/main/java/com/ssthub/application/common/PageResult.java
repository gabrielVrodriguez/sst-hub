package com.ssthub.application.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** One page of results plus the totals needed for pagination controls. */
public final class PageResult<T> {

    private final List<T> items;
    private final int page;
    private final int size;
    private final long totalItems;

    public PageResult(List<T> items, PageRequest request, long totalItems) {
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.page = request.getPage();
        this.size = request.getSize();
        this.totalItems = totalItems;
    }

    public <R> PageResult<R> map(Function<T, R> mapper) {
        List<R> mapped = new ArrayList<>(items.size());
        for (T item : items) {
            mapped.add(mapper.apply(item));
        }
        return new PageResult<>(mapped, new PageRequest(page, size), totalItems);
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
        return (int) ((totalItems + size - 1) / size);
    }
}
