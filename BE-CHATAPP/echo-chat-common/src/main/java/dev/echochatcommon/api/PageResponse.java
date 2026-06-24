package dev.echochatcommon.api;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        long page,
        long size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
