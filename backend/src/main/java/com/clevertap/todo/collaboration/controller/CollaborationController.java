package com.clevertap.todo.collaboration.controller;

import com.clevertap.todo.collaboration.dto.CollaborationResponse;
import com.clevertap.todo.collaboration.dto.CreateCollaborationRequest;
import com.clevertap.todo.collaboration.service.CollaborationService;
import com.clevertap.todo.dto.response.ApiResponse;
import com.clevertap.todo.dto.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/collaborations")
@RequiredArgsConstructor
@Validated
@Tag(name = "Collaborations", description = "Create and join real-time collaboration rooms")
public class CollaborationController {

    private final CollaborationService collaborationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a collaboration room and shareable link")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Room created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ApiResponse<CollaborationResponse>> create(
            @Valid @RequestBody(required = false) CreateCollaborationRequest request) {
        CreateCollaborationRequest body =
                request != null ? request : CreateCollaborationRequest.builder().build();
        CollaborationResponse created = collaborationService.create(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Collaboration room created"));
    }

    @GetMapping("/{collaborationId}")
    @Operation(summary = "Get collaboration room metadata and online presence")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ApiResponse<CollaborationResponse> get(@PathVariable String collaborationId) {
        return ApiResponse.ok(collaborationService.get(collaborationId));
    }

    @GetMapping
    @Operation(summary = "List collaboration rooms for an owner (newest activity first)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Listed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Missing ownerId",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ApiResponse<List<CollaborationResponse>> listByOwner(
            @RequestParam @NotBlank String ownerId) {
        return ApiResponse.ok(collaborationService.listByOwner(ownerId));
    }

    @DeleteMapping("/{collaborationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a collaboration room and its scoped todos")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> delete(@PathVariable String collaborationId) {
        collaborationService.delete(collaborationId);
        return ResponseEntity.noContent().build();
    }
}
