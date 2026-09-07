package cn.gcc.mygame.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import cn.gcc.mygame.R;

public class SpinnerAdapter extends BaseAdapter {
    private Context context;
    private List<String> datas;

    public SpinnerAdapter(Context context, List<String> datas) {
        this.context = context;
        this.datas = datas;
    }

    @Override
    public int getCount() {
        return datas.size();
    }

    @Override
    public Object getItem(int i) {
        return datas.get(i);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public View getView(int i, View view, ViewGroup viewGroup) {
        ViewHolder holder;
        if (view == null) {
            holder = new ViewHolder();
            view = LayoutInflater.from(context).inflate(R.layout.adapter_spinner,
                    viewGroup, false);
            holder.titleTxt = view.findViewById(R.id.spinner_item_text);
            view.setTag(holder);
        } else {
            holder = (ViewHolder) view.getTag();
        }
        holder.titleTxt.setText(datas.get(i));
        return view;
    }

    class ViewHolder {
        TextView titleTxt;
    }

    public int getPosition(String value) {
        if (datas != null && !datas.isEmpty()) {
            for (int i = 0; i < datas.size(); i++) {
                if (datas.get(i).equals(value)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
