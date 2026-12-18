package utils;

import com.mchange.v2.c3p0.ComboPooledDataSource;
import javax.sql.DataSource;
import java.sql.*;

public class JDBCUtils {
    private static DataSource ds = null;

    static {
        // 加载c3p0-config.xml中name="fjnu"的配置
        ComboPooledDataSource cpds = new ComboPooledDataSource("fjnu");
        ds = cpds;
    }

    // 获取数据库连接
    public static Connection getConnection() throws SQLException {
        return ds.getConnection();
    }

    // 给DBUtils提供数据源
    public static DataSource getDataSource() {
        return ds;
    }

}