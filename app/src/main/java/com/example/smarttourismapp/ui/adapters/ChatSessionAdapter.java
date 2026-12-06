package com.example.smarttourismapp.ui.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.AiChatSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Rows of the AI chat history drawer: icon, title, overflow (rename / delete). */
public class ChatSessionAdapter extends RecyclerView.Adapter<ChatSessionAdapter.SessionViewHolder> {

    public interface Listener {
        void onSessionClicked(@NonNull AiChatSession session);

        void onSessionMenu(@NonNull View anchor, @NonNull AiChatSession session);
    }

    private final List<AiChatSession> allSessions = new ArrayList<>();
    private final List<AiChatSession> visibleSessions = new ArrayList<>();
    private final Listener listener;
    @Nullable
    private String selectedSessionId;
    private String query = "";

    public ChatSessionAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void setSessions(@NonNull List<AiChatSession> sessions) {
        allSessions.clear();
        allSessions.addAll(sessions);
        applyFilter();
    }

    public void setSelectedSessionId(@Nullable String sessionId) {
        selectedSessionId = sessionId;
        notifyDataSetChanged();
    }

    /** Case-insensitive title filter, as the web sidebar search does. */
    public void setQuery(@Nullable String newQuery) {
        query = newQuery == null ? "" : newQuery.trim().toLowerCase(Locale.ROOT);
        applyFilter();
    }

    public boolean isEmpty() {
        return visibleSessions.isEmpty();
    }

    private void applyFilter() {
        visibleSessions.clear();
        for (AiChatSession s : allSessions) {
            String title = s.getTitle() == null ? "" : s.getTitle().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || title.contains(query)) {
                visibleSessions.add(s);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        AiChatSession session = visibleSessions.get(position);
        boolean selected = session.getSessionId().equals(selectedSessionId);
        String title = session.getTitle();
        holder.title.setText(title == null || title.trim().isEmpty()
                ? holder.itemView.getContext().getString(R.string.chat_new_chat)
                : title);

        int color = ContextCompat.getColor(holder.itemView.getContext(),
                selected ? R.color.chat_sidebar_text : R.color.chat_sidebar_text_muted);
        holder.title.setTextColor(color);
        holder.title.setTypeface(Typeface.create("sans-serif-medium",
                selected ? Typeface.BOLD : Typeface.NORMAL));
        holder.icon.setColorFilter(color);
        holder.itemView.setActivated(selected);

        holder.itemView.setOnClickListener(v -> listener.onSessionClicked(session));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onSessionMenu(holder.more, session);
            return true;
        });
        holder.more.setOnClickListener(v -> listener.onSessionMenu(v, session));
    }

    @Override
    public int getItemCount() {
        return visibleSessions.size();
    }

    static class SessionViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final ImageButton more;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivSessionIcon);
            title = itemView.findViewById(R.id.tvSessionTitle);
            more = itemView.findViewById(R.id.btnSessionMore);
        }
    }
}
