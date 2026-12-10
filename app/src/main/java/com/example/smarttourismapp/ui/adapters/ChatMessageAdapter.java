package com.example.smarttourismapp.ui.adapters;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.utils.LocaleHelper;

import java.util.List;
import java.util.Locale;

public class ChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnQueryClickListener {
        void onQueryClicked(String query);
        /** @param position adapter position of the chip row whose refresh button was tapped */
        default void onRefreshRequested(int position) {}
        default void onEditUserMessage(int position, String message) {}
        default void onRegenerateRequested(int position, String message) {}
        default void onPlaceSuggestionClicked(AiPlaceSuggestion place) {}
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
            case ChatMessage.TYPE_AI_PLACES:
                return new AiPlacesViewHolder(
                        inflater.inflate(R.layout.item_chat_ai_places, parent, false)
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
            ((AiTextViewHolder) holder).bind(item, queryClickListener);
        } else if (holder instanceof SuggestedQueriesViewHolder) {
            ((SuggestedQueriesViewHolder) holder).bind(item, queryClickListener);
        } else if (holder instanceof UserTextViewHolder) {
            ((UserTextViewHolder) holder).bind(item, queryClickListener);
        } else if (holder instanceof AiItineraryViewHolder) {
            ((AiItineraryViewHolder) holder).bind(item);
        } else if (holder instanceof AiPlacesViewHolder) {
            ((AiPlacesViewHolder) holder).bind(item, queryClickListener);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    private static void copyToClipboard(Context context, String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText(label, text);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(context, R.string.chat_copied_to_clipboard, Toast.LENGTH_SHORT).show();
        }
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
        private final ImageButton btnCopyAiMessage;
        private final ImageButton btnRegenerateAiMessage;
        private final ImageButton btnThumbsUp;
        private final ImageButton btnThumbsDown;

        AiTextViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            btnCopyAiMessage = itemView.findViewById(R.id.btnCopyAiMessage);
            btnRegenerateAiMessage = itemView.findViewById(R.id.btnRegenerateAiMessage);
            btnThumbsUp = itemView.findViewById(R.id.btnThumbsUp);
            btnThumbsDown = itemView.findViewById(R.id.btnThumbsDown);
        }

