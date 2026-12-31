package com.cartooninc.avengersnotepad.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.model.ChecklistItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChecklistAdapter extends RecyclerView.Adapter<ChecklistAdapter.VH> {
    public interface Listener {
        void onToggle(ChecklistItem item, boolean checked);
        void onEdit(ChecklistItem item);
        void onDelete(ChecklistItem item);
        void onOrderChanged(List<ChecklistItem> reordered);
        default void onOpenParentNote(ChecklistItem item) {}
    }

    private final List<ChecklistItem> items = new ArrayList<>();
    private final Listener listener;
    private final boolean showParentNote;
    private final boolean showReorder;

    public ChecklistAdapter(Listener listener, boolean showParentNote, boolean showReorder) {
        this.listener = listener;
        this.showParentNote = showParentNote;
        this.showReorder = showReorder;
    }

    public void setItems(List<ChecklistItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public List<ChecklistItem> getItems() {
        return items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checklist, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ChecklistItem item = items.get(position);
        h.cb.setOnCheckedChangeListener(null);
        h.cb.setChecked(item.isChecked());
        h.tvText.setText(item.getText());
        if (item.isChecked()) {
            h.tvText.setPaintFlags(h.tvText.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            h.tvText.setAlpha(0.55f);
        } else {
            h.tvText.setPaintFlags(h.tvText.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            h.tvText.setAlpha(1f);
        }

        if (showParentNote && !item.getNoteTitle().isEmpty()) {
            h.tvParent.setVisibility(View.VISIBLE);
            h.tvParent.setText("↗ " + item.getNoteTitle());
            h.tvParent.setOnClickListener(v -> listener.onOpenParentNote(item));
        } else {
            h.tvParent.setVisibility(View.GONE);
        }

        h.btnUp.setVisibility(showReorder ? View.VISIBLE : View.GONE);
        h.btnDown.setVisibility(showReorder ? View.VISIBLE : View.GONE);

        h.cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setChecked(isChecked);
            listener.onToggle(item, isChecked);
        });
        h.tvText.setOnClickListener(v -> listener.onEdit(item));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(item));
        h.btnUp.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos > 0) {
                Collections.swap(items, pos, pos - 1);
                notifyItemMoved(pos, pos - 1);
                listener.onOrderChanged(new ArrayList<>(items));
            }
        });
        h.btnDown.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos >= 0 && pos < items.size() - 1) {
                Collections.swap(items, pos, pos + 1);
                notifyItemMoved(pos, pos + 1);
                listener.onOrderChanged(new ArrayList<>(items));
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final CheckBox cb;
        final TextView tvText, tvParent;
        final ImageButton btnUp, btnDown, btnDelete;

        VH(@NonNull View v) {
            super(v);
            cb = v.findViewById(R.id.cb_item);
            tvText = v.findViewById(R.id.tv_item_text);
            tvParent = v.findViewById(R.id.tv_parent_note);
            btnUp = v.findViewById(R.id.btn_move_up);
            btnDown = v.findViewById(R.id.btn_move_down);
            btnDelete = v.findViewById(R.id.btn_delete_item);
        }
    }
}
