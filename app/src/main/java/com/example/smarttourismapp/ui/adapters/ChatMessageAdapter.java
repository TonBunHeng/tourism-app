package com.example.smarttourismapp.ui.adapters;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.method.LinkMovementMethod;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.remote.response.AiSource;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.utils.ChatMarkdown;
import com.example.smarttourismapp.utils.LocaleHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /** Text of the AI bubble while a reply is pending; shown as the "is thinking" indicator. */
    public static final String THINKING_PLACEHOLDER = "Thinking...";

    /** Payload that only re-checks whether a chip row is still the latest item. */
    private static final Object PAYLOAD_SUGGESTION_VISIBILITY = new Object();

    /** The web chat shows at most two source cards per answer. */
    private static final int MAX_SOURCE_CARDS = 2;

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
    /** Chip row whose topics are being refreshed (web: spinning icon, "Refreshing...", faded chips). */
    @Nullable
    private ChatMessage refreshingRow;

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
            case ChatMessage.TYPE_AI_TOOL:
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
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (holder instanceof SuggestedQueriesViewHolder
                && !payloads.isEmpty() && payloads.contains(PAYLOAD_SUGGESTION_VISIBILITY)) {
            ((SuggestedQueriesViewHolder) holder).setShown(isStandaloneChipRowShown(position));
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage item = messages.get(position);
        if (holder instanceof DateDividerViewHolder) {
            ((DateDividerViewHolder) holder).bind(item);
        } else if (holder instanceof AiTextViewHolder) {
            ((AiTextViewHolder) holder).bind(item, queryClickListener, bubbleChips(position),
                    isRefreshing(position + 1));
        } else if (holder instanceof SuggestedQueriesViewHolder) {
            ((SuggestedQueriesViewHolder) holder).bind(item, queryClickListener, isRefreshing(position));
            ((SuggestedQueriesViewHolder) holder).setShown(isStandaloneChipRowShown(position));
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

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof AiTextViewHolder) {
            ((AiTextViewHolder) holder).stopThinking();
            applyRefreshState(((AiTextViewHolder) holder).layoutBubbleSuggestions, false);
        } else if (holder instanceof SuggestedQueriesViewHolder) {
            applyRefreshState(holder.itemView, false);
        }
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewDetachedFromWindow(holder);
        if (holder instanceof AiTextViewHolder) {
            ((AiTextViewHolder) holder).stopThinking();
        }
    }

    @Override
    public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewAttachedToWindow(holder);
        if (holder instanceof AiTextViewHolder) {
            ((AiTextViewHolder) holder).resumeThinkingIfShown();
        }
    }

    /**
     * Like the web chat, follow-up topics are shown only under the newest message. Call after
     * messages are added so older chip rows hide (and the newest one shows).
     */
    public void refreshSuggestionVisibility() {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getType() == ChatMessage.TYPE_SUGGESTED_QUERIES) {
                notifyItemChanged(i, PAYLOAD_SUGGESTION_VISIBILITY);
                if (i > 0 && messages.get(i - 1).getType() == ChatMessage.TYPE_AI_TEXT) {
                    notifyItemChanged(i - 1, PAYLOAD_SUGGESTION_VISIBILITY);
                }
            }
        }
    }

    /** A chip row changed (refresh): redraw it and the answer bubble that may be showing it. */
    public void notifySuggestionsChanged(int chipRowPosition) {
        notifyItemChanged(chipRowPosition);
        if (chipRowPosition > 0
                && messages.get(chipRowPosition - 1).getType() == ChatMessage.TYPE_AI_TEXT) {
            notifyItemChanged(chipRowPosition - 1);
        }
    }

    /** Shows (row != null) or clears the loading state of a chip row's Refresh. */
    public void setRefreshingSuggestions(@Nullable ChatMessage row) {
        if (refreshingRow == row) {
            return;
        }
        ChatMessage previous = refreshingRow;
        refreshingRow = row;
        notifyRow(previous);
        notifyRow(row);
    }

    private void notifyRow(@Nullable ChatMessage row) {
        if (row == null) {
            return;
        }
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i) == row) {
                notifySuggestionsChanged(i);
                return;
            }
        }
    }

    private boolean isRefreshing(int position) {
        return refreshingRow != null && position >= 0 && position < messages.size()
                && messages.get(position) == refreshingRow;
    }

    /**
     * Web Refresh while loading: the icon spins and turns navy, the label reads "Refreshing...",
     * the button is disabled and the chips fade to half opacity and stop taking taps.
     */
    static void applyRefreshState(@NonNull View header, boolean refreshing) {
        View button = header.findViewById(R.id.btnRefreshSuggestions);
        ImageView icon = header.findViewById(R.id.ivRefreshSuggestions);
        TextView label = header.findViewById(R.id.tvRefreshSuggestions);
        if (button == null || icon == null || label == null) {
            return;
        }
        Context context = header.getContext();
        int color = ContextCompat.getColor(context, refreshing ? R.color.aichat_navy : R.color.aichat_slate_muted);
        button.setEnabled(!refreshing);
        label.setText(refreshing ? R.string.chat_refreshing : R.string.chat_refresh);
        label.setTextColor(color);
        icon.setColorFilter(color);

        Object tag = icon.getTag(R.id.ivRefreshSuggestions);
        ObjectAnimator spin = tag instanceof ObjectAnimator ? (ObjectAnimator) tag : null;
        if (refreshing) {
            if (spin == null) {
                spin = ObjectAnimator.ofFloat(icon, View.ROTATION, 0f, 360f);
                spin.setDuration(1000);
                spin.setInterpolator(new LinearInterpolator());
                spin.setRepeatCount(ValueAnimator.INFINITE);
                icon.setTag(R.id.ivRefreshSuggestions, spin);
            }
            if (!spin.isStarted()) {
                spin.start();
            }
        } else {
            if (spin != null) {
                spin.cancel();
            }
            icon.setRotation(0f);
        }
    }

    private static void setChipsEnabled(@NonNull ViewGroup container, boolean enabled) {
        container.setAlpha(enabled ? 1f : 0.5f);
        for (int i = 0; i < container.getChildCount(); i++) {
            container.getChildAt(i).setEnabled(enabled);
        }
    }

    private boolean isLatest(int position) {
        return position == messages.size() - 1;
    }

    /**
     * Web: follow-up topics sit inside the newest answer bubble. They do when the chip row comes
     * right after that answer; after a card (itinerary / places) the chip row draws them itself.
     */
    @Nullable
    private List<String> bubbleChips(int aiPosition) {
        int chipPosition = aiPosition + 1;
        if (!isLatest(chipPosition)) {
            return null;
        }
        ChatMessage next = messages.get(chipPosition);
        return next.getType() == ChatMessage.TYPE_SUGGESTED_QUERIES ? next.getSuggestedQueries() : null;
    }

    private boolean isStandaloneChipRowShown(int position) {
        if (!isLatest(position)) {
            return false;
        }
        return position == 0 || messages.get(position - 1).getType() != ChatMessage.TYPE_AI_TEXT;
    }

    private static void openUrl(@NonNull Context context, @Nullable String url) {
        if (url == null) {
            return;
        }
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(context, url, Toast.LENGTH_SHORT).show();
        }
    }

    /** Small tinted icon before/after a link label, sized to the text like the web lucide icons. */
    private static void setLinkIcon(@NonNull TextView view, @DrawableRes int icon, boolean before) {
        Drawable drawable = ContextCompat.getDrawable(view.getContext(), icon);
        if (drawable == null) {
            return;
        }
        drawable = drawable.mutate();
        drawable.setTint(view.getCurrentTextColor());
        int size = Math.round(view.getTextSize() * 0.85f);
        drawable.setBounds(0, 0, size, size);
        view.setCompoundDrawablesRelative(before ? drawable : null, null, before ? null : drawable, null);
    }

    /** Same keyword rules as the web chat's getTopicIcon (chatUtils.js). */
    @DrawableRes
    public static int topicIcon(String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (containsAny(t, "temple", "angkor", "wat", "bayon", "palace", "pagoda", "ruin", "heritage",
                "banteay", "ប្រាសាទ", "អង្គរ", "វាំង")) {
            return R.drawable.ic_ai_landmark;
        }
        if (containsAny(t, "hotel", "resort", "stay", "accommodation", "room", "សណ្ឋាគារ", "ផ្ទះសំណាក់")) {
            return R.drawable.ic_ai_bed;
        }
        if (containsAny(t, "food", "dish", "cuisine", "restaurant", "amok", "dining", "eat", "lunch",
                "dinner", "crab", "ម្ហូប", "អាហារ", "អាមុក")) {
            return R.drawable.ic_ai_utensils;
        }
        if (containsAny(t, "transport", "transit", "flight", "bus", "car", "taxi", "passapp", "tuk",
                "ឡាន", "តាក់ស៊ី", "កង់បី")) {
            return R.drawable.ic_ai_car;
        }
        if (containsAny(t, "itinerary", "day", "schedule", "plan", "calendar", "3-day", "គម្រោង",
                "ដំណើរកម្សាន្ត")) {
            return R.drawable.ic_ai_calendar;
        }
        if (containsAny(t, "beach", "island", "sea", "ocean", "koh rong", "ferry", "ឆ្នេរ", "កោះ")) {
            return R.drawable.ic_ai_compass;
        }
        if (containsAny(t, "budget", "cost", "price", "currency", "dollar", "riel", "khr", "usd", "money",
                "លុយ", "ប្រាក់", "តម្លៃ", "ថវិកា")) {
            return R.drawable.ic_ai_dollar;
        }
        if (containsAny(t, "sun", "sunrise", "sunset", "weather", "season", "climate", "ថ្ងៃរះ", "ថ្ងៃលិច",
                "អាកាសធាតុ")) {
            return R.drawable.ic_ai_sun;
        }
        if (containsAny(t, "nature", "park", "waterfall", "mountain", "forest", "ទឹកធ្លាក់", "ព្រៃ", "ភ្នំ",
                "ធម្មជាតិ")) {
            return R.drawable.ic_ai_map_pin;
        }
        return R.drawable.ic_ai_compass;
    }

    private static boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    /** Drops leading emoji/punctuation so chips read like the web titles. */
    @NonNull
    public static String cleanTopic(String query) {
        if (query == null) {
            return "";
        }
        String clean = query.replaceFirst("^[^\\p{L}\\p{N}]+", "").trim();
        return clean.isEmpty() ? query.trim() : clean;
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
        private final View layoutAiContent;
        private final View bubbleAi;
        private final TextView tvMessage;
        private final View layoutAiHeader;
        private final View layoutAiActions;
        private final View layoutThinking;
        private final View layoutSources;
        private final LinearLayout layoutSourceCards;
        private final View layoutBubbleSuggestions;
        private final LinearLayout layoutBubbleChips;
        private final View btnBubbleRefresh;
        private final View[] thinkingDots;
        private final List<ObjectAnimator> thinkingAnimators = new ArrayList<>();
        private final ImageButton btnCopyAiMessage;
        private final ImageButton btnRegenerateAiMessage;
        private final ImageButton btnThumbsUp;
        private final ImageButton btnThumbsDown;
        /** Web-style feedback toggle: 1 = liked, -1 = disliked, 0 = none. */
        private int feedback;

        AiTextViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutAiContent = itemView.findViewById(R.id.layoutAiContent);
            bubbleAi = itemView.findViewById(R.id.bubbleAi);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            layoutAiHeader = itemView.findViewById(R.id.layoutAiHeader);
            layoutAiActions = itemView.findViewById(R.id.layoutAiActions);
            layoutThinking = itemView.findViewById(R.id.layoutThinking);
            layoutSources = itemView.findViewById(R.id.layoutSources);
            layoutSourceCards = itemView.findViewById(R.id.layoutSourceCards);
            layoutBubbleSuggestions = itemView.findViewById(R.id.layoutBubbleSuggestions);
            layoutBubbleChips = itemView.findViewById(R.id.layoutBubbleChips);
            btnBubbleRefresh = layoutBubbleSuggestions.findViewById(R.id.btnRefreshSuggestions);
            thinkingDots = new View[]{
                    itemView.findViewById(R.id.dotThinking1),
                    itemView.findViewById(R.id.dotThinking2),
                    itemView.findViewById(R.id.dotThinking3)
            };
            btnCopyAiMessage = itemView.findViewById(R.id.btnCopyAiMessage);
            btnRegenerateAiMessage = itemView.findViewById(R.id.btnRegenerateAiMessage);
            btnThumbsUp = itemView.findViewById(R.id.btnThumbsUp);
            btnThumbsDown = itemView.findViewById(R.id.btnThumbsDown);
        }

        void bind(ChatMessage item, OnQueryClickListener listener, @Nullable List<String> chips,
                  boolean refreshingChips) {
            String raw = item.getMessage() == null ? "" : item.getMessage();
            boolean thinking = THINKING_PLACEHOLDER.equals(raw);
            layoutAiHeader.setVisibility(thinking ? View.GONE : View.VISIBLE);
            layoutAiActions.setVisibility(thinking ? View.GONE : View.VISIBLE);
            bubbleAi.setVisibility(thinking ? View.GONE : View.VISIBLE);
            layoutThinking.setVisibility(thinking ? View.VISIBLE : View.GONE);
            if (thinking) {
                setFullWidth(false);
                startThinking();
                return;
            }
            stopThinking();

            CharSequence rendered = ChatMarkdown.render(itemView.getContext(), raw);
            tvMessage.setText(rendered);
            tvMessage.setMovementMethod(ChatMarkdown.hasLinks(rendered)
                    ? LinkMovementMethod.getInstance() : null);

            boolean hasSources = bindSources(item.getSources());
            boolean hasChips = bindChips(chips, listener, refreshingChips);
            // Cards inside the bubble make it as wide as the web's 85% column.
            setFullWidth(hasSources || hasChips);

            feedback = 0;
            applyFeedbackTint();

            btnCopyAiMessage.setOnClickListener(v ->
                    copyToClipboard(v.getContext(), "AI Message", raw));
            btnRegenerateAiMessage.setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onRegenerateRequested(pos, raw);
                    }
                }
            });
            btnThumbsUp.setOnClickListener(v -> {
                feedback = feedback == 1 ? 0 : 1;
                applyFeedbackTint();
                if (feedback == 1) {
                    Toast.makeText(v.getContext(), R.string.chat_feedback_thanks, Toast.LENGTH_SHORT).show();
                }
            });
            btnThumbsDown.setOnClickListener(v -> {
                feedback = feedback == -1 ? 0 : -1;
                applyFeedbackTint();
                if (feedback == -1) {
                    Toast.makeText(v.getContext(), R.string.chat_feedback_recorded, Toast.LENGTH_SHORT).show();
                }
            });
        }

        private void setFullWidth(boolean full) {
            ConstraintLayout.LayoutParams contentParams =
                    (ConstraintLayout.LayoutParams) layoutAiContent.getLayoutParams();
            int contentWidth = full ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT;
            if (contentParams.width != contentWidth) {
                contentParams.width = contentWidth;
                // constrainedWidth turns a wrap_content width into MATCH_CONSTRAINT_WRAP and that
                // sticks after switching to 0dp, so reset both or the column stays shrink-wrapped.
                contentParams.constrainedWidth = !full;
                contentParams.matchConstraintDefaultWidth = full
                        ? ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_SPREAD
                        : ConstraintLayout.LayoutParams.MATCH_CONSTRAINT_WRAP;
                layoutAiContent.setLayoutParams(contentParams);
            }
            ViewGroup.LayoutParams bubbleParams = bubbleAi.getLayoutParams();
            int bubbleWidth = full ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT;
            if (bubbleParams.width != bubbleWidth) {
                bubbleParams.width = bubbleWidth;
                bubbleAi.setLayoutParams(bubbleParams);
            }
        }

        /** "AI Tourism Source:" cards (first two), like the web reply. */
        private boolean bindSources(@NonNull List<AiSource> sources) {
            layoutSourceCards.removeAllViews();
            Context context = itemView.getContext();
            boolean khmer = LocaleHelper.isKhmer(context);
            LayoutInflater inflater = LayoutInflater.from(context);
            int shown = 0;
            for (AiSource source : sources) {
                if (shown >= MAX_SOURCE_CARDS) {
                    break;
                }
                String name = source != null ? source.getDisplayName(khmer) : null;
                if (name == null) {
                    continue;
                }
                View card = inflater.inflate(R.layout.item_chat_source_card, layoutSourceCards, false);
                ((TextView) card.findViewById(R.id.tvSourceName)).setText(name);

                TextView category = card.findViewById(R.id.tvSourceCategory);
                String categoryText = source.getCategory();
                category.setText(categoryText != null ? categoryText : "");
                category.setVisibility(categoryText != null ? View.VISIBLE : View.GONE);

                String place = source.getPlace();
                ((TextView) card.findViewById(R.id.tvSourcePlace)).setText(place != null ? place : "");
                card.findViewById(R.id.layoutSourcePlace).setVisibility(place != null ? View.VISIBLE : View.GONE);

                boolean anyLink = bindLink(card.findViewById(R.id.tvSourceWebsite), source.getWebsiteUrl(),
                        R.drawable.ic_ai_external, false);
                anyLink |= bindLink(card.findViewById(R.id.tvSourcePhoto), source.getPictureUrl(),
                        R.drawable.ic_ai_image, true);
                anyLink |= bindLink(card.findViewById(R.id.tvSourceMaps), source.getGoogleMapsUrl(),
                        R.drawable.ic_ai_external, false);
                card.findViewById(R.id.layoutSourceLinks).setVisibility(anyLink ? View.VISIBLE : View.GONE);

                layoutSourceCards.addView(card);
                shown++;
            }
            layoutSources.setVisibility(shown > 0 ? View.VISIBLE : View.GONE);
            return shown > 0;
        }

        private static boolean bindLink(TextView view, @Nullable String url, @DrawableRes int icon,
                                        boolean iconBefore) {
            if (url == null) {
                view.setVisibility(View.GONE);
                view.setOnClickListener(null);
                return false;
            }
            view.setVisibility(View.VISIBLE);
            setLinkIcon(view, icon, iconBefore);
            view.setOnClickListener(v -> openUrl(v.getContext(), url));
            return true;
        }

        /** Follow-up topics of the newest answer, inside the bubble under a thin line. */
        private boolean bindChips(@Nullable List<String> chips, OnQueryClickListener listener,
                                  boolean refreshing) {
            layoutBubbleChips.removeAllViews();
            if (chips == null || chips.isEmpty()) {
                layoutBubbleSuggestions.setVisibility(View.GONE);
                btnBubbleRefresh.setOnClickListener(null);
                applyRefreshState(layoutBubbleSuggestions, false);
                return false;
            }
            LayoutInflater inflater = LayoutInflater.from(itemView.getContext());
            for (String query : chips) {
                View chip = inflater.inflate(R.layout.item_chat_query_chip_inline, layoutBubbleChips, false);
                String title = cleanTopic(query);
                ((TextView) chip.findViewById(R.id.tvQueryChip)).setText(title);
                ((ImageView) chip.findViewById(R.id.ivQueryChipIcon)).setImageResource(topicIcon(title));
                chip.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onQueryClicked(query);
                    }
                });
                layoutBubbleChips.addView(chip);
            }
            btnBubbleRefresh.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (listener != null && pos != RecyclerView.NO_POSITION) {
                    // The chips belong to the chip row right after this answer.
                    listener.onRefreshRequested(pos + 1);
                }
            });
            applyRefreshState(layoutBubbleSuggestions, refreshing);
            setChipsEnabled(layoutBubbleChips, !refreshing);
            layoutBubbleSuggestions.setVisibility(View.VISIBLE);
            return true;
        }

        private void applyFeedbackTint() {
            Context context = itemView.getContext();
            int idle = ContextCompat.getColor(context, R.color.aichat_text_hint);
            btnThumbsUp.setColorFilter(feedback == 1 ? ContextCompat.getColor(context, R.color.aichat_link) : idle);
            btnThumbsDown.setColorFilter(feedback == -1 ? ContextCompat.getColor(context, R.color.aichat_dislike) : idle);
        }

        /** Web dotPulse: each dot fades/grows in turn (1.4s loop, staggered by 0.16s). */
        private void startThinking() {
            if (!thinkingAnimators.isEmpty()) {
                return;
            }
            for (int i = 0; i < thinkingDots.length; i++) {
                ObjectAnimator pulse = ObjectAnimator.ofPropertyValuesHolder(thinkingDots[i],
                        PropertyValuesHolder.ofFloat(View.ALPHA, 0.3f, 1f, 0.3f, 0.3f),
                        PropertyValuesHolder.ofFloat(View.SCALE_X, 0.8f, 1.1f, 0.8f, 0.8f),
                        PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.8f, 1.1f, 0.8f, 0.8f));
                pulse.setDuration(1400);
                pulse.setInterpolator(new AccelerateDecelerateInterpolator());
                pulse.setRepeatCount(ValueAnimator.INFINITE);
                pulse.start();
                pulse.setCurrentPlayTime(1400 - (thinkingDots.length - 1 - i) * 160L);
                thinkingAnimators.add(pulse);
            }
        }

        void stopThinking() {
            for (ObjectAnimator animator : thinkingAnimators) {
                animator.cancel();
            }
            thinkingAnimators.clear();
            for (View dot : thinkingDots) {
                dot.setAlpha(1f);
                dot.setScaleX(1f);
                dot.setScaleY(1f);
            }
        }

        void resumeThinkingIfShown() {
            if (layoutThinking.getVisibility() == View.VISIBLE) {
                startThinking();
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
            rvSuggestedQueries.setLayoutManager(new LinearLayoutManager(itemView.getContext()));
        }

        /** Hidden rows take no space: older answers lose their chips, as on the web. */
        void setShown(boolean shown) {
            ViewGroup.LayoutParams params = itemView.getLayoutParams();
            int height = shown ? ViewGroup.LayoutParams.WRAP_CONTENT : 0;
            if (params != null && params.height != height) {
                params.height = height;
                itemView.setLayoutParams(params);
            }
            itemView.setVisibility(shown ? View.VISIBLE : View.GONE);
        }

        void bind(ChatMessage item, OnQueryClickListener listener, boolean refreshing) {
            QueryChipAdapter chipAdapter = new QueryChipAdapter(item.getSuggestedQueries(), listener, true);
            chipAdapter.setChipsEnabled(!refreshing);
            rvSuggestedQueries.setAdapter(chipAdapter);
            rvSuggestedQueries.setAlpha(refreshing ? 0.5f : 1f);
            applyRefreshState(itemView, refreshing);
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
        /** True for follow-up topics in a reply (slate card, navy icon), false for the welcome grid. */
        private final boolean inline;
        private boolean chipsEnabled = true;

        public QueryChipAdapter(List<String> queries, OnQueryClickListener listener) {
            this(queries, listener, false);
        }

        public QueryChipAdapter(List<String> queries, OnQueryClickListener listener, boolean inline) {
            this.queries = queries;
            this.listener = listener;
            this.inline = inline;
        }

        @NonNull
        @Override
        public ChipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(
                    inline ? R.layout.item_chat_query_chip_inline : R.layout.item_chat_query_chip,
                    parent, false);
            return new ChipViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ChipViewHolder holder, int position) {
            String query = queries.get(position);
            String title = cleanTopic(query);
            holder.tvQueryChip.setText(title);
            holder.ivQueryChipIcon.setImageResource(topicIcon(title));
            holder.itemView.setEnabled(chipsEnabled);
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

        void setChipsEnabled(boolean enabled) {
            chipsEnabled = enabled;
        }

        public static class ChipViewHolder extends RecyclerView.ViewHolder {
            final TextView tvQueryChip;
            final ImageView ivQueryChipIcon;

            ChipViewHolder(@NonNull View itemView) {
                super(itemView);
                tvQueryChip = itemView.findViewById(R.id.tvQueryChip);
                ivQueryChipIcon = itemView.findViewById(R.id.ivQueryChipIcon);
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
            // Tool cards may have no pill or no detail lines.
            boolean hasPill = item.getDuration() != null && !item.getDuration().isEmpty();
            tvDurationBadge.setVisibility(hasPill ? View.VISIBLE : View.GONE);
            tvCardBody.setText(item.getMessage());
            boolean hasBody = item.getMessage() != null && !item.getMessage().isEmpty();
            tvCardBody.setVisibility(hasBody ? View.VISIBLE : View.GONE);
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
