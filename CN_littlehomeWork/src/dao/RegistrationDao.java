package dao;

import model.User;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import utils.JDBCUtils;

import java.sql.SQLException;

/** 仅新增注册所需的入库方法，不修改原 UserDao。 */
public class RegistrationDao {
    private final QueryRunner runner = new QueryRunner(JDBCUtils.getDataSource());

    public int insert(User user) {
        String sql = "INSERT INTO user(name,password,status) VALUES(?,?,?)";
        try {
            Number key = runner.insert(sql, new ScalarHandler<Number>(),
                    user.getName(), user.getPassword(), user.getStatus());
            return key.intValue();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("用户名已存在");
            }
            throw new IllegalStateException("注册入库失败", e);
        }
    }
}
