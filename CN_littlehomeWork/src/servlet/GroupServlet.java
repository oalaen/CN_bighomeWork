package servlet;
import com.alibaba.fastjson.JSON;
import model.GroupMsg;
import service.groupMsgService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/group")
public class GroupServlet extends HttpServlet {
    private final groupMsgService groupMsgService = new groupMsgService();
    //查询
    //@Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        Map<String, Object> map = new HashMap<>();
        try{
            int groupId = Integer.parseInt(request.getParameter("groupId"));
            List<GroupMsg> history = groupMsgService.getGroupHistory(groupId);
            map.put("code", 1);//groupMap?groupId=1
            map.put("data", history);
        }catch (Exception e){
            map.put("code", 0);
            map.put("msg", "查询失败"+e.getMessage());
        }
        out.println(JSON.toJSONString(map));
    }
    //发送
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        Map<String, Object> map = new HashMap<>();
        try{
            int groupId = Integer.parseInt(request.getParameter("groupId"));
            int srcAccount=Integer.parseInt(request.getParameter("srcAccount"));
            String content = request.getParameter("content");
            if(content==null||content.trim().isEmpty()){
                map.put("code", 0);
                map.put("msg", "发送失败，内容不能为空");
                out.println(JSON.toJSONString(map));
                return;
            }
            GroupMsg msg=new GroupMsg();
            msg.setGroup_id(groupId);
            msg.setSrc_account(srcAccount);
            msg.setChatContent(content.trim());
            msg.setChatTime(new Date());

            int id = groupMsgService.sendGroupMsg(msg);
            map.put("code", 1);
            map.put("id",id);//返回自增主键
            map.put("msg", "发送成功");
        }catch (Exception e){
            map.put("code", 0);
            map.put("msg", "发送失败"+ e.getMessage());
        }finally {
            out.println(JSON.toJSONString(map));
        }
    }
}
