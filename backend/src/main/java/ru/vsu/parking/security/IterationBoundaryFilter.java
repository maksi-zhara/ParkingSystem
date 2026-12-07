package ru.vsu.parking.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/** Closed allow-list for the demonstration snapshot, before Spring Security. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class IterationBoundaryFilter extends OncePerRequestFilter {
    private static final int ITERATION = 2;
    static boolean allowed(String method, String path) {
        String id = "[0-9a-fA-F-]{36}";
        boolean read = method.equals("GET");
        boolean create = method.equals("POST");
        boolean edit = method.equals("PATCH");
        if (path.equals("/api/admin/parking-lots")) return read || create;
        if (path.matches("/api/admin/parking-lots/" + id)) return edit;
        if (path.matches("/api/admin/parking-lots/" + id + "/layout")) return read;
        if (path.matches("/api/admin/parking-lots/" + id + "/levels")) return create;
        if (path.matches("/api/admin/parking-levels/" + id)) return edit;
        if (path.matches("/api/admin/parking-levels/" + id + "/spots")) return create;
        if (path.matches("/api/admin/parking-spots/" + id)) return edit;
        if (ITERATION == 2) return false;
        if (path.equals("/api/auth/login") || path.equals("/api/auth/register")) return create;
        if (path.equals("/api/auth/me")) return read;
        if (path.equals("/api/vehicles")) return read || create;
        if (path.matches("/api/vehicles/" + id)) return edit;
        if (path.matches("/api/vehicles/" + id + "/deactivate")) return create;
        if (path.equals("/api/admin/users")) return read;
        if (path.matches("/api/admin/users/" + id + "/parking-lots")) return method.equals("PUT");
        if (path.equals("/api/parking-lots/available")) return read;
        if (path.matches("/api/parking-lots/(default|" + id + ")/layout")) return read;
        return false;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!allowed(request.getMethod(), request.getServletPath())) {
            response.setStatus(404);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"status\":404,\"message\":\"Функция не входит в эту итерацию\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
