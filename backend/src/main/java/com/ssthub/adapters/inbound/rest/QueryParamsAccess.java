package com.ssthub.adapters.inbound.rest;

import com.ssthub.application.common.PageRequest;

/** Public entry point to {@link QueryParams} for resources in sub-packages. */
public final class QueryParamsAccess {

    private QueryParamsAccess() {
    }

    public static PageRequest page(String page, String size) {
        return QueryParams.page(page, size);
    }

    public static Long optionalId(String field, String value) {
        return QueryParams.optionalId(field, value);
    }

    public static <E extends Enum<E>> E optionalEnum(String field, String value, Class<E> type) {
        return QueryParams.optionalEnum(field, value, type);
    }
}
