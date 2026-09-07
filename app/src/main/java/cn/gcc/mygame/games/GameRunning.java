package cn.gcc.mygame.games;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;

import cn.gcc.mygame.MainActivity;
import cn.gcc.mygame.R;
import cn.gcc.mygame.SQlite.MySQLiteHelper;
import cn.gcc.mygame.StartGame;

public class GameRunning extends AppCompatActivity implements GameUI.OnGameOverListener {

    SurfaceView surfaceView;
    GameUI gameUI;
    String account = "";
    Button btn_back;

    @Override
    public void onGameOver() {

    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_running);
        init();
        gameUI = new GameUI(this, surfaceView);
        gameUI.setOnGameOverListener(new GameUI.OnGameOverListener() {
            @Override
            public void onGameOver() {
                showGameOverDialog();
            }
        });
        btn_back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(GameRunning.this, StartGame.class);
                int money = gameUI.money;
                double exp = gameUI.exp;
                updateMoneyAndExp(money, exp);
                intent.putExtra("username", account);
                startActivity(intent);
                finish();
            }
        });
//        设置Callback以便监听Surface状态变化
//        surfaceHolder.addCallback(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameUI.setRunning(true);
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameUI.setRunning(false);
    }

    private void init() {
        btn_back = findViewById(R.id.button_back);
        surfaceView = findViewById(R.id.suv_game);
        Intent intent = getIntent();
        account = intent.getStringExtra("username");
    }

    private Handler mainHandler = new Handler(Looper.getMainLooper());

    private void showGameOverDialog() {     //结束提示
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                AlertDialog.Builder builder = new AlertDialog.Builder(GameRunning.this);
                builder.setTitle("游戏结束");
                builder.setMessage("敌人进窝了！");
                builder.setNegativeButton("退出", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent intent = new Intent(GameRunning.this, StartGame.class);
                        intent.putExtra("username", account);
                        int money = gameUI.money;
                        double exp = gameUI.exp;
                        updateMoneyAndExp(money, exp);
                        startActivity(intent);
                        finish(); // 关闭当前Activity
                    }
                });
                builder.show();
            }
        });
    }

    private void updateMoneyAndExp(int money, double exp) {
        DecimalFormat df = new DecimalFormat("#.00");
        exp = exp / 100 + Double.parseDouble(df.format(exp % 100));
        MySQLiteHelper helper = new MySQLiteHelper(GameRunning.this);
        Cursor cursor = helper.searcha(account);
        if (cursor.getCount() != 0) {
            cursor.moveToFirst();
            int old_money = cursor.getInt(cursor.getColumnIndexOrThrow("money"));
            double old_exp = cursor.getDouble(cursor.getColumnIndexOrThrow("grade"));
            SQLiteDatabase db = helper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put("money", old_money + money);
            values.put("grade", old_exp + exp);
            db.update("user", values, "account = ?", new String[]{account});
            db.close();
        }
        cursor.close();
    }

    @Override       //响应触摸事件
    public boolean onTouchEvent(MotionEvent event) {
        gameUI.handleTouch(event);
        return true;
    }
}