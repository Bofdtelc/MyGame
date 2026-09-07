package cn.gcc.mygame;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import cn.gcc.mygame.SQlite.MySQLiteHelper;

public class Register extends AppCompatActivity {
    private EditText et_username, et_password;
    private Button btn_register;
    private MySQLiteHelper dbHelper;
    private Toolbar toolbar_register;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
//      初始化
        initView();
        toolbar_register.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });
//      注册按钮点击事件
        btn_register.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                //查询用户名是否存在

                String username = et_username.getText().toString();
                String password = et_password.getText().toString();

                if (username.isEmpty()) {
                    Toast.makeText(Register.this, "账号不能为空", Toast.LENGTH_SHORT).show();
                } else if (password.isEmpty()) {
                    Toast.makeText(Register.this, "密码不能为空", Toast.LENGTH_SHORT).show();
                } else {
                    new RegisterTask(username, password).execute();
                }
            }
        });
    }

    private void initView() {
        et_username = findViewById(R.id.re_et_account);
        et_password = findViewById(R.id.re_et_password);
        btn_register = findViewById(R.id.btn_register);
        toolbar_register = findViewById(R.id.toolbar_register);
        dbHelper = new MySQLiteHelper(Register.this);
    }

    private class RegisterTask extends AsyncTask<Void, Void, Boolean> {
        private String username;
        private String password;

        public RegisterTask(String username, String password) {
            this.username = username;
            this.password = password;
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            try {
                // 判断用户名是否已存在
                if (!usernameExists(username)) {
                    // 加密密码
//                    password = encryptPassword(password);
                    // 将注册信息写入数据库
                    insertUser(username, password);
                    return true;
                }
            } catch (Exception e) {
                Log.e("Register", "注册异常", e);
            }
            return false;
        }

        @Override
        protected void onPostExecute(Boolean aBoolean) {
            if (aBoolean) {
                Intent intent = new Intent();
                intent.putExtra("username", username);
                intent.putExtra("password", password);
                setResult(2, intent);
                finish();
            } else {
                Toast.makeText(Register.this, "账号已存在", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // 判断用户名是否已存在的方法（异步）
    private boolean usernameExists(String username) {
        try (Cursor cursor = dbHelper.searcha(username)) {
            return cursor.getCount() > 0;
        }
    }

    // 插入用户信息到数据库的方法（异步）
    private void insertUser(String username, String password) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("account", username);
            values.put("password", password);
            long id = db.insert("user", null, values);
            Log.i("Register", "已注册到第 " + id + " 个");
        } finally {
            db.close();
        }
    }

    // 使用SHA-256算法加密密码
//    private String encryptPassword(String password) throws NoSuchAlgorithmException {
//        MessageDigest md = MessageDigest.getInstance("SHA-256");
//        md.update(password.getBytes());
//        byte[] bytes = md.digest();
//        StringBuilder sb = new StringBuilder();
//        for (int i = 0; i < bytes.length; i++) {
//            sb.append(Integer.toString((bytes[i] & 0xff) + 0x100, 16).substring(1));
//        }
//        return sb.toString();
//    }
}