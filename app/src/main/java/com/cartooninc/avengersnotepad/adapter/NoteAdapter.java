package com.cartooninc.avengersnotepad.adapter;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.VH> {
    public interface Listener {
        void onNoteClick(Note note);
        void onNoteLongClick(Note note, View anchor);
    }

    private final List<Note> items = new ArrayList<>();
    private final Set<Long> selectedIds = new HashSet<>();
    private final Listener listener;
    private String highlightQuery = "";
    private boolean hideLockedPreview = true;
    private boolean highContrast = false;
    private boolean selectionMode = false;

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Note> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public List<Note> getSelectedNotes() {
        List<Note> out = new ArrayList<>();
        for (Note n : items) {
            if (selectedIds.contains(n.getId())) out.add(n);
        }
        return out;
    }

    public Set<Long> getSelectedIds() {
        return new HashSet<>(selectedIds);
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void startSelection(long noteId) {
        selectionMode = true;
        selectedIds.clear();
        selectedIds.add(noteId);
        notifyDataSetChanged();
    }

    public void toggleSelection(long noteId) {
        if (selectedIds.contains(noteId)) selectedIds.remove(noteId);
        else selectedIds.add(noteId);
        if (selectedIds.isEmpty()) selectionMode = false;
        notifyDataSetChanged();
    }

    public void selectAll() {
        selectionMode = true;
        selectedIds.clear();
        for (Note n : items) selectedIds.add(n.getId());
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectionMode = false;
        selectedIds.clear();
        notifyDataSetChanged();
    }

    public void setHighlightQuery(String q) {
        this.highlightQuery = q == null ? "" : q.trim();
    }

    public void setPreferences(boolean hideLockedPreview, boolean highContrast) {
        this.hideLockedPreview = hideLockedPreview;
        this.highContrast = highContrast;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Note n = items.get(position);
        Context ctx = h.itemView.getContext();

        boolean isSelected = selectedIds.contains(n.getId());
        int bg = NoteColorPalette.getBgColor(ctx, n.getColorKey());
        int accent = NoteColorPalette.getAccentColor(ctx, n.getColorKey());
        h.card.setCardBackgroundColor(bg);
        if (isSelected) {
            h.card.setStrokeWidth(4);
            h.card.setStrokeColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        } else {
            h.card.setStrokeWidth(highContrast ? 3 : 1);
            h.card.setStrokeColor(highContrast ? accent : ContextCompat.getColor(ctx, R.color.divider_color));
        }

        // Dynamic icon tile per note type
        int iconRes = R.drawable.ic_note;
        if (n.isLocked()) iconRes = R.drawable.ic_lock;
        else if (n.getChecklistTotal() > 0 || n.isChecklist()) iconRes = R.drawable.ic_checklist;
        else if (n.getAudioCount() > 0) iconRes = R.drawable.ic_mic;
        else if ("journal".equalsIgnoreCase(n.getNoteType()) || "diary".equalsIgnoreCase(n.getNoteType())) iconRes = R.drawable.ic_calendar;
        else if ("meeting".equalsIgnoreCase(n.getNoteType())) iconRes = R.drawable.ic_edit;
        h.ivTypeIcon.setImageResource(iconRes);
        h.ivTypeIcon.setColorFilter(isSelected ? ContextCompat.getColor(ctx, R.color.brand_primary) : accent);

        h.tvTitle.setText(highlight(ctx, n.getDisplayTitle(), highlightQuery));

        if (n.isLocked() && hideLockedPreview) {
            h.tvPreview.setText(R.string.lock_note_preview_hidden);
            h.tvPreview.setAlpha(0.8f);
            h.tvPreview.setVisibility(View.VISIBLE);
        } else {
            String prev = n.getPlainPreview().trim();
            h.tvPreview.setAlpha(1f);
            if (prev.isEmpty()) {
                h.tvPreview.setVisibility(View.GONE);
            } else {
                h.tvPreview.setVisibility(View.VISIBLE);
                h.tvPreview.setText(highlight(ctx, prev, highlightQuery));
            }
        }

        h.ivPin.setVisibility(n.isPinned() ? View.VISIBLE : View.GONE);
        h.ivFav.setVisibility(n.isFavorite() ? View.VISIBLE : View.GONE);
        h.ivLock.setVisibility(n.isLocked() ? View.VISIBLE : View.GONE);

        boolean anyBadge = false;
        if (!"note".equalsIgnoreCase(n.getNoteType())) {
            h.tvFolder.setVisibility(View.VISIBLE);
            h.tvFolder.setText(n.getNoteType().toUpperCase(Locale.getDefault()));
            anyBadge = true;
        } else if (!n.getFolderName().isEmpty()) {
            h.tvFolder.setVisibility(View.VISIBLE);
            h.tvFolder.setText(n.getFolderName());
            anyBadge = true;
        } else h.tvFolder.setVisibility(View.GONE);

        if (!n.getCategoryName().isEmpty()) {
            h.tvCategory.setVisibility(View.VISIBLE);
            h.tvCategory.setText(n.getCategoryName());
            anyBadge = true;
        } else h.tvCategory.setVisibility(View.GONE);

        if (n.getChecklistTotal() > 0) {
            h.tvChecklist.setVisibility(View.VISIBLE);
            h.tvChecklist.setText("☑ " + n.getChecklistDone() + "/" + n.getChecklistTotal());
            anyBadge = true;
        } else h.tvChecklist.setVisibility(View.GONE);

        h.ivVoice.setVisibility(n.getAudioCount() > 0 ? View.VISIBLE : View.GONE);
        h.ivAtt.setVisibility(n.getAttachmentCount() > 0 ? View.VISIBLE : View.GONE);
        h.ivRem.setVisibility(n.isHasActiveReminder() ? View.VISIBLE : View.GONE);
        anyBadge = anyBadge || n.getAudioCount() > 0 || n.getAttachmentCount() > 0 || n.isHasActiveReminder();
        h.badgesRow.setVisibility(anyBadge ? View.VISIBLE : View.GONE);

        h.tvDate.setText(DateUtils.formatRelativeOrDate(n.getUpdatedAt()));
        h.tvWords.setText(n.getWordCount() + " w");

        h.itemView.setOnClickListener(v -> listener.onNoteClick(n));
        h.itemView.setOnLongClickListener(v -> {
            listener.onNoteLongClick(n, v);
            return true;
        });
        h.btnMore.setOnClickListener(v -> listener.onNoteLongClick(n, v));
    }

    private CharSequence highlight(Context ctx, String text, String query) {
        if (query == null || query.isEmpty() || text == null || text.isEmpty()) return text;
        String lowerText = text.toLowerCase(Locale.getDefault());
        String lowerQuery = query.toLowerCase(Locale.getDefault());
        int idx = lowerText.indexOf(lowerQuery);
        if (idx < 0) return text;
        SpannableString ss = new SpannableString(text);
        int hiBg = ContextCompat.getColor(ctx, R.color.search_highlight);
        int hiFg = ContextCompat.getColor(ctx, R.color.search_highlight_text);
        while (idx >= 0) {
            ss.setSpan(new BackgroundColorSpan(hiBg), idx, idx + query.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new ForegroundColorSpan(hiFg), idx, idx + query.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            idx = lowerText.indexOf(lowerQuery, idx + query.length());
        }
        return ss;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final View badgesRow;
        final TextView tvTitle, tvPreview, tvFolder, tvCategory, tvChecklist, tvDate, tvWords;
        final ImageView ivPin, ivFav, ivLock, ivVoice, ivAtt, ivRem, ivTypeIcon;
        final ImageButton btnMore;

        VH(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.card_note);
            badgesRow = v.findViewById(R.id.badges_row);
            tvTitle = v.findViewById(R.id.tv_note_title);
            tvPreview = v.findViewById(R.id.tv_note_preview);
            tvFolder = v.findViewById(R.id.tv_folder_badge);
            tvCategory = v.findViewById(R.id.tv_category_badge);
            tvChecklist = v.findViewById(R.id.tv_checklist_badge);
            tvDate = v.findViewById(R.id.tv_note_date);
            tvWords = v.findViewById(R.id.tv_word_badge);
            ivPin = v.findViewById(R.id.iv_pin);
            ivFav = v.findViewById(R.id.iv_fav);
            ivLock = v.findViewById(R.id.iv_lock);
            ivVoice = v.findViewById(R.id.iv_voice_badge);
            ivAtt = v.findViewById(R.id.iv_att_badge);
            ivRem = v.findViewById(R.id.iv_rem_badge);
            ivTypeIcon = v.findViewById(R.id.iv_type_icon);
            btnMore = v.findViewById(R.id.btn_note_more);
        }
    }
}
