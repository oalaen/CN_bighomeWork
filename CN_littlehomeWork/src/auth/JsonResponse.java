package auth;

import com.alibaba.fastjson.JSON;
import model.User;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** 沿用原项目 code=1/0 的 JSON 风格，避免对 User 整体序列化。 */
public final class JsonResponse {
    private JsonResponse() {}

    public static Map<String, Object> publicUser(User user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("account", user.getAccount());
        data.put("name", user.getName());
        data.put("status", user.getStatus());
        return data;
    }

    public static void send(HttpServletResponse response, int status, int code,
                            String msg, Object data) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("msg", msg);
        if (data != null) {
            body.put("data", data);
        }
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().print(JSON.toJSONString(body));
    }
}
