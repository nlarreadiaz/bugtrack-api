package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.ChangeStatusRequest;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import dev.nlarrea.bugtrack.bug.dto.PageResponse;
import dev.nlarrea.bugtrack.docs.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Bugs")
@RestController
@RequestMapping("/bugs")
public class BugController {

    private final BugService bugService;

    public BugController(BugService bugService) {
        this.bugService = bugService;
    }

    @Operation(summary = "List and filter bugs (administrator)")
    @SecurityRequirement(name = OpenApiConfig.ADMIN_TOKEN)
    @GetMapping
    public PageResponse<BugResponse> search(
            @RequestParam(required = false) BugStatus status,
            @RequestParam(required = false) BugPriority priority,
            @RequestParam(required = false) BugOrigin origin,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bugService.search(status, priority, origin, page, size);
    }

    @Operation(summary = "Create a bug (StoryTest AI)")
    @SecurityRequirement(name = OpenApiConfig.API_KEY)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse create(@Valid @RequestBody CreateBugRequest request) {
        return bugService.createFromStoryTestAi(request);
    }

    @Operation(summary = "Approve a bug or change its status (administrator)")
    @SecurityRequirement(name = OpenApiConfig.ADMIN_TOKEN)
    @PatchMapping("/{id}")
    public BugResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return bugService.changeStatus(id, request.status());
    }
}
