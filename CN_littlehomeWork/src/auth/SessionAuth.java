package auth;

import model.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/** 统一管理 HTTP Session 中的登录身份，不保存密码。 */
public final class SessionAuth {
    public static final String ACCOUNT = "authAccount";
    public static final String NAME = "authName";

    private SessionAuth() {}

    public static void login(HttpServletRequest request, User user) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(ACCOUNT, user.getAccount());
        session.setAttribute(NAME, user.getName());
        session.setMaxInactiveInterval(30 * 60);
    }

    public static Integer account(HttpSession session) {
        if (session == null) {
            return null;
        }
        try {
            Object value = session.getAttribute(ACCOUNT);
            return value instanceof Integer ? (Integer) value : null;
        } catch (IllegalStateException e) {
            return null;
        }
    }

    public static Integer account(HttpServletRequest request) {
        return account(request.getSession(false));
    }
}
