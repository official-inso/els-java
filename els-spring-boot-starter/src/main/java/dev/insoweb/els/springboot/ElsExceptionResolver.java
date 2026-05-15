package dev.insoweb.els.springboot;

import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@link HandlerExceptionResolver} that captures unhandled exceptions in
 * Spring MVC and reports them to ELS. Ordered ahead of Spring's default
 * resolvers so the capture happens even when the framework would render a
 * generic error page.
 *
 * <p>Behavior is controlled by {@link ElsProperties.Middleware}.</p>
 */
public class ElsExceptionResolver implements HandlerExceptionResolver, Ordered {

    private final ElsClient client;
    private final ElsProperties.Middleware settings;

    public ElsExceptionResolver(ElsClient client, ElsProperties.Middleware settings) {
        this.client = client;
        this.settings = settings;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response,
                                         Object handler, Exception ex) {
        if (!settings.isEnabled()) return null;

        CaptureOptions options = CaptureOptions.builder()
                .url(request.getMethod() + " " + request.getRequestURI())
                .level(settings.getLevel() != null ? settings.getLevel() : ElsLevel.CRITICAL)
                .userAgent(request.getHeader("User-Agent"))
                .referrer(request.getHeader("Referer"))
                .language(truncate(request.getHeader("Accept-Language"), 20))
                .meta(httpMeta(request))
                .build();
        client.captureError(ex, options);

        if (settings.getMode() == ElsExceptionMode.CAPTURE_AND_HANDLE) {
            // Suppress the exception. Use sendError so Spring Boot's
            // BasicErrorController (or any configured /error mapping) renders
            // the response — that works for HTML, JSON, and any other
            // content type without forcing a 302 redirect that would break
            // API clients.
            try {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            } catch (IOException ignored) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
            return new ModelAndView();
        }
        return null;  // delegate to next resolver (rethrow path)
    }

    private static Map<String, Object> httpMeta(HttpServletRequest request) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("http.method", request.getMethod());
        if (request.getServerName() != null) meta.put("http.host", request.getServerName());
        meta.put("http.scheme", request.getScheme());
        meta.put("http.path", request.getRequestURI());
        meta.put("http.protocol", request.getProtocol());
        String remote = request.getRemoteAddr();
        if (remote != null) meta.put("http.remoteAddr", remote);
        String requestId = request.getHeader("X-Request-Id");
        if (requestId != null && !requestId.isEmpty()) meta.put("http.requestId", requestId);
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) meta.put("http.forwardedFor", forwardedFor);
        return meta;
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
