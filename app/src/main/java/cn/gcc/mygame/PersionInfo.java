package cn.gcc.mygame;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import cn.gcc.mygame.SQlite.MySQLiteHelper;
import cn.gcc.mygame.adapter.SpinnerAdapter;
import cn.gcc.mygame.fragment.LeftPersion;

//用户信息界面
public class PersionInfo extends AppCompatActivity {
    private List<String> datas = new ArrayList<>();
    private Spinner spinner;
    private SpinnerAdapter adapter;
    private Intent intent;
    private EditText ed_user;
    private TextView tv_user, tv_grade, tv_money;
    private ImageView iv_back;
    private ProgressBar pb_experience;
    private String sex, account, name;
    private Integer money;
    private double grade;
    MySQLiteHelper mySQLiteHelper;
    private RecyclerView mRecycleView;
    private HomeAdapter mAdapter;
    private int[] grades, likes;
    private String[] usernames, accounts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_persion_info);
//        Log.i("Persion", "Persion执行 ");
        initView();
        SQLiteSearch();
        setDatas();

        mRecycleView = findViewById(R.id.rv_game_list);
        mRecycleView.setLayoutManager(new LinearLayoutManager(this));
        searchALL();
        mAdapter = new HomeAdapter();
        mRecycleView.setAdapter(mAdapter);

//        下拉列表
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                sex = datas.get(i);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });
//        返回键
        iv_back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
//                数据库修改数据
                String get_name = ed_user.getText().toString();
                if (get_name != null && !get_name.isEmpty()) {
                    name = get_name;
                }
                udpdate();
                finish();
            }
        });
    }

    private void initView() {
//        动态加载fragment
//        LeftPersion leftPersion = new LeftPersion();
//        FragmentManager fm = getSupportFragmentManager();
//        FragmentTransaction beginTransaction = fm.beginTransaction();
//        beginTransaction.replace(R.id.p_info,leftPersion);
//        beginTransaction.commit();
        iv_back = findViewById(R.id.iv_back);
        tv_money = findViewById(R.id.tv_money);
        tv_grade = findViewById(R.id.tv_level);
        pb_experience = findViewById(R.id.pr_experience);
        FragmentManager fragmentManager = getSupportFragmentManager();
        LeftPersion leftFragment = (LeftPersion) fragmentManager.findFragmentById(R.id.p_info);
        ed_user = leftFragment.getView().findViewById(R.id.et_use_p);
        tv_user = leftFragment.getView().findViewById(R.id.tv_use_p);
        tv_user.setVisibility(View.GONE);

        mySQLiteHelper = new MySQLiteHelper(this);

        intent = getIntent();
        account = intent.getStringExtra("username");
//      下拉列表的初始化
        datas.add("保密");
        datas.add("男");
        datas.add("女");

        spinner = findViewById(R.id.sp_sex_cho);
        adapter = new SpinnerAdapter(this, datas);
        spinner.setAdapter(adapter);
    }

    //    查询数据库
    private void SQLiteSearch() {
        Cursor cursor = mySQLiteHelper.searcha(account);
        if (cursor != null && cursor.getCount() != 0) {
            cursor.moveToFirst();
            sex = cursor.getString(cursor.getColumnIndexOrThrow("sex"));
            name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            grade = cursor.getDouble(cursor.getColumnIndexOrThrow("grade"));
            money = cursor.getInt(cursor.getColumnIndexOrThrow("money"));
        }
        cursor.close();
    }

    private void searchALL() {
        SQLiteDatabase db = mySQLiteHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("select * from user ORDER BY likes DESC", null);
        if (cursor != null && cursor.getCount() != 0) {
            int i = 0;
            accounts = new String[cursor.getCount()];
            usernames = new String[cursor.getCount()];
            grades = new int[cursor.getCount()];
            likes = new int[cursor.getCount()];
            while (cursor.moveToNext()) {
                accounts[i] = cursor.getString(cursor.getColumnIndexOrThrow("account"));
                usernames[i] = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                grades[i] = (int) cursor.getDouble(cursor.getColumnIndexOrThrow("grade"));
                likes[i] = cursor.getInt(cursor.getColumnIndexOrThrow("likes"));
                i++;
            }
        }
        cursor.close();
        db.close();
    }

    private int udpdate() {
        SQLiteDatabase db = mySQLiteHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("sex", sex);
        values.put("name", name);
        int i = db.update("user", values, "account=?", new String[]{account});
        Log.i("PersionInfo", "插入成功" + i);
        db.close();
        return i;
    }

    private void setDatas() {
//        设置性别栏的值
        int position = adapter.getPosition(sex);
        spinner.setSelection(position);
//        刷新适配器
        adapter.notifyDataSetChanged();
//        用户名的默认值
        ed_user.setHint(name);
//        金币
        tv_money.setText(String.valueOf(money));
//        等级以及经验值
        if (grade > 0 && grade < 1000) {
//            从数据库获取Double型，拆分小数，整数部分
            tv_grade.setText(String.valueOf((int) grade));
            pb_experience.setProgress((int) ((grade % 1) * 100));
        } else if (grade >= 1000) {
            pb_experience.setProgress(100);
            tv_grade.setText("999");
        } else {
            tv_grade.setText("0");
            pb_experience.setProgress(0);
        }
    }

    class HomeAdapter extends RecyclerView.Adapter<HomeAdapter.MyViewHolder> {

        @NonNull
        @Override
        public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            MyViewHolder holder = new MyViewHolder(LayoutInflater
                    .from(PersionInfo.this)
                    .inflate(R.layout.recycle_likes, parent, false));
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
            holder.tv_user.setText(usernames[position]);
            holder.tv_account.setText(accounts[position]);
            holder.tv_grade.setText(grades[position] + "");
            holder.tv_likes.setText(likes[position] + "");
            holder.iv_heart.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                }
            });
        }

        @Override
        public int getItemCount() {
            return grades.length;
        }

        class MyViewHolder extends RecyclerView.ViewHolder {
            TextView tv_user, tv_account, tv_grade, tv_likes;
            ImageView iv_heart;

            @SuppressLint("WrongViewCast")
            public MyViewHolder(@NonNull View itemView) {
                super(itemView);
                tv_user = itemView.findViewById(R.id.tv_user);
                tv_account = itemView.findViewById(R.id.tv_account);
                tv_grade = itemView.findViewById(R.id.tv_grade);
                tv_likes = itemView.findViewById(R.id.tv_likes);
                iv_heart = itemView.findViewById(R.id.heart);
            }
        }
    }
}