package com.example.schoolsocialapp;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etUser = findViewById(R.id.et_reg_user);
        EditText etPass = findViewById(R.id.et_reg_pass);
        Button btnReg = findViewById(R.id.btn_confirm_reg);
        MyDatabaseHelper dbHelper = new MyDatabaseHelper(this);

        btnReg.setOnClickListener(v -> {
            String user = etUser.getText().toString().trim();
            String pass = etPass.getText().toString().trim();

            if(user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "不能为空", Toast.LENGTH_SHORT).show();
                return;
            }

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(MyDatabaseHelper.COL_USERNAME, user);
            values.put(MyDatabaseHelper.COL_PASSWORD, pass);
            values.put(MyDatabaseHelper.COL_IS_ADMIN, 0); // 默认为普通用户

            try {
                long result = db.insert(MyDatabaseHelper.TABLE_USER, null, values);
                if (result != -1) {
                    Toast.makeText(this, "注册成功，请登录", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "用户名已存在", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "注册失败", Toast.LENGTH_SHORT).show();
            }
        });
    }
}