package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/public")
public class PublicBugController {

    private final BugService bugService;
    private final ReportLimiter reportLimiter;

    public PublicBugController(BugService bugService, ReportLimiter reportLimiter) {
        this.bugService = bugService;
        this.reportLimiter = reportLimiter;
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse report(@Valid @RequestBody CreateBugRequest request, HttpServletRequest httpRequest) {
        reportLimiter.registerReport(httpRequest.getRemoteAddr());
        return bugService.createFromWeb(request);
    }

    @GetMapping("/board")
    public List<BugResponse> board() {
        return bugService.findPublicBoard();
    }
}
