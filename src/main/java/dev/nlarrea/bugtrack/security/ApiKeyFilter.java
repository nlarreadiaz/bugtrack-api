package dev.nlarrea.bugtrack.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// Not a @Component: SecurityConfig adds it to the security chain
public class ApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-Key";

    private final byte[] expectedKey;

    public ApiKeyFilter(String expectedKey) {
        this.expectedKey = expectedKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getHeader(HEADER);
        if (key != null && isValid(key)) {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    "storytest-ai", null, AuthorityUtils.createAuthorityList("ROLE_STORYTEST")));
            SecurityContextHolder.setContext(context);
        }
        // Without a valid key the request goes on as anonymous, and the rules in SecurityConfig decide
        chain.doFilter(request, response);
    }

    // isEqual always takes the same time, so the response time gives no clues about the key
    private boolean isValid(String key) {
        return MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), expectedKey);
    }
}
