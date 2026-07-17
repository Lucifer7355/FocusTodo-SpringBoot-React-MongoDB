package com.clevertap.todo.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard API error envelope")
public class ErrorResponse {

    @Schema(example = "false")
    private boolean success;

    @Schema(example = "TODO_NOT_FOUND")
    private String code;

    @Schema(example = "Todo not found with id: abc")
    private String message;

    private List<FieldErrorDetail> fieldErrors;

    private Map<String, Object> details;

    private String path;

    private Instant timestamp;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldErrorDetail {
        private String field;
        private String message;
        private Object rejectedValue;
    }
}
