package com.cartooninc.avengersnotepad.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.model.NoteHistory;
import com.cartooninc.avengersnotepad.util.DateUtils;

import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {
    public interface Listener {
        void onRestore(NoteHistory history);
    }

    private final List<NoteHistory> items;
    private final Listener listener;

    public HistoryAdapter(List<NoteHistory> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        NoteHistory hist = items.get(position);
        h.tvTime.setText(DateUtils.formatFull(hist.getSavedAt()));
        h.tvReason.setText(hist.getReason().toUpperCase());
        h.tvTitle.setText(hist.getTitle().isEmpty() ? "Untitled Note" : hist.getTitle());
        h.tvPreview.setText(hist.getPlainContent().isEmpty() ? "(Empty content)" : hist.getPlainContent());
        h.itemView.setOnClickListener(v -> listener.onRestore(hist));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvTime, tvReason, tvTitle, tvPreview;

        VH(@NonNull View v) {
            super(v);
            tvTime = v.findViewById(R.id.tv_hist_time);
            tvReason = v.findViewById(R.id.tv_hist_reason);
            tvTitle = v.findViewById(R.id.tv_hist_title);
            tvPreview = v.findViewById(R.id.tv_hist_preview);
        }
    }
}
