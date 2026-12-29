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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 当前登录用户所在的群列表接口
 * GET /groups
 */
@WebServlet("/groups")
public class GroupsServlet extends HttpServlet {
    private final groupService groupService = new groupService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Integer account = SessionAuth.account(request);
        if (account == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        try {
            List<Group> groups = groupService.listMyGroups(account);
            List<Map<String, Object>> data = new ArrayList<>();
            for (Group g : groups) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("groupId", g.getGroup_id());
                item.put("groupName", g.getGroup_name());
                data.add(item);
            }
            JsonResponse.send(response, 200, 1, "查询成功", data);
        } catch (RuntimeException e) {
            log("查询群列表失败", e);
            JsonResponse.send(response, 500, 0, "查询群列表失败", null);
        }
    }
}
