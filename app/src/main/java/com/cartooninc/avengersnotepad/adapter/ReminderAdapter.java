package com.cartooninc.avengersnotepad.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.VH> {
    public interface Listener {
        void onClick(Reminder r);
        void onDelete(Reminder r);
    }

    private final List<Reminder> items = new ArrayList<>();
    private final Listener listener;

    public ReminderAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Reminder> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reminder, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Reminder r = items.get(position);
        h.tvTitle.setText(r.getTitle().isEmpty() ? r.getNoteTitle() : r.getTitle());
        h.tvTime.setText(DateUtils.formatFull(r.getTriggerAt()));
        String status = r.isActive() ? "Active" : "Completed";
        String repeat = "none".equals(r.getRepeatRule()) ? "One-time" : "Repeats " + r.getRepeatRule();
        h.tvRepeat.setText(status + " • " + repeat + (r.getNoteTitle().isEmpty() ? "" : " • " + r.getNoteTitle()));
        h.itemView.setAlpha(r.isActive() ? 1f : 0.6f);
        h.itemView.setOnClickListener(v -> listener.onClick(r));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvTime, tvRepeat;
        final ImageButton btnDelete;

        VH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tv_rem_title);
            tvTime = v.findViewById(R.id.tv_rem_time);
            tvRepeat = v.findViewById(R.id.tv_rem_repeat);
            btnDelete = v.findViewById(R.id.btn_rem_delete);
        }
    }
}
