// 100-PageResponse.java
// Author: Furkan Yavuz Genç
// Description: One page of a longer list. The own type keeps the JSON
// independent of Spring.

package tasks.task;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(List<T> items, int page, int totalPages, long totalItems) {

    static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(),
                page.getTotalElements());
    }
}
