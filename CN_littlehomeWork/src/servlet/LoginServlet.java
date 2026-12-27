package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import model.User;
import service.AuthService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            Integer account;
            try {
                account = Integer.valueOf(request.getParameter("account"));
            } catch (NumberFormatException e) {
                account = null;
            }
            User user = authService.login(account, request.getParameter("user"),
                    request.getParameter("pwd1"));
            if (user == null) {
                JsonResponse.send(response, 401, 0, "账号、用户名或密码错误", null);
                return;
            }
            SessionAuth.login(request, user);
            JsonResponse.send(response, 200, 1, "登录成功", JsonResponse.publicUser(user));
        } catch (RuntimeException e) {
            log("登录处理失败", e);
            JsonResponse.send(response, 500, 0, "服务器暂时无法登录", null);
        }
    }
}
