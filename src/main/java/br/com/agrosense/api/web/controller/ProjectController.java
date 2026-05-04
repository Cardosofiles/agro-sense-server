package br.com.agrosense.api.web.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import br.com.agrosense.api.application.dto.request.ProjectRequestDTO;
import br.com.agrosense.api.application.dto.response.ProjectResponseDTO;
import br.com.agrosense.api.application.service.ProjectService;
import br.com.agrosense.api.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Project management — requires JWT")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "List all projects for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Project list returned")
    public ResponseEntity<List<ProjectResponseDTO>> list(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(projectService.listByOwner(currentUser));
    }

    @PostMapping
    @Operation(summary = "Create a new project")
    @ApiResponse(responseCode = "201", description = "Project created")
    @ApiResponse(responseCode = "400", description = "Invalid input")
    public ResponseEntity<ProjectResponseDTO> create(@Valid @RequestBody ProjectRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.create(request, currentUser));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a project")
    @ApiResponse(responseCode = "200", description = "Project updated")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Project not found")
    public ResponseEntity<ProjectResponseDTO> update(@PathVariable Long id,
            @Valid @RequestBody ProjectRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(projectService.update(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a project")
    @ApiResponse(responseCode = "204", description = "Project deleted")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Project not found")
    public ResponseEntity<Void> delete(@PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        projectService.delete(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
