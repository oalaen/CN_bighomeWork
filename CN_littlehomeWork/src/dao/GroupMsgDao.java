package dao;

import model.GroupMsg;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.BeanHandler;
import org.apache.commons.dbutils.handlers.BeanListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import utils.JDBCUtils;

import java.math.BigInteger;
import java.sql.SQLException;
import java.util.List;

/**
 * 群聊消息数据访问DAO层
 * 改造说明：捕获SQLException并包装为RuntimeException运行时异常抛出
 * 1. QueryRunner构造注入全局C3P0数据源，底层自动管理连接获取与归还，无需手动操作Connection
 * 2. 直接传入java.util.Date实体日期，新版MySQL驱动自动兼容转换，无需手动转java.sql.Date
 * 3. insert新增使用ScalarHandler<BigInteger>获取数据库自增主键id
 * 4. 支持全量查询、单条查询、新增
 * 5. 所有方法添加完整JavaDoc注释
 * 6. 不再抛出受检SQLException，统一捕获封装运行时异常，上层Service无需声明throws
 */
public class GroupMsgDao {
    // 全局QueryRunner，传入C3P0数据源，自动管理连接资源
    private final QueryRunner queryRunner = new QueryRunner(JDBCUtils.getDataSource());

    /**
     * 查询全部群聊消息数据
     *
     * @return List<GroupMsg> 群聊消息实体集合，无数据返回空集合
     */
    public List<GroupMsg> list() {
        try {
            String sql = "select * from groupMsg";
            return queryRunner.query(sql, new BeanListHandler<>(GroupMsg.class));//返回元素类型为groupMsg的list对象
        } catch (SQLException e) {
            throw new RuntimeException("查询全部群聊消息列表数据库异常", e);
        }
    }

    /*
    新增：整理群聊，list（）查询所有群消息，若群聊较多，记录会混在一起，于是按groupid过滤
     */
    public List<GroupMsg> listByGroup(Integer groupId) {
        try {
            String sql = "select * from groupMsg where group_id=? order by chatTime";
            return queryRunner.query(sql, new BeanListHandler<>(GroupMsg.class), groupId);
        } catch (SQLException e) {
            throw new RuntimeException("查询群聊历史消息数据库异常", e);
        }
    }

    /**
     * 根据主键id查询群聊消息信息
     *
     * @param id 群聊消息账号自增主键
     * @return GroupMsg 匹配id的群聊消息；无匹配数据返回null
     */
    public GroupMsg getById(Integer id) {
        try {
            String sql = "select * from GroupMsg where id=?";
            return queryRunner.query(sql, new BeanHandler<>(GroupMsg.class), id);
        } catch (SQLException e) {
            throw new RuntimeException("根据id查询群聊消息详情数据库异常", e);
        }
    }


    /**
     * 新增群聊消息，返回数据库自增主键id
     *
     * @param groupMsg 待新增群聊消息实体（id属性传null，数据库自动生成主键）
     * @return int 数据库自动生成的自增主键id
     */
    public int insert(GroupMsg groupMsg) {
        try {
            String sql = "insert into groupMsg(chatContent,chatTime,src_account,unread,group_id) values(?,?,?,?,?)";
            // ScalarHandler<BigInteger> 接收数据库返回的自增主键（只取一个值，不是取一行）
            BigInteger autoid = queryRunner.insert(
                    sql,
                    new ScalarHandler<BigInteger>(),
                    groupMsg.getChatContent(),
                    groupMsg.getChatTime(),
                    groupMsg.getSrc_account(),
                    groupMsg.getUnread(),
                    groupMsg.getGroup_id()
            );
            // BigInteger转为int返回自增id
            int id = autoid.intValue();
            groupMsg.setId(id);
            return id;
        } catch (SQLException e) {
            throw new RuntimeException("新增群聊消息数据库异常", e);
        }
    }

    /**
     * 修改群聊消息读取状态（已读/未读）
     * @param id 群聊消息编号
     * @param unread 状态
     * @return 受影响行数
     */
    public int updateStatus(Integer id,Integer unread) {
        String sql = "update GroupMsg set unread=? where id=?";
        try {
            return queryRunner.update(sql, unread, id);
        } catch (SQLException e) {
            throw new RuntimeException("修改读取状态失败", e);
        }
    }

}

