package com.example.smarttourismapp.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.ChatMessage;

import java.util.List;

public class ChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnQueryClickListener {
        void onQueryClicked(String query);
    }

    private final List<ChatMessage> messages;
    private final OnQueryClickListener queryClickListener;

    public ChatMessageAdapter(List<ChatMessage> messages, OnQueryClickListener queryClickListener) {
        this.messages = messages;
        this.queryClickListener = queryClickListener;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case ChatMessage.TYPE_DATE_DIVIDER:
                return new DateDividerViewHolder(
                        inflater.inflate(R.layout.item_chat_date_divider, parent, false)
                );
            case ChatMessage.TYPE_SUGGESTED_QUERIES:
                return new SuggestedQueriesViewHolder(
                        inflater.inflate(R.layout.item_chat_suggested_queries, parent, false)
                );
            case ChatMessage.TYPE_USER_TEXT:
                return new UserTextViewHolder(
                        inflater.inflate(R.layout.item_chat_user_text, parent, false)
                );
            case ChatMessage.TYPE_AI_ITINERARY:
                return new AiItineraryViewHolder(
                        inflater.inflate(R.layout.item_chat_ai_itinerary, parent, false)
                );
            case ChatMessage.TYPE_AI_TEXT:
            default:
                return new AiTextViewHolder(
                        inflater.inflate(R.layout.item_chat_ai_text, parent, false)
                );
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage item = messages.get(position);
        if (holder instanceof DateDividerViewHolder) {
            ((DateDividerViewHolder) holder).bind(item);
        } else if (holder instanceof AiTextViewHolder) {
            ((AiTextViewHolder) holder).bind(item);
        } else if (holder instanceof SuggestedQueriesViewHolder) {
            ((SuggestedQueriesViewHolder) holder).bind(item, queryClickListener);
        } else if (holder instanceof UserTextViewHolder) {
            ((UserTextViewHolder) holder).bind(item);
        } else if (holder instanceof AiItineraryViewHolder) {
            ((AiItineraryViewHolder) holder).bind(item);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class DateDividerViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvDateLabel;

        DateDividerViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDateLabel = itemView.findViewById(R.id.tvDateLabel);
        }

        void bind(ChatMessage item) {
            tvDateLabel.setText(item.getMessage());
        }
    }

    static class AiTextViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessage;
        private final TextView tvTimestamp;

        AiTextViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }

        void bind(ChatMessage item) {
            tvMessage.setText(item.getMessage());
            tvTimestamp.setText(item.getTimestamp());
        }
    }

    static class SuggestedQueriesViewHolder extends RecyclerView.ViewHolder {
        private final RecyclerView rvSuggestedQueries;

        SuggestedQueriesViewHolder(@NonNull View itemView) {
            super(itemView);
            rvSuggestedQueries = itemView.findViewById(R.id.rvSuggestedQueries);
            rvSuggestedQueries.setLayoutManager(
                    new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false)
            );
        }

        void bind(ChatMessage item, OnQueryClickListener listener) {
            rvSuggestedQueries.setAdapter(new QueryChipAdapter(item.getSuggestedQueries(), listener));
        }
    }

    static class QueryChipAdapter extends RecyclerView.Adapter<QueryChipAdapter.ChipViewHolder> {
        private final List<String> queries;
        private final OnQueryClickListener listener;

        QueryChipAdapter(List<String> queries, OnQueryClickListener listener) {
            this.queries = queries;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ChipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_query_chip, parent, false);
            return new ChipViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ChipViewHolder holder, int position) {
            String query = queries.get(position);
            holder.tvQueryChip.setText(query);
            holder.tvQueryChip.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onQueryClicked(query);
                }
            });
        }

        @Override
        public int getItemCount() {
            return queries.size();
        }

        static class ChipViewHolder extends RecyclerView.ViewHolder {
            final TextView tvQueryChip;

            ChipViewHolder(@NonNull View itemView) {
                super(itemView);
                tvQueryChip = itemView.findViewById(R.id.tvQueryChip);
            }
        }
    }

    static class UserTextViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessage;
        private final TextView tvTimestamp;

        UserTextViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }

        void bind(ChatMessage item) {
            tvMessage.setText(item.getMessage());
            tvTimestamp.setText(item.getTimestamp());
        }
    }

    static class AiItineraryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvRouteBadge;
        private final TextView tvCardTitle;
        private final TextView tvDurationBadge;
        private final TextView tvCardBody;
        private final TextView tvTimestamp;

        AiItineraryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRouteBadge = itemView.findViewById(R.id.tvRouteBadge);
            tvCardTitle = itemView.findViewById(R.id.tvCardTitle);
            tvDurationBadge = itemView.findViewById(R.id.tvDurationBadge);
            tvCardBody = itemView.findViewById(R.id.tvCardBody);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }

        void bind(ChatMessage item) {
            tvRouteBadge.setText(item.getBadge());
            tvCardTitle.setText(item.getTitle());
            tvDurationBadge.setText(item.getDuration());
            tvCardBody.setText(item.getMessage());
            tvTimestamp.setText(item.getTimestamp());
        }
    }
}
