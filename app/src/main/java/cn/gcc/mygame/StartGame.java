package cn.gcc.mygame;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import cn.gcc.mygame.SQlite.MySQLiteHelper;
import cn.gcc.mygame.fragment.LeftPersion;
import cn.gcc.mygame.games.GameRunning;

public class StartGame extends AppCompatActivity {
    private TextView tv_user_p;
    private EditText et_user_p;
    private ImageView iv_picture;
    private String name, account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start_game);
        init();
        findViewById(R.id.btn_spine_preview).setOnClickListener(v ->
                startActivity(new Intent(this, cn.gcc.mygame.games.SpinePreviewActivity.class)));
//        头像点击事件
        iv_picture.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(StartGame.this, PersionInfo.class);
                intent.putExtra("username", getAccountFromIntent());
                startActivity(intent);
//                Log.i("StartGame", "StartGame跳转执行");
            }
        });
    }

    //    开始按钮点击事件
    public void StartGame(View view) {
        account = getAccountFromIntent();
        Intent intent = new Intent(this, GameRunning.class);
        intent.putExtra("username", account);
        startActivity(intent);
    }

    private void init() {
//        静态加载fragment
        FragmentManager fragmentManager = getSupportFragmentManager();
        LeftPersion leftFragment = (LeftPersion) fragmentManager.findFragmentById(R.id.left_personal_fragment);
        tv_user_p = leftFragment.getView().findViewById(R.id.tv_use_p);
        iv_picture = leftFragment.getView().findViewById(R.id.iv_picture);
        iv_picture.setContentDescription(getString(R.string.action_view_profile));
        et_user_p = leftFragment.getView().findViewById(R.id.et_use_p);
        et_user_p.setVisibility(View.GONE);

    }

    //  获取焦点时，进程恢复时调用
    @Override
    protected void onResume() {
        super.onResume();
//       获取账号
        account = getAccountFromIntent();
        if (account != null) {
            MySQLiteHelper mySQLiteHelper = new MySQLiteHelper(this);
            Cursor cursor = mySQLiteHelper.searcha(account);
            cursor.moveToFirst();
            name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            tv_user_p.setText(name);
            cursor.close();
        }
    }

    //    获取账号
    private String getAccountFromIntent() {
        Intent intent = getIntent();
        return intent.getStringExtra("username");
    }
}
