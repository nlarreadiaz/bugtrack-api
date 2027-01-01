package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Public")
@RestController
@RequestMapping("/public")
public class PublicBugController {

    private final BugService bugService;
    private final ReportLimiter reportLimiter;
    private final ReportLimitProperties limitProperties;

    public PublicBugController(BugService bugService, ReportLimiter reportLimiter, ReportLimitProperties limitProperties) {
        this.bugService = bugService;
        this.reportLimiter = reportLimiter;
        this.limitProperties = limitProperties;
    }

    @Operation(summary = "Report a bug. It stays hidden until the administrator approves it")
    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse report(@Valid @RequestBody CreateBugRequest request, HttpServletRequest httpRequest) {
        reportLimiter.registerReport(visitorIp(httpRequest));
        return bugService.createFromWeb(request);
    }

    @Operation(summary = "See the public board")
    @GetMapping("/board")
    public List<BugResponse> board() {
        return bugService.findPublicBoard();
    }

    // Online, every request arrives from the hosting proxy, which sends the real IP in a header.
    // A visitor could invent that header, so we only read it when the configuration names it.
    private String visitorIp(HttpServletRequest request) {
        String header = limitProperties.visitorIpHeader();
        String realIp = StringUtils.hasText(header) ? request.getHeader(header) : null;
        return StringUtils.hasText(realIp) ? realIp : request.getRemoteAddr();
    }
}
