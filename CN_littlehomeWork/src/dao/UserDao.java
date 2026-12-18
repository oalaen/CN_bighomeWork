package dao;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.BeanHandler;
import org.apache.commons.dbutils.handlers.BeanListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import model.User;
import utils.JDBCUtils;

import java.math.BigInteger;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

/**
 * 商品数据访问DAO层
 * 改造说明：捕获SQLException并包装为RuntimeException运行时异常抛出
 * 1. QueryRunner构造注入全局C3P0数据源，底层自动管理连接获取与归还，无需手动操作Connection
 * 2. 直接传入java.util.Date实体日期，新版MySQL驱动自动兼容转换，无需手动转java.sql.Date
 * 3. insert新增使用ScalarHandler<BigInteger>获取数据库自增主键ID
 * 4. 支持全量查询、单条查询、新增、修改、删除、分页列表、总条数统计
 * 5. 所有方法添加完整JavaDoc注释
 * 6. 不再抛出受检SQLException，统一捕获封装运行时异常，上层Service无需声明throws
 */
public class UserDao {
    // 全局QueryRunner，传入C3P0数据源，自动管理连接资源
    private final QueryRunner queryRunner = new QueryRunner(JDBCUtils.getDataSource());

    /**
     * 查询全部用户数据
     *
     * @return List<User> 商品实体集合，无数据返回空集合
     */
    public List<User> list() {
        try {
            String sql = "select * from user";
            return queryRunner.query(sql, new BeanListHandler<>(User.class));//返回元素类型为item的list对象
        } catch (SQLException e) {
            throw new RuntimeException("查询全部商品列表数据库异常", e);
        }
    }



    /**
     * 根据主键account查询用户信息
     *
     * @param account 用户账号自增主键
     * @return user 匹配account的用户；无匹配数据返回null
     */
    public User getById(Integer account) {
        try {
            String sql = "select * from user where account=?";
            return queryRunner.query(sql, new BeanHandler<>(User.class), account);
        } catch (SQLException e) {
            throw new RuntimeException("根据account查询用户详情数据库异常", e);
        }
    }

    /**
     * 根据用户名称查询账户信息
     * @param name 用户名称
     * @return 匹配名称的账户，不存在返回null
     */
    public User getByName(String name) {
        try {
            String sql = "select * from user where name=?";
            return queryRunner.query(sql, new BeanHandler<>(User.class), name);
        } catch (SQLException e) {
            throw new RuntimeException("根据用户名称查询数据库异常", e);
        }
    }

    /**
     * 新增用户，返回数据库自增主键account
     *
     * @param user 待新增用户实体（account属性传null，数据库自动生成主键）
     * @return int 数据库自动生成的自增主键account
     */
    public int insert(User user) {
        try {
            String sql = "insert into user(name,password,unread,status) values(?,?,?,?)";
            // ScalarHandler<BigInteger> 接收数据库返回的自增主键（只取一个值，不是取一行）
            BigInteger autoAccount = queryRunner.insert(
                    sql,
                    new ScalarHandler<BigInteger>(),
                    user.getName(),
                    user.getPassword(),
                    user.getUnread(),
                    user.getStatus()
            );
            // BigInteger转为int返回自增account
            int account = autoAccount.intValue();
            user.setAccount(account);
            return account;
        } catch (SQLException e) {
            throw new RuntimeException("新增用户数据库异常", e);
        }
    }

    /**
     * 根据主键修改用户完整字段信息
     *
     * @param user 携带主键account与完整表单参数的用户实体
     * @return int SQL执行受影响行数，匹配到数据修改成功返回1
     */
    public int update(User user) {
        try {
            String sql = "update user set name=?,password=?,unread=?,status=? where account=?";
            return queryRunner.update(
                    sql,
                    user.getName(),
                    user.getPassword(),
                    user.getUnread(),
                    user.getStatus()

            );
        } catch (SQLException e) {
            throw new RuntimeException("修改用户信息数据库异常", e);
        }
    }

    /**
     * 修改用户在线状态（上线/下线）
     * @param account 用户账号
     * @param status 状态
     * @return 受影响行数
     */
    public int updateStatus(Integer account,Integer status) {
        String sql = "update user set status=? where account=?";
        try {
            return queryRunner.update(sql, status, account);
        } catch (SQLException e) {
            throw new RuntimeException("修改在线状态失败", e);
        }
    }

    /**
     * 修改用户密码
     * @param account 用户账号
     * @param password 密码
     * @return 受影响行数
     */
    public int updatePassword(Integer account,String password) {
        String sql = "update user set password=? where account=?";
        try {
            return queryRunner.update(sql, password, account);
        } catch (SQLException e) {
            throw new RuntimeException("修改用户密码失败", e);
        }
    }

    /**
     * 根据主键account删除用户信息
     *
     * @param account 需要删除的商品自增主键
     * @return int SQL执行受影响行数，删除成功返回1
     */
    public int delete(Integer account) {
        try {
            String sql = "delete from user where account=?";
            return queryRunner.update(sql, account);
        } catch (SQLException e) {
            throw new RuntimeException("删除用户数据库异常", e);
        }
    }


}

