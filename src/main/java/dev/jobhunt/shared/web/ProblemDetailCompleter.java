package dev.jobhunt.shared.web;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.net.URI;

/**
 * Makes sure every {@link ProblemDetail} leaving the API carries a {@code instance} (Jackson omits
 * null instances) and, as a generic fallback, a {@code type} when a handler set none. Handlers name the kind of error.
 */
@RestControllerAdvice
class ProblemDetailCompleter implements ResponseBodyAdvice<Object> {

    /** Used only when a handler did not name the kind of error itself. */
    private static final URI FALLBACK_TYPE = URI.create("urn:problem-type:error");

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof ProblemDetail problem) {
            if (problem.getType() == null || "about:blank".equals(problem.getType().toString())) {
                problem.setType(FALLBACK_TYPE);
            }
            if (problem.getInstance() == null) {
                problem.setInstance(URI.create(request.getURI().getRawPath()));
            }
        }
        return body;
    }
}
