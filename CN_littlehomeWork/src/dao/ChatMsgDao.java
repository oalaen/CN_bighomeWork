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
 * 改造说明：捕获SQLException并包装为RuntimeException运行时异常抛出
 * 1. QueryRunner构造注入全局C3P0数据源，底层自动管理连接获取与归还，无需手动操作Connection
 * 2. 直接传入java.util.Date实体日期，新版MySQL驱动自动兼容转换，无需手动转java.sql.Date
 * 3. insert新增使用ScalarHandler<BigInteger>获取数据库自增主键id
 * 4. 支持全量查询、单条查询、新增
 * 5. 所有方法添加完整JavaDoc注释
 * 6. 不再抛出受检SQLException，统一捕获封装运行时异常，上层Service无需声明throws
 */
public class ChatMsgDao {
    // 全局QueryRunner，传入C3P0数据源，自动管理连接资源
    private final QueryRunner queryRunner = new QueryRunner(JDBCUtils.getDataSource());

    /**
     * 查询全部私聊消息数据
     *
     * @return List<ChatMsg> 私聊消息实体集合，无数据返回空集合
     */
    public List<ChatMsg> list() {
        try {
            String sql = "select * from ChatMsg";
            return queryRunner.query(sql, new BeanListHandler<>(ChatMsg.class));//返回元素类型为ChatMsg的list对象
        } catch (SQLException e) {
            throw new RuntimeException("查询全部私聊消息列表数据库异常", e);
        }
    }



    /**
     * 根据发送方账号，接收方账号查询完整私聊消息信息（双向），并按时间顺序升序
     *
     * @param src_account 发送方账号
     * @param rcv_account 接收方账号
     * @return List<ChatMsg> 匹配发送方和接收方的私聊消息；无匹配数据返回null
     */
    public List<ChatMsg> getAllMsgOrder(int src_account, int rcv_account) {
        try {
            String sql = "select * from ChatMsg where (src_account=? and rcv_account=?) or (src_account=? and rcv_account=?) order by chatTime";
            return queryRunner.query(sql, new BeanListHandler<>(ChatMsg.class), src_account, rcv_account, rcv_account, src_account);
        } catch (SQLException e) {
            throw new RuntimeException("查询私聊消息详情数据库异常", e);
        }
    }


    /**
     * 新增私聊消息，返回数据库自增主键id
     *
     * @param ChatMsg 待新增私聊消息实体（id属性传null，数据库自动生成主键）
     * @return int 数据库自动生成的自增主键id
     */
    public int insert(ChatMsg ChatMsg) {
        try {
            String sql = "insert into ChatMsg(chatContent,chatTime,src_account,rcv_account,unread) values(?,?,?,?,?)";
            // ScalarHandler<BigInteger> 接收数据库返回的自增主键（只取一个值，不是取一行）
            BigInteger autoid = queryRunner.insert(
                    sql,
                    new ScalarHandler<BigInteger>(),
                    ChatMsg.getChatContent(),
                    ChatMsg.getChatTime(),
                    ChatMsg.getSrc_account(),
                    ChatMsg.getRcv_account(),
                    ChatMsg.getUnread()
            );
            // BigInteger转为int返回自增id
            int id = autoid.intValue();
            ChatMsg.setId(id);
            return id;
        } catch (SQLException e) {
            throw new RuntimeException("新增私聊消息数据库异常", e);
        }
    }

    /**
     * 修改私聊消息读取状态（已读1/未读0）
     * @param src_account 消息发送方账号
     * @param rcv_account 消息发送方账号
     * @param unread 状态
     * @return 受影响行数
     */
    public int updateStatus(int src_account,int rcv_account,int unread) {
        String sql = "update ChatMsg set unread=? where src_account=? and rcv_account=?";
        try {
            return queryRunner.update(sql, unread, src_account, rcv_account);
        } catch (SQLException e) {
            throw new RuntimeException("修改读取状态失败", e);
        }
    }

    /*
     *查询某私聊窗口，接收方的全部未读消息数
     * @param rcv_account
     * @param src_account
     * @param unread=0
     * @return int 未读消息总数
     */
    public int countUnread(int src_account, int rcv_account, int unread) {
        try{
            String sql = "select count(*) from ChatMsg where src_account=? and rcv_account=? and unread=?";
            Long count = queryRunner.query(sql,new ScalarHandler<Long>(),src_account,rcv_account,unread);
            return count != null ? count.intValue() : 0;
        }catch (SQLException e){
            throw new RuntimeException("查询未读消息总条数异常", e);
        }


    }

}


