package cn.gcc.mygame;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import cn.gcc.mygame.SQlite.MySQLiteHelper;

public class Login extends AppCompatActivity {
    private Intent intent;
    private TextView textView;
    private EditText username,password;
    private Button login_button;
    private Toolbar toolbar_login;
    private MySQLiteHelper dbHelper;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        dbHelper = new MySQLiteHelper(this);
//      初始化
        initData();
//        返回键
        toolbar_login.setNavigationOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                finish();
            }
        });
//      登录按钮点击事件
        login_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String name = username.getText().toString();
                String pwd = password.getText().toString();
                new LoginTask(name,pwd).execute();
            }
        });
//      去注册的TextView点击事件，跳转到注册界面，数据回传,请求码：1
        textView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                intent = new Intent(Login.this,Register.class);
                startActivityForResult(intent,1);
            }
        });
    }
//  注册界面回传的数据处理
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(requestCode == 1 && resultCode == 2)
        {
            String get_name = data.getStringExtra("username");
            String get_password = data.getStringExtra("password");
            if (get_name.isEmpty() || get_password.isEmpty()){
                showToast("注册失败：获取数据失败");
            }else {
                username.setText(get_name);
                password.setText(get_password);
                showToast("注册成功");
            }
        }
    }
    private void initData() {
        username = findViewById(R.id.lo_et_account);
        password = findViewById(R.id.lo_et_password);
        textView = findViewById(R.id.tv_register);
        login_button = findViewById(R.id.btn_login);
        toolbar_login = findViewById(R.id.toolbar_login);
    }
    private class LoginTask extends AsyncTask<Void,Void,Boolean> {
        private String name,pwd;
        private Cursor cursor = null;
        public LoginTask(String name, String pwd) {
            this.name = name;
            this.pwd = pwd;
        }
        @Override
        protected Boolean doInBackground(Void... voids) {
            try {
                cursor = dbHelper.searcha(name);
                if (cursor!= null && cursor.getCount()> 0) {
                    cursor.moveToFirst();
                    String storedPwd = cursor.getString(cursor.getColumnIndexOrThrow("password"));
                    // 这里直接使用equals进行密码比较
                    return pwd.equals(storedPwd);
                } else {
                    return false;
                }
            } catch (Exception e) {
                // 在实际应用中，应该将异常信息记录到日志系统，而不是简单打印
                e.printStackTrace();
                return false;
            } finally {
                if (cursor != null && !cursor.isClosed()) {
                    cursor.close();
                }
            }
        }
        @Override
        protected void onPostExecute(Boolean result) {
            super.onPostExecute(result);
            if (result) {
                intent = new Intent(Login.this,StartGame.class);
                intent.putExtra("username",name);
                startActivity(intent);
                finish();
//                showToast("登录成功");
            } else {
                if (name.isEmpty())showToast("账号不能为空");
                else if (pwd.isEmpty())showToast("请输入密码");
                else if (cursor.getCount() == 0) {
                    showToast("账号不存在");
                } else {
                    showToast("密码错误");
                }
            }
            cursor.close();
        }
    }
    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}