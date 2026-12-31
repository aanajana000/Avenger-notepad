package com.cartooninc.avengersnotepad.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.model.Attachment;
import com.cartooninc.avengersnotepad.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class AttachmentAdapter extends RecyclerView.Adapter<AttachmentAdapter.VH> {
    public interface Listener {
        void onOpenOrPlay(Attachment att);
        void onMore(Attachment att, View anchor);
        void onSpeedToggle(Attachment att, TextView speedBtn);
    }

    private final List<Attachment> items = new ArrayList<>();
    private final Listener listener;
    private long playingId = -1;
    private float currentSpeed = 1.0f;

    public AttachmentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Attachment> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public void setPlayingState(long attachmentId, float speed) {
        this.playingId = attachmentId;
        this.currentSpeed = speed;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attachment, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Attachment a = items.get(position);
        h.tvName.setText(a.getDisplayName());

        String meta = a.getType().toUpperCase() + " • " + DateUtils.formatFileSize(a.getFileSize());
        if (a.isAudio() && a.getDurationMs() > 0) {
            meta += " • " + DateUtils.formatDuration(a.getDurationMs());
        }
        if (!a.getNoteTitle().isEmpty()) {
            meta += " • " + a.getNoteTitle();
        }
        h.tvMeta.setText(meta);

        if (a.isAudio()) {
            h.ivIcon.setImageResource(R.drawable.ic_mic);
            h.btnPlayOpen.setImageResource(playingId == a.getId() ? R.drawable.ic_stop : R.drawable.ic_play);
            h.btnSpeed.setVisibility(View.VISIBLE);
            h.btnSpeed.setText(String.format("%.2gx", currentSpeed));
            h.btnSpeed.setOnClickListener(v -> listener.onSpeedToggle(a, h.btnSpeed));
        } else if (a.isImage()) {
            h.ivIcon.setImageResource(R.drawable.ic_image);
            h.btnPlayOpen.setImageResource(R.drawable.ic_open_in_new);
            h.btnSpeed.setVisibility(View.GONE);
        } else if (Attachment.TYPE_PDF.equals(a.getType())) {
            h.ivIcon.setImageResource(R.drawable.ic_pdf);
            h.btnPlayOpen.setImageResource(R.drawable.ic_open_in_new);
            h.btnSpeed.setVisibility(View.GONE);
        } else {
            h.ivIcon.setImageResource(R.drawable.ic_attach);
            h.btnPlayOpen.setImageResource(R.drawable.ic_open_in_new);
            h.btnSpeed.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> listener.onOpenOrPlay(a));
        h.btnPlayOpen.setOnClickListener(v -> listener.onOpenOrPlay(a));
        h.btnMore.setOnClickListener(v -> listener.onMore(a, v));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName, tvMeta, btnSpeed;
        final ImageButton btnPlayOpen, btnMore;

        VH(@NonNull View v) {
            super(v);
            ivIcon = v.findViewById(R.id.iv_att_icon);
            tvName = v.findViewById(R.id.tv_att_name);
            tvMeta = v.findViewById(R.id.tv_att_meta);
            btnSpeed = v.findViewById(R.id.btn_speed);
            btnPlayOpen = v.findViewById(R.id.btn_play_open);
            btnMore = v.findViewById(R.id.btn_att_more);
        }
    }
}
