package com.example.schoolsocialapp;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private String currentUser;
    private boolean isAdmin;
    private MyDatabaseHelper dbHelper;
    private List<Map<String, String>> postList = new ArrayList<>();
    private PostAdapter adapter;
    private ListView listView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 获取登录传来的信息
        currentUser = getIntent().getStringExtra("CURRENT_USER");
        isAdmin = getIntent().getBooleanExtra("IS_ADMIN", false);

        dbHelper = new MyDatabaseHelper(this);

        // 绑定组件
        TextView tvWelcome = findViewById(R.id.tv_welcome);
        tvWelcome.setText("当前用户: " + currentUser + (isAdmin ? "(管理员)" : ""));

        listView = findViewById(R.id.list_posts);
        EditText etContent = findViewById(R.id.et_content);
        Button btnSend = findViewById(R.id.btn_send);
        Button btnLogout = findViewById(R.id.btn_logout);
        Button btnManage = findViewById(R.id.btn_manage_users);

        // 如果是管理员，显示管理按钮
        if (isAdmin) {
            btnManage.setVisibility(View.VISIBLE);
            btnManage.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, UserManageActivity.class));
            });
        }

        // 设置列表适配器
        adapter = new PostAdapter();
        listView.setAdapter(adapter);

        // 刷新列表数据
        refreshPostList();

        // 发送按钮逻辑
        btnSend.setOnClickListener(v -> {
            String content = etContent.getText().toString();
            if (!content.isEmpty()) {
                publishPost(content);
                etContent.setText("");
                refreshPostList();
            }
        });

        // 退出登录
        btnLogout.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    // 将帖子写入数据库
    private void publishPost(String content) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(MyDatabaseHelper.COL_CONTENT, content);
        values.put(MyDatabaseHelper.COL_AUTHOR, currentUser);
        String time = new SimpleDateFormat("MM-dd HH:mm").format(new Date());
        values.put(MyDatabaseHelper.COL_TIME, time);

        db.insert(MyDatabaseHelper.TABLE_POST, null, values);
    }

    // 从数据库读取所有帖子
    private void refreshPostList() {
        postList.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        // 按照 ID 升序 (ASC)，旧的在上面，新的在下面
        Cursor cursor = db.rawQuery("SELECT * FROM " + MyDatabaseHelper.TABLE_POST + " ORDER BY id ASC", null);

        while (cursor.moveToNext()) {
            Map<String, String> map = new HashMap<>();
            map.put("id", cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_POST_ID)));
            map.put("content", cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_CONTENT)));
            map.put("author", cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_AUTHOR)));
            map.put("time", cursor.getString(cursor.getColumnIndexOrThrow(MyDatabaseHelper.COL_TIME)));
            postList.add(map);
        }
        cursor.close();
        adapter.notifyDataSetChanged();

        // 自动滚动到底部
        if (postList.size() > 0) {
            listView.setSelection(postList.size() - 1);
        }
    }

    // --- 新增：弹出确认删除的对话框 ---
    private void showDeleteConfirmDialog(String postId) {
        new AlertDialog.Builder(this)
                .setTitle("提示")
                .setMessage("确定要删除这条消息吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    // 只有点击了“删除”，才会执行真正的删除操作
                    deletePost(postId);
                })
                .setNegativeButton("取消", null) // 点击取消什么都不做
                .show();
    }

    // 真正的数据库删除操作
    private void deletePost(String postId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(MyDatabaseHelper.TABLE_POST, "id=?", new String[]{postId});
        refreshPostList(); // 删除后刷新列表
        Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show();
    }

    // --- 内部类：列表适配器 ---
    class PostAdapter extends BaseAdapter {
        @Override
        public int getCount() { return postList.size(); }
        @Override
        public Object getItem(int position) { return postList.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_post, parent, false);
            }

            Map<String, String> post = postList.get(position);
            String author = post.get("author");
            String content = post.get("content");
            String time = post.get("time");
            String id = post.get("id");

            TextView tvTime = convertView.findViewById(R.id.tv_time_center);

            // 左边组件 (别人)
            View layoutLeft = convertView.findViewById(R.id.layout_left);
            TextView tvNameLeft = convertView.findViewById(R.id.tv_name_left);
            TextView tvMsgLeft = convertView.findViewById(R.id.tv_msg_left);
            TextView tvAvatarLeft = convertView.findViewById(R.id.tv_avatar_left);

            // 右边组件 (我)
            View layoutRight = convertView.findViewById(R.id.layout_right);
            TextView tvMsgRight = convertView.findViewById(R.id.tv_msg_right);
            TextView tvAvatarRight = convertView.findViewById(R.id.tv_avatar_right);
            TextView btnDelete = convertView.findViewById(R.id.btn_delete_right);

            tvTime.setText(time);

            // 判断消息是谁发的
            if (author.equals(currentUser)) {
                // ---> 是我自己发的：显示右边
                layoutRight.setVisibility(View.VISIBLE);
                layoutLeft.setVisibility(View.GONE);

                tvMsgRight.setText(content);
                tvAvatarRight.setText(author.length() > 0 ? author.substring(0, 1) : "");

                // 右边自己的消息：点击“删除”小字弹出确认框
                btnDelete.setOnClickListener(v -> showDeleteConfirmDialog(id));

            } else {
                // ---> 是别人发的：显示左边
                layoutLeft.setVisibility(View.VISIBLE);
                layoutRight.setVisibility(View.GONE);

                tvNameLeft.setText(author);
                tvMsgLeft.setText(content);
                tvAvatarLeft.setText(author.length() > 0 ? author.substring(0, 1) : "");

                // === 关键逻辑修改：管理员长按删除别人的消息 ===
                if (isAdmin) {
                    // 给气泡添加长按监听器
                    tvMsgLeft.setOnLongClickListener(v -> {
                        // 弹出确认框
                        showDeleteConfirmDialog(id);
                        return true; // 返回true表示事件已被处理，不会再触发点击事件
                    });
                } else {
                    // 如果不是管理员，取消长按事件（防止复用导致错乱）
                    tvMsgLeft.setOnLongClickListener(null);
                }
            }

            return convertView;
        }
    }
}