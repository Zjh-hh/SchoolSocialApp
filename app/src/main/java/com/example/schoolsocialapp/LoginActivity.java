package com.example.schoolsocialapp;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        EditText etUser = findViewById(R.id.et_login_user);
        EditText etPass = findViewById(R.id.et_login_pass);
        Button btnLogin = findViewById(R.id.btn_login);
        TextView tvReg = findViewById(R.id.tv_go_register);
        MyDatabaseHelper dbHelper = new MyDatabaseHelper(this);

        btnLogin.setOnClickListener(v -> {
            String user = etUser.getText().toString().trim();
            String pass = etPass.getText().toString().trim();

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            // 查询用户名、密码和权限
            Cursor cursor = db.rawQuery("SELECT * FROM " + MyDatabaseHelper.TABLE_USER +
                    " WHERE username=? AND password=?", new String[]{user, pass});

            if (cursor.moveToFirst()) {
                // 登录成功
                int isAdmin = cursor.getInt(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_IS_ADMIN));
                // === 新增：更新登录时间 ===
                String now = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
                ContentValues values = new ContentValues();
                values.put(MyDatabaseHelper.COL_LAST_LOGIN, now);
                // 更新当前用户的最后登录时间
                db.update(MyDatabaseHelper.TABLE_USER, values, "username=?", new String[]{user});

                Toast.makeText(this, "欢迎回来: " + user, Toast.LENGTH_SHORT).show();

                // 跳转到主页，并传递用户信息
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.putExtra("CURRENT_USER", user);
                intent.putExtra("IS_ADMIN", isAdmin == 1);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "账号或密码错误", Toast.LENGTH_SHORT).show();
            }
            cursor.close();
        });

        tvReg.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }
}