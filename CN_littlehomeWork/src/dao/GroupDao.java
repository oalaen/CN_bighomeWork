package dao;

import model.Group;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.BeanListHandler;
import org.apache.commons.dbutils.handlers.MapListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import utils.JDBCUtils;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 群组数据访问DAO层
 * 负责：查询某用户所在的群列表、查询群成员账号与成员信息
 */
public class GroupDao {
    private final QueryRunner queryRunner = new QueryRunner(JDBCUtils.getDataSource());

    /**
     * 查询某用户加入的全部群组
     *
     * @param account 用户账号
     * @return 该用户所在群组集合，无数据返回空集合
     */
    public List<Group> listMyGroups(Integer account) {
        try {
            String sql = "SELECT gi.group_id, gi.group_name, gi.create_account, gi.create_time " +
                    "FROM group_member gm JOIN group_info gi ON gm.group_id = gi.group_id " +
                    "WHERE gm.account = ? ORDER BY gi.group_id";
            return queryRunner.query(sql, new BeanListHandler<>(Group.class), account);
        } catch (SQLException e) {
            throw new RuntimeException("查询我所在的群组数据库异常", e);
        }
    }

    /**
     * 查询某群的全部成员账号
     *
     * @param groupId 群组ID
     * @return 成员账号集合，无数据返回空集合
     */
    public List<Integer> listMemberAccounts(Integer groupId) {
        try {
            String sql = "SELECT account FROM group_member WHERE group_id = ?";
            List<Map<String, Object>> rows = queryRunner.query(sql, new MapListHandler(), groupId);
            List<Integer> accounts = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Object acc = row.get("account");
                if (acc != null) {
                    accounts.add(Integer.valueOf(acc.toString()));
                }
            }
            return accounts;
        } catch (SQLException e) {
            throw new RuntimeException("查询群成员账号数据库异常", e);
        }
    }

    /**
     * 查询某群的成员信息（账号 + 昵称 + 角色）
     *
     * @param groupId 群组ID
     * @return 成员信息 Map 集合，字段：account、name、role
     */
    public List<Map<String, Object>> listMembers(Integer groupId) {
        try {
            String sql = "SELECT m.account, u.name, m.role " +
                    "FROM group_member m JOIN user u ON m.account = u.account " +
                    "WHERE m.group_id = ? ORDER BY m.account";
            return queryRunner.query(sql, new MapListHandler(), groupId);
        } catch (SQLException e) {
            throw new RuntimeException("查询群成员信息数据库异常", e);
        }
    }

    /**
     * 新建一个群组，返回自增群组ID
     *
     * @param groupName     群名称
     * @param createAccount 创建者账号
     * @return 数据库生成的自增 group_id
     */
    public int insertGroup(String groupName, Integer createAccount) {
        try {
            String sql = "INSERT INTO group_info(group_name, create_account) VALUES(?,?)";
            Number key = queryRunner.insert(sql, new ScalarHandler<Number>(), groupName, createAccount);
            return key.intValue();
        } catch (SQLException e) {
            throw new RuntimeException("新建群组数据库异常", e);
        }
    }

    /**
     * 把某账号加入指定群
     *
     * @param groupId 群组ID
     * @param account 成员账号
     * @param role    角色：0=普通成员，1=群主
     * @return 受影响行数
     */
    public int addMember(Integer groupId, Integer account, int role) {
        try {
            String sql = "INSERT INTO group_member(group_id, account, role) VALUES(?,?,?)";
            return queryRunner.update(sql, groupId, account, role);
        } catch (SQLException e) {
            throw new RuntimeException("加入群成员数据库异常", e);
        }
    }
}
