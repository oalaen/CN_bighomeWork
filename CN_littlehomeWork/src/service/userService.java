package service;
import model.User;
import dao.UserDao;
public class userService {
    UserDao userDao = new UserDao();

    /**
     * 通过账号获取用户信息
     * @param account
     * @return User
     */
    public User getByAccount(int account){
        return userDao.getByAccount(account);
    }

    /**
     * 更新用户在线状态
     * @param account
     * @param status 修改后的状态
     * @return 受影响条数
     */
    public int updateStatus(Integer account, int status){
        return userDao.updateStatus(account,status);
    }
}
