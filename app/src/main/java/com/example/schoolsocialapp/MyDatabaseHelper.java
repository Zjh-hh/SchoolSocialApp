package com.example.schoolsocialapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class MyDatabaseHelper extends SQLiteOpenHelper {

    // 数据库信息
    private static final String DB_NAME = "Social.db";
    private static final int DB_VERSION = 1;

    // 表1：用户表
    public static final String TABLE_USER = "users";
    public static final String COL_USERNAME = "username";
    public static final String COL_PASSWORD = "password";
    public static final String COL_IS_ADMIN = "is_admin"; // 0是普通用户，1是管理员

    // 表2：帖子表
    public static final String TABLE_POST = "posts";
    public static final String COL_POST_ID = "id";
    public static final String COL_CONTENT = "content";
    public static final String COL_AUTHOR = "author";     // 发布者名字
    public static final String COL_TIME = "time";         // 发布时间

    public static final String COL_LAST_LOGIN = "last_login"; // 新增字段


    public MyDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 修改了建表语句，增加了 last_login 字段
        String createUser = "CREATE TABLE " + TABLE_USER + " (" +
                COL_USERNAME + " TEXT PRIMARY KEY, " +
                COL_PASSWORD + " TEXT, " +
                COL_IS_ADMIN + " INTEGER, " +
                COL_LAST_LOGIN + " TEXT)"; // 新增
        db.execSQL(createUser);

        // 建帖子表
        String createPost = "CREATE TABLE " + TABLE_POST + " (" +
                COL_POST_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CONTENT + " TEXT, " +
                COL_AUTHOR + " TEXT, " +
                COL_TIME + " TEXT)";
        db.execSQL(createPost);

        // --- 初始化一个管理员账号 ---
        // 账号: admin, 密码: 123456, 权限: 1 (管理员)
        // 初始化管理员 (注意这里也加了个 null 占位符给时间)
        db.execSQL("INSERT INTO " + TABLE_USER + " VALUES ('admin', '123456', 1, '从未登录')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_POST);
        onCreate(db);
    }
}