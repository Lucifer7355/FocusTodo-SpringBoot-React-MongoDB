package com.clevertap.todo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Offset-based paginated result with total count")
public class PageResponse<T> {

    private List<T> items;

    @Schema(description = "Total matching documents (independent of offset/limit)", example = "42")
    private long total;

    @Schema(example = "0")
    private int offset;

    @Schema(example = "10")
    private int limit;

    @Schema(example = "true")
    private boolean hasMore;

    public static <T> PageResponse<T> of(List<T> items, long total, int offset, int limit) {
        return PageResponse.<T>builder()
                .items(items)
                .total(total)
                .offset(offset)
                .limit(limit)
                .hasMore(offset + items.size() < total)
                .build();
    }
}
