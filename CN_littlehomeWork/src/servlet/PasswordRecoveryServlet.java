package servlet;

import auth.JsonResponse;
import service.AuthService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 通过账号和用户名核验身份后重置密码。 */
@WebServlet("/recover-password")
public class PasswordRecoveryServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        Integer account;
        try {
            account = Integer.valueOf(request.getParameter("account"));
        } catch (NumberFormatException e) {
            JsonResponse.send(response, 400, 0, "请输入有效的账号", null);
            return;
        }

        try {
            authService.resetPassword(account, request.getParameter("user"),
                    request.getParameter("pwd1"), request.getParameter("pwd2"));
            JsonResponse.send(response, 200, 1, "密码重置成功，请使用新密码登录。", null);
        } catch (IllegalArgumentException e) {
            JsonResponse.send(response, 400, 0, e.getMessage(), null);
        } catch (RuntimeException e) {
            log("密码重置失败", e);
            JsonResponse.send(response, 500, 0, "服务器暂时无法重置密码", null);
        }
    }
}
