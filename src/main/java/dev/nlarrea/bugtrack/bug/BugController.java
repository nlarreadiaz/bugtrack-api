package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.ChangeStatusRequest;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/bugs")
public class BugController {

    private final BugService bugService;

    public BugController(BugService bugService) {
        this.bugService = bugService;
    }

    @GetMapping
    public List<BugResponse> findAll() {
        return bugService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse create(@RequestBody CreateBugRequest request) {
        return bugService.createFromStoryTestAi(request);
    }

    @PatchMapping("/{id}")
    public BugResponse changeStatus(@PathVariable Long id, @RequestBody ChangeStatusRequest request) {
        return bugService.changeStatus(id, request.status());
    }
}
