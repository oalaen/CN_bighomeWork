package service;

import auth.PasswordUtils;
import dao.RegistrationDao;
import dao.UserDao;
import model.User;

/** 登录、注册的业务逻辑。 */
public class AuthService {
    private final UserDao userDao = new UserDao();
    private final RegistrationDao registrationDao = new RegistrationDao();

    public User register(String name, String password, String confirmation) {
        name = normalizeName(name);
        if (!name.matches("[\\p{L}\\p{N}_-]{1,32}")) {
            throw new IllegalArgumentException("用户名须为1至32位文字、数字、下划线或连字符");
        }
        if (password == null || password.length() < 6 || password.length() > 64
                || password.matches("[0-9]+|[a-z]+|[A-Z]+")) {
            throw new IllegalArgumentException("密码须为6至64位，不能仅为纯数字或同一种大小写英文字母");
        }
        if (!password.equals(confirmation)) {
            throw new IllegalArgumentException("两次密码输入不一致");
        }
        if (userDao.getByName(name) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User(0, name, PasswordUtils.hash(password), 0);
        user.setAccount(registrationDao.insert(user));
        return user;
    }

    public User login(String name, String password) {
        name = normalizeName(name);
        if (name.isEmpty() || name.length() > 32 || password == null
                || password.isEmpty() || password.length() > 64) {
            return null;
        }
        User user = userDao.getByName(name);
        if (user == null || !PasswordUtils.matches(password, user.getPassword())) {
            return null;
        }
        if (!PasswordUtils.isHashed(user.getPassword())) {
            userDao.updatePassword(user.getAccount(), PasswordUtils.hash(password));
        }
        return user;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }
}
