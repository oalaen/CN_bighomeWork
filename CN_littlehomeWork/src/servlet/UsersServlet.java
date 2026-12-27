package servlet;

import auth.JsonResponse;
import dao.UserDao;
import model.User;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 补齐原 chat.js 已经调用的 /users 接口。 */
@WebServlet("/users")
public class UsersServlet extends HttpServlet {
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        try {
            List<Map<String, Object>> data = new ArrayList<>();
            for (User user : userDao.list()) {
                data.add(JsonResponse.publicUser(user));
            }
            JsonResponse.send(response, 200, 1, "查询成功", data);
        } catch (RuntimeException e) {
            log("查询用户列表失败", e);
            JsonResponse.send(response, 500, 0, "查询用户列表失败", null);
        }
    }
}
