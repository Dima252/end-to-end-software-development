package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** The envelope of every list answer. In Part I there is one page, which holds all the elements. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(List<T> all) {
        return new PageResponse<>(all, 0, all.size(), all.size(), all.isEmpty() ? 0 : 1);
    }
}