        void bind(ChatMessage item, OnQueryClickListener listener) {
            tvMessage.setText(item.getMessage());

            if (btnCopyAiMessage != null) {
                btnCopyAiMessage.setOnClickListener(v ->
                        copyToClipboard(v.getContext(), "AI Message", item.getMessage())
                );
            }
            if (btnRegenerateAiMessage != null) {
                btnRegenerateAiMessage.setOnClickListener(v -> {
                    if (listener != null) {
                        int pos = getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            listener.onRegenerateRequested(pos, item.getMessage());
                        }
                    }
                });
            }
            if (btnThumbsUp != null) {
                btnThumbsUp.setOnClickListener(v ->
                        Toast.makeText(v.getContext(), R.string.chat_feedback_thanks, Toast.LENGTH_SHORT).show()
                );
            }
            if (btnThumbsDown != null) {
                btnThumbsDown.setOnClickListener(v ->
                        Toast.makeText(v.getContext(), R.string.chat_feedback_recorded, Toast.LENGTH_SHORT).show()
                );
            }
        }
    }

    static class SuggestedQueriesViewHolder extends RecyclerView.ViewHolder {
        private final RecyclerView rvSuggestedQueries;
        private final View btnRefreshSuggestions;

        SuggestedQueriesViewHolder(@NonNull View itemView) {
            super(itemView);
            rvSuggestedQueries = itemView.findViewById(R.id.rvSuggestedQueries);
            btnRefreshSuggestions = itemView.findViewById(R.id.btnRefreshSuggestions);
            rvSuggestedQueries.setLayoutManager(new GridLayoutManager(itemView.getContext(), 2));
        }

        void bind(ChatMessage item, OnQueryClickListener listener) {
            rvSuggestedQueries.setAdapter(new QueryChipAdapter(item.getSuggestedQueries(), listener));
            if (btnRefreshSuggestions != null) {
                btnRefreshSuggestions.setOnClickListener(v -> {
                    if (listener == null) {
                        return;
                    }
                    int pos = getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onRefreshRequested(pos);
                    }
                });
            }
        }
    }

    public static class QueryChipAdapter extends RecyclerView.Adapter<QueryChipAdapter.ChipViewHolder> {
        private final List<String> queries;
        private final OnQueryClickListener listener;

        public QueryChipAdapter(List<String> queries, OnQueryClickListener listener) {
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
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onQueryClicked(query);
                }
            });
        }

        @Override
        public int getItemCount() {
            return queries.size();
        }

        public static class ChipViewHolder extends RecyclerView.ViewHolder {
            final TextView tvQueryChip;

            ChipViewHolder(@NonNull View itemView) {
                super(itemView);
                tvQueryChip = itemView.findViewById(R.id.tvQueryChip);
            }
        }
    }

    static class UserTextViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessage;
        private final ImageButton btnCopyUserMessage;
        private final ImageButton btnEditUserMessage;

        UserTextViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            btnCopyUserMessage = itemView.findViewById(R.id.btnCopyUserMessage);
            btnEditUserMessage = itemView.findViewById(R.id.btnEditUserMessage);
        }

        void bind(ChatMessage item, OnQueryClickListener listener) {
            tvMessage.setText(item.getMessage());

            if (btnCopyUserMessage != null) {
                btnCopyUserMessage.setOnClickListener(v ->
                        copyToClipboard(v.getContext(), "User Message", item.getMessage())
                );
            }
            if (btnEditUserMessage != null) {
                btnEditUserMessage.setOnClickListener(v -> {
                    if (listener != null) {
                        int pos = getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            listener.onEditUserMessage(pos, item.getMessage());
                        }
                    }
                });
            }
        }
    }

    static class AiItineraryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvRouteBadge;
        private final TextView tvCardTitle;
        private final TextView tvDurationBadge;
        private final TextView tvCardBody;

        AiItineraryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRouteBadge = itemView.findViewById(R.id.tvRouteBadge);
            tvCardTitle = itemView.findViewById(R.id.tvCardTitle);
            tvDurationBadge = itemView.findViewById(R.id.tvDurationBadge);
            tvCardBody = itemView.findViewById(R.id.tvCardBody);
        }

        void bind(ChatMessage item) {
            tvRouteBadge.setText(item.getBadge());
            tvCardTitle.setText(item.getTitle());
            tvDurationBadge.setText(item.getDuration());
            tvCardBody.setText(item.getMessage());
        }
    }

    /**
     * Horizontal destination card row attached to an AI reply (data.recommendations).
     */
    static class AiPlacesViewHolder extends RecyclerView.ViewHolder {
        private final RecyclerView rvAiPlaceCards;

        AiPlacesViewHolder(@NonNull View itemView) {
            super(itemView);
            rvAiPlaceCards = itemView.findViewById(R.id.rvAiPlaceCards);
            rvAiPlaceCards.setLayoutManager(
                    new LinearLayoutManager(itemView.getContext(),
                            LinearLayoutManager.HORIZONTAL, false));
        }

        void bind(ChatMessage item, OnQueryClickListener listener) {
            rvAiPlaceCards.setAdapter(new AiPlaceCardAdapter(item.getPlaceSuggestions(), listener));
        }
    }

    public static class AiPlaceCardAdapter
            extends RecyclerView.Adapter<AiPlaceCardAdapter.PlaceViewHolder> {

        private final List<AiPlaceSuggestion> places;
        private final OnQueryClickListener listener;

        public AiPlaceCardAdapter(List<AiPlaceSuggestion> places, OnQueryClickListener listener) {
            this.places = places;
            this.listener = listener;
        }

        @NonNull
        @Override
        public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_ai_place_card, parent, false);
            return new PlaceViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {
            holder.bind(places.get(position), listener);
        }

        @Override
        public int getItemCount() {
            return places != null ? places.size() : 0;
        }

        public static class PlaceViewHolder extends RecyclerView.ViewHolder {
            private final TextView tvPlaceName;
            private final TextView tvPlaceMeta;
            private final TextView tvPlaceRating;
            private final TextView tvPlaceDescription;
            private final TextView tvPlacePrice;

            PlaceViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPlaceName = itemView.findViewById(R.id.tvPlaceName);
                tvPlaceMeta = itemView.findViewById(R.id.tvPlaceMeta);
                tvPlaceRating = itemView.findViewById(R.id.tvPlaceRating);
                tvPlaceDescription = itemView.findViewById(R.id.tvPlaceDescription);
                tvPlacePrice = itemView.findViewById(R.id.tvPlacePrice);
            }

            void bind(AiPlaceSuggestion place, OnQueryClickListener listener) {
                boolean khmer = LocaleHelper.isKhmer(itemView.getContext());
                String name = place.getDisplayName(khmer);
                tvPlaceName.setText(name != null ? name : "");
                tvPlaceName.setVisibility(name != null ? View.VISIBLE : View.GONE);

                String meta = place.getMetaLine(khmer);
                tvPlaceMeta.setText(meta != null ? meta : "");
                tvPlaceMeta.setVisibility(meta != null ? View.VISIBLE : View.GONE);

                if (place.hasRating()) {
                    tvPlaceRating.setText(itemView.getContext().getString(
                            R.string.chat_card_rating,
                            String.format(Locale.US, "%.1f", place.getRating())));
                    tvPlaceRating.setVisibility(View.VISIBLE);
                } else {
                    tvPlaceRating.setVisibility(View.GONE);
                }

                String description = place.getDescription(khmer);
                boolean hasDescription = description != null && !description.trim().isEmpty();
                tvPlaceDescription.setText(hasDescription ? description.trim() : "");
                tvPlaceDescription.setVisibility(hasDescription ? View.VISIBLE : View.GONE);

                String price = place.getPriceLine();
                tvPlacePrice.setText(price != null ? price : "");
                tvPlacePrice.setVisibility(price != null ? View.VISIBLE : View.GONE);

                itemView.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onPlaceSuggestionClicked(place);
                    }
                });
            }
        }
    }
}
