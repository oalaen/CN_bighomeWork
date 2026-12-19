package dao;

import model.ChatMsg;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.BeanHandler;
import org.apache.commons.dbutils.handlers.BeanListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import utils.JDBCUtils;

import java.math.BigInteger;
import java.sql.SQLException;
import java.util.List;

/**
 * 私聊消息数据访问DAO层
 * <p>
 * 对应数据库表 chatMsg（好友单聊历史消息表）
 * 1. QueryRunner 构造注入全局 C3P0 数据源，自动管理连接获取与归还
 * 2. insert 使用 ScalarHandler 获取数据库自增主键 id
 * 3. 所有方法捕获 SQLException 包装为 RuntimeException，上层 Service 无需声明 throws
 */
public class ChatMsgDao {

    // 全局 QueryRunner，传入 C3P0 数据源，自动管理连接资源
    private final QueryRunner queryRunner = new QueryRunner(JDBCUtils.getDataSource());

    /**
     * 查询全部私聊消息
     *
     * @return List<ChatMsg> 私聊消息集合，无数据返回空集合
     */
    public List<ChatMsg> list() {
        try {
            String sql = "select * from chatMsg";
            return queryRunner.query(sql, new BeanListHandler<>(ChatMsg.class));
        } catch (SQLException e) {
            throw new RuntimeException("查询全部私聊消息列表数据库异常", e);
        }
    }

    /**
     * 根据主键 id 查询私聊消息
     *
     * @param id 消息记录主键
     * @return ChatMsg 匹配 id 的消息；无匹配返回 null
     */
    public ChatMsg getById(Integer id) {
        try {
            String sql = "select * from chatMsg where id=?";
            return queryRunner.query(sql, new BeanHandler<>(ChatMsg.class), id);
        } catch (SQLException e) {
            throw new RuntimeException("根据 id 查询私聊消息详情数据库异常", e);
        }
    }

    /**
     * 新增一条私聊消息，返回数据库自增主键 id
     *
     * @param msg 待新增消息（id 传 null，由数据库生成；chatTime 由数据库默认值生成）
     * @return 数据库自动生成的自增主键 id
     */
    public int insert(ChatMsg msg) {
        try {
            String sql = "insert into chatMsg(chatContent, src_account, rcv_account, unread) values(?,?,?,?)";
            BigInteger autoid = queryRunner.insert(
                    sql,
                    new ScalarHandler<BigInteger>(),
                    msg.getChatContent(),
                    msg.getSrc_account(),
                    msg.getRcv_account(),
                    msg.getUnread()
            );
            int id = autoid.intValue();
            msg.setId(id);
            return id;
        } catch (SQLException e) {
            throw new RuntimeException("新增私聊消息数据库异常", e);
        }
    }

    /**
     * 查询两个账号之间的私聊记录（双向都查），按发送时间升序
     *
     * @param accountA 账号 A
     * @param accountB 账号 B
     * @return 两人之间的私聊消息集合
     */
    public List<ChatMsg> listBetween(Integer accountA, Integer accountB) {
        try {
            String sql = "select * from chatMsg " +
                    "where (src_account=? and rcv_account=?) or (src_account=? and rcv_account=?) " +
                    "order by chatTime";
            return queryRunner.query(sql, new BeanListHandler<>(ChatMsg.class), accountA, accountB, accountB, accountA);
        } catch (SQLException e) {
            throw new RuntimeException("查询两人私聊记录数据库异常", e);
        }
    }

    /**
     * 查询某账号收到的未读私聊消息
     *
     * @param rcvAccount 接收方账号
     * @return 未读消息集合（unread=0）
     */
    public List<ChatMsg> listUnread(Integer rcvAccount) {
        try {
            String sql = "select * from chatMsg where rcv_account=? and unread=0 order by chatTime";
            return queryRunner.query(sql, new BeanListHandler<>(ChatMsg.class), rcvAccount);
        } catch (SQLException e) {
            throw new RuntimeException("查询未读私聊消息数据库异常", e);
        }
    }

    /**
     * 把某对方发给我的未读消息标记为已读
     *
     * @param rcvAccount 接收方账号（我）
     * @param srcAccount 发送方账号（对方）
     * @return 受影响行数
     */
    public int markRead(Integer rcvAccount, Integer srcAccount) {
        try {
            String sql = "update chatMsg set unread=1 where rcv_account=? and src_account=? and unread=0";
            return queryRunner.update(sql, rcvAccount, srcAccount);
        } catch (SQLException e) {
            throw new RuntimeException("标记私聊已读失败", e);
        }
    }

    /**
     * 修改某条消息的读取状态
     *
     * @param id     消息编号
     * @param unread 状态：0=未读，1=已读
     * @return 受影响行数
     */
    public int updateStatus(Integer id, Integer unread) {
        try {
            String sql = "update chatMsg set unread=? where id=?";
            return queryRunner.update(sql, unread, id);
        } catch (SQLException e) {
            throw new RuntimeException("修改私聊读取状态失败", e);
        }
    }

    /**
     * 根据主键删除私聊消息
     *
     * @param id 消息编号
     * @return 受影响行数
     */
    public int delete(Integer id) {
        try {
            String sql = "delete from chatMsg where id=?";
            return queryRunner.update(sql, id);
        } catch (SQLException e) {
            throw new RuntimeException("删除私聊消息数据库异常", e);
        }
    }
}
