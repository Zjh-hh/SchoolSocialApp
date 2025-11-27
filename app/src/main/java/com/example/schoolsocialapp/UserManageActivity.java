package com.example.schoolsocialapp;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserManageActivity extends AppCompatActivity {

    private MyDatabaseHelper dbHelper;
    private ListView listView;
    private EditText etSearch;
    private List<Map<String, String>> userList = new ArrayList<>();
    private UserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_manage);

        dbHelper = new MyDatabaseHelper(this);
        listView = findViewById(R.id.list_users);
        etSearch = findViewById(R.id.et_search_keyword);
        Button btnSearch = findViewById(R.id.btn_search);
        Button btnAdd = findViewById(R.id.btn_add_user);

        adapter = new UserAdapter();
        listView.setAdapter(adapter);

        refreshList("");

        // 搜索
        btnSearch.setOnClickListener(v -> refreshList(etSearch.getText().toString().trim()));

        // 新增
        btnAdd.setOnClickListener(v -> showEditDialog(null));

        // === 点击列表项：弹出功能菜单 ===
        listView.setOnItemClickListener((parent, view, position, id) -> {
            Map<String, String> user = userList.get(position);
            String username = user.get("username");

            // 这里增加了中间的选项
            String[] options = {"修改密码", "删除该用户最新发言", "删除该用户(及所有数据)"};

            new AlertDialog.Builder(this)
                    .setTitle("管理用户: " + username)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            // 1. 修改密码
                            showEditDialog(user);
                        } else if (which == 1) {
                            // 2. 删除最新发言 (本次新增功能)
                            deleteUserLatestPost(username);
                        } else {
                            // 3. 删除用户
                            deleteUser(username);
                        }
                    })
                    .show();
        });
    }

    // === 新增核心方法：删除指定用户的最新一条发言 ===
    private void deleteUserLatestPost(String username) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // 1. 先查询该用户最新一条帖子的 ID
        // 逻辑：按 ID 倒序排，取第 1 条
        Cursor cursor = db.rawQuery(
                "SELECT " + MyDatabaseHelper.COL_POST_ID +
                        " FROM " + MyDatabaseHelper.TABLE_POST +
                        " WHERE " + MyDatabaseHelper.COL_AUTHOR + "=?" +
                        " ORDER BY id DESC LIMIT 1",
                new String[]{username});

        if (cursor.moveToFirst()) {
            // 找到了最新帖子的 ID
            int postId = cursor.getInt(0);
            cursor.close();

            // 2. 执行删除操作
            SQLiteDatabase dbWrite = dbHelper.getWritableDatabase();
            dbWrite.delete(MyDatabaseHelper.TABLE_POST, "id=?", new String[]{String.valueOf(postId)});

            Toast.makeText(this, "已删除最新一条发言", Toast.LENGTH_SHORT).show();

            // 3. 刷新列表
            // 刷新后，列表会自动重新查询最新消息。
            // 因为刚才那个被删了，所以它会自动显示“上一次”的发言。
            refreshList("");

        } else {
            // 没找到帖子
            cursor.close();
            Toast.makeText(this, "该用户没有发言，无法删除", Toast.LENGTH_SHORT).show();
        }
    }

    // 刷新列表（查询逻辑不变）
    private void refreshList(String keyword) {
        userList.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql = "SELECT * FROM " + MyDatabaseHelper.TABLE_USER;
        String[] args = null;
        if (!keyword.isEmpty()) {
            sql += " WHERE username LIKE ?";
            args = new String[]{"%" + keyword + "%"};
        }

        Cursor cursor = db.rawQuery(sql, args);
        while (cursor.moveToNext()) {
            Map<String, String> map = new HashMap<>();
            String name = cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_USERNAME));
            String pass = cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_PASSWORD));

            int timeIndex = cursor.getColumnIndex(MyDatabaseHelper.COL_LAST_LOGIN);
            String time = (timeIndex != -1) ? cursor.getString(timeIndex) : "未登录";

            map.put("username", name);
            map.put("password", pass);
            map.put("last_login", time == null ? "从未登录" : time);

            // 子查询：查最新内容
            Cursor postCursor = db.rawQuery(
                    "SELECT " + MyDatabaseHelper.COL_CONTENT +
                            " FROM " + MyDatabaseHelper.TABLE_POST +
                            " WHERE " + MyDatabaseHelper.COL_AUTHOR + "=?" +
                            " ORDER BY id DESC LIMIT 1",
                    new String[]{name});

            if (postCursor.moveToFirst()) {
                map.put("latest_msg", postCursor.getString(0));
            } else {
                map.put("latest_msg", "(无发言)");
            }
            postCursor.close();

            userList.add(map);
        }
        cursor.close();
        adapter.notifyDataSetChanged();
    }

    // 弹窗：新增或修改
    private void showEditDialog(Map<String, String> userMap) {
        boolean isEdit = (userMap != null);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText etName = new EditText(this);
        etName.setHint("用户名");
        layout.addView(etName);

        final EditText etPass = new EditText(this);
        etPass.setHint("密码");
        layout.addView(etPass);

        if (isEdit) {
            etName.setText(userMap.get("username"));
            etName.setEnabled(false);
            etPass.setText(userMap.get("password"));
        }

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "修改用户信息" : "新增用户")
                .setView(layout)
                .setPositiveButton("保存", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String pass = etPass.getText().toString().trim();
                    if (!name.isEmpty() && !pass.isEmpty()) {
                        saveUser(name, pass, isEdit);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // 保存
    private void saveUser(String name, String pass, boolean isEdit) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(MyDatabaseHelper.COL_PASSWORD, pass);

        if (isEdit) {
            db.update(MyDatabaseHelper.TABLE_USER, values, "username=?", new String[]{name});
            Toast.makeText(this, "密码已修改", Toast.LENGTH_SHORT).show();
        } else {
            values.put(MyDatabaseHelper.COL_USERNAME, name);
            values.put(MyDatabaseHelper.COL_IS_ADMIN, 0);
            values.put(MyDatabaseHelper.COL_LAST_LOGIN, "从未登录");
            try {
                db.insertOrThrow(MyDatabaseHelper.TABLE_USER, null, values);
                Toast.makeText(this, "添加成功", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "用户已存在", Toast.LENGTH_SHORT).show();
            }
        }
        refreshList("");
    }

    // 删除用户
    private void deleteUser(String username) {
        if ("admin".equals(username)) {
            Toast.makeText(this, "不能删除超级管理员", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("警告")
                .setMessage("确定删除用户 [" + username + "] 及其所有数据吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    db.delete(MyDatabaseHelper.TABLE_POST, "author=?", new String[]{username});
                    db.delete(MyDatabaseHelper.TABLE_USER, "username=?", new String[]{username});
                    refreshList("");
                    Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // 适配器
    class UserAdapter extends BaseAdapter {
        @Override
        public int getCount() { return userList.size(); }
        @Override
        public Object getItem(int position) { return userList.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(UserManageActivity.this)
                        .inflate(R.layout.item_user_row, parent, false);
            }
            Map<String, String> user = userList.get(position);

            TextView tvName = convertView.findViewById(R.id.tv_row_user);
            TextView tvPass = convertView.findViewById(R.id.tv_row_pass);
            TextView tvTime = convertView.findViewById(R.id.tv_row_time);
            TextView tvMsg = convertView.findViewById(R.id.tv_row_msg);

            tvName.setText(user.get("username"));
            tvPass.setText(user.get("password"));
            tvTime.setText(user.get("last_login"));
            tvMsg.setText(user.get("latest_msg"));

            return convertView;
        }
    }
}