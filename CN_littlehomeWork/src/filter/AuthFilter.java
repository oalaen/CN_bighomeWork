package filter;

import auth.JsonResponse;
import auth.SessionAuth;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@WebFilter(urlPatterns = "/*")
public class AuthFilter implements Filter {
    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
            "/login.html", "/login", "/register", "/recover-password.html", "/recover-password",
            "/chat/css/login.css", "/chat/js/login.js", "/chat/js/recover-password.js", "/chat/js/gVerify.js"
    ));

    @Override
    public void init(FilterConfig config) {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getServletPath();
        if (request.getPathInfo() != null) {
            path += request.getPathInfo();
        }
        if (PUBLIC_PATHS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        if (SessionAuth.account(request) == null) {
            if ("GET".equals(request.getMethod())
                    && (path.isEmpty() || "/".equals(path) || path.endsWith(".html"))) {
                response.sendRedirect(request.getContextPath() + "/login.html");
            } else {
                JsonResponse.send(response, 401, 0, "请先登录", null);
            }
            return;
        }

        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {}
}
