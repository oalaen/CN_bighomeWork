package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import service.groupService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 邀请成员入群接口
 * POST /group/invite  表单参数：groupId、account（被邀请人账号）
 */
@WebServlet("/group/invite")
public class InviteMemberServlet extends HttpServlet {
    private final groupService groupService = new groupService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        Integer inviter = SessionAuth.account(request);
        if (inviter == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        try {
            Integer groupId = Integer.valueOf(request.getParameter("groupId"));
            Integer invitee = Integer.valueOf(request.getParameter("account"));
            groupService.inviteMember(groupId, inviter, invitee);
            JsonResponse.send(response, 200, 1, "已邀请入群", null);
        } catch (NumberFormatException e) {
            JsonResponse.send(response, 400, 0, "参数不合法", null);
        } catch (IllegalArgumentException e) {
            JsonResponse.send(response, 400, 0, e.getMessage(), null);
        } catch (RuntimeException e) {
            log("邀请成员处理失败", e);
            JsonResponse.send(response, 500, 0, "服务器暂时无法邀请成员", null);
        }
    }
}
