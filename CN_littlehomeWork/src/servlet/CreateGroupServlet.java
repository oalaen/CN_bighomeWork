package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import model.Group;
import service.groupService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 新建群组接口
 * POST /group/create  表单参数：groupName
 * 创建者自动以群主身份加入新群
 */
@WebServlet("/group/create")
public class CreateGroupServlet extends HttpServlet {
    private final groupService groupService = new groupService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        Integer account = SessionAuth.account(request);
        if (account == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        try {
            Group group = groupService.createGroup(request.getParameter("groupName"), account);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("groupId", group.getGroup_id());
            data.put("groupName", group.getGroup_name());
            JsonResponse.send(response, 201, 1, "建群成功", data);
        } catch (IllegalArgumentException e) {
            JsonResponse.send(response, 400, 0, e.getMessage(), null);
        } catch (RuntimeException e) {
            log("建群处理失败", e);
            JsonResponse.send(response, 500, 0, "服务器暂时无法建群", null);
        }
    }
}
