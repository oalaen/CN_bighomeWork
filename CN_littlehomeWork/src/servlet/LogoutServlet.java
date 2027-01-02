package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import websock.OnlineUserRegistry;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            //【新增】注销前先记住是谁：session 一旦 invalidate，里面的账号就取不到了
            Integer account = SessionAuth.account(session);
            session.invalidate();
            //【新增】注销等同于下线：把这个人从在线登记表里摘掉，监控页立刻显示为离线
            if (account != null) {
                OnlineUserRegistry.markOffline(account);
            }
        }
        JsonResponse.send(response, 200, 1, "已退出登录", null);
    }
}
