package servlet;

import auth.JsonResponse;
import model.User;
import service.AuthService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            User user = authService.register(request.getParameter("user"),
                    request.getParameter("pwd1"), request.getParameter("pwd2"));
            JsonResponse.send(response, 201, 1, "注册成功，请登录",
                    JsonResponse.publicUser(user));
        } catch (IllegalArgumentException e) {
            JsonResponse.send(response, 400, 0, e.getMessage(), null);
        } catch (RuntimeException e) {
            log("注册处理失败", e);
            JsonResponse.send(response, 500, 0, "服务器暂时无法注册", null);
        }
    }
}
