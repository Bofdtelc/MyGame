package cn.gcc.mygame.SQlite;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class MySQLiteHelper extends SQLiteOpenHelper {
    public MySQLiteHelper(@Nullable Context context) {
        super(context, "userinfo.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 在这里执行创建表的SQL语句 账号account 密码password 性别sex 用户名name 点赞数likes 等级grade 金币数money
        String CREATE_TABLE = "create table user(id integer primary key autoincrement," +
                "account varchar(20),password varchar(20)," +
                "sex varchar(20) default '保密',name varchar(20) default '游客'," +
                "likes integer default 0,grade decimal(5.2) default 0.00,money integer default 0)";
        db.execSQL(CREATE_TABLE);
        String INSERT_DATA = "INSERT INTO user (account, password, sex, name, likes, grade, money) " +
                "VALUES ('1121183685', 'exmaxpassword', '男', '作者', 999, 999.50, 560)";
        db.execSQL(INSERT_DATA);
        String INSERT_DATA1 = "INSERT INTO user (account, password, sex, name, likes, grade, money) " +
                "VALUES ('46483248', '4534824', '女', '李四', 9, 9.54, 26)";
        db.execSQL(INSERT_DATA1);
        String INSERT_DATA2 = "INSERT INTO user (account, password, sex, name, likes, grade, money) " +
                "VALUES ('451237753', '4453824', '女', '张三', 21, 6.24, 60)";
        db.execSQL(INSERT_DATA2);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 更新表结构或处理版本升级逻辑
    }

    public Cursor searcha(String account) {
        // 准备SQL查询语句，根据account字段查询user表
        String query = "SELECT * FROM user WHERE account = ?";

        // 获取一个可读的数据库实例
        SQLiteDatabase db = getReadableDatabase(); // 确保此方法存在于您的SQLiteOpenHelper子类中

        // 执行查询，并将account参数绑定到查询中
        return db.rawQuery(query, new String[]{account});
    }

}
