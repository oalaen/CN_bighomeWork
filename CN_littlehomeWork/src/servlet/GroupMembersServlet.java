package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import service.groupService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 群成员信息接口
 * GET /group/members?groupId=1
 */
@WebServlet("/group/members")
public class GroupMembersServlet extends HttpServlet {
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
            Integer groupId = Integer.valueOf(request.getParameter("groupId"));
            // 仅群成员可查看成员列表
            if (!groupService.isMember(groupId, account)) {
                JsonResponse.send(response, 403, 0, "你不在该群中", null);
                return;
            }
            List<Map<String, Object>> members = groupService.listMembers(groupId);
            JsonResponse.send(response, 200, 1, "查询成功", members);
        } catch (RuntimeException e) {
            log("查询群成员失败", e);
            JsonResponse.send(response, 500, 0, "查询群成员失败", null);
        }
    }
}
