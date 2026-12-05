package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.AiItineraryData;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.repository.AiChatRepository;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.ui.adapters.ChatMessageAdapter;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.LocaleHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TravellerChatFragment extends Fragment {

    /** Placeholder bubble shown while a request is in flight or queued for a retry. */
    private static final String THINKING_PLACEHOLDER = "Thinking...";

    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<String> quickSuggestions = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ChatMessageAdapter adapter;
    private ChatMessageAdapter.QueryChipAdapter emptySuggestedAdapter;
    private RecyclerView rvChatMessages;
    private View layoutEmptyState;
    private EditText etMessage;
    private String aiSessionId = null;
    private int editingUserMsgIndex = -1;
    private String lastUserMessage;
    private String lastAnswer;

    @Nullable
    private AiChatRepository.Request activeChatRequest;

    @Nullable
    private AiChatRepository.Request activeSuggestionsRequest;

    public TravellerChatFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Gives the repository the app context it needs to resolve the active language.
        AiChatRepository.init(requireContext());

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        View btnReset = view.findViewById(R.id.btnReset);
        ImageButton btnAttach = view.findViewById(R.id.btnAttach);
        ImageButton btnSend = view.findViewById(R.id.btnSend);
        etMessage = view.findViewById(R.id.etMessage);
        rvChatMessages = view.findViewById(R.id.rvChatMessages);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        RecyclerView rvEmptySuggestedTopics = view.findViewById(R.id.rvEmptySuggestedTopics);
        View btnRefreshEmptySuggestions = view.findViewById(R.id.btnRefreshEmptySuggestions);

        if (quickSuggestions.isEmpty()) {
            String[] defaultSuggestions = getResources().getStringArray(R.array.chat_default_suggestions);
            quickSuggestions.addAll(Arrays.asList(defaultSuggestions));
        }

        rvChatMessages.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ChatMessageAdapter(messages, new ChatMessageAdapter.OnQueryClickListener() {
            @Override
            public void onQueryClicked(String query) {
                handleSuggestedQueryClick(query);
            }

            @Override
            public void onRefreshRequested(int position) {
                refreshSuggestionsAt(position);
            }

            @Override
            public void onEditUserMessage(int position, String message) {
                editingUserMsgIndex = position;
                etMessage.setText(message);
                etMessage.setSelection(message.length());
                etMessage.requestFocus();
                KeyboardUtils.showKeyboard(etMessage);
                ActionMessage.showInfo(TravellerChatFragment.this, "Editing message...");
            }

            @Override
            public void onRegenerateRequested(int position, String message) {
                handleRegenerateAtPosition(position);
            }

            @Override
            public void onPlaceSuggestionClicked(AiPlaceSuggestion place) {
                handlePlaceCardClick(place);
            }
        });
        rvChatMessages.setAdapter(adapter);
        // A request cancelled by leaving the screen must not leave a stuck placeholder behind.
        resolveAbandonedPlaceholders();

        if (rvEmptySuggestedTopics != null) {
            rvEmptySuggestedTopics.setLayoutManager(new GridLayoutManager(requireContext(), 2));
            emptySuggestedAdapter = new ChatMessageAdapter.QueryChipAdapter(
                    quickSuggestions,
                    this::handleSuggestedQueryClick
            );
            rvEmptySuggestedTopics.setAdapter(emptySuggestedAdapter);
        }

        if (btnRefreshEmptySuggestions != null) {
            btnRefreshEmptySuggestions.setOnClickListener(v -> {
                Collections.shuffle(quickSuggestions);
                if (emptySuggestedAdapter != null) {
                    emptySuggestedAdapter.notifyDataSetChanged();
                }
                fetchAiSuggestions(true);
            });
        }

        if (messages.isEmpty()) {
            loadInitialConversation();
        } else {
            updateEmptyStateVisibility();
        }
        fetchAiSuggestions(false);

        ViewCompat.setWindowInsetsAnimationCallback(
                rvChatMessages,
                new WindowInsetsAnimationCompat.Callback(
                        WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE
                ) {
                    @NonNull
                    @Override
                    public WindowInsetsCompat onProgress(
                            @NonNull WindowInsetsCompat insets,
                            @NonNull List<WindowInsetsAnimationCompat> runningAnimations
                    ) {
                        return insets;
                    }

                    @Override
                    public void onEnd(@NonNull WindowInsetsAnimationCompat animation) {
                        super.onEnd(animation);
                        if (!messages.isEmpty()) {
                            rvChatMessages.scrollToPosition(messages.size() - 1);
                        }
                    }
                }
        );

        btnBack.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
        });

        btnReset.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            resetConversation();
        });

        btnAttach.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            showQuickPromptsMenu(v);
        });

        btnSend.setOnClickListener(v -> submitTypedMessage());

        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitTypedMessage();
                return true;
            }
            return false;
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Detach the in-flight AI calls from a view that is about to disappear; the repository
        // stops retrying and drops the callback instead of delivering into a dead fragment.
        cancelActiveRequests();
        mainHandler.removeCallbacksAndMessages(null);
    }

    private void cancelActiveRequests() {
        if (activeChatRequest != null) {
            activeChatRequest.cancel();
            activeChatRequest = null;
        }
        if (activeSuggestionsRequest != null) {
            activeSuggestionsRequest.cancel();
            activeSuggestionsRequest = null;
        }
    }

    /**
     * Replaces any placeholder left by a request that was cancelled while the chat screen was
     * closed, so the conversation never keeps an eternal "Thinking..." bubble.
     */
    private void resolveAbandonedPlaceholders() {
        if (activeChatRequest != null) {
            return;
        }
        String notice = getString(R.string.chat_error_general)
                + "\n\n" + getString(R.string.chat_retry_hint);
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage message = messages.get(i);
            if (message.getType() == ChatMessage.TYPE_AI_TEXT
                    && THINKING_PLACEHOLDER.equals(message.getMessage())) {
                messages.set(i, ChatMessage.aiText(notice, message.getTimestamp()));
                adapter.notifyItemChanged(i);
            }
        }
    }

    private void updateEmptyStateVisibility() {
        if (messages.isEmpty()) {
            if (layoutEmptyState != null) {
                layoutEmptyState.setVisibility(View.VISIBLE);
            }
            if (rvChatMessages != null) {
                rvChatMessages.setVisibility(View.GONE);
            }
        } else {
            if (layoutEmptyState != null) {
                layoutEmptyState.setVisibility(View.GONE);
            }
            if (rvChatMessages != null) {
                rvChatMessages.setVisibility(View.VISIBLE);
            }
        }
    }

    private void loadInitialConversation() {
        messages.clear();
        editingUserMsgIndex = -1;
        adapter.notifyDataSetChanged();
        updateEmptyStateVisibility();
    }

    private void resetConversation() {
        cancelActiveRequests();
        mainHandler.removeCallbacksAndMessages(null);
        aiSessionId = null;
        lastUserMessage = null;
        lastAnswer = null;
        editingUserMsgIndex = -1;
        messages.clear();
        adapter.notifyDataSetChanged();
        updateEmptyStateVisibility();
        fetchAiSuggestions(false);
        ActionMessage.showInfo(this, "Conversation reset");
    }

    private void updateSuggestedQueriesInFeed() {
        if (emptySuggestedAdapter != null) {
            emptySuggestedAdapter.notifyDataSetChanged();
        }
        // Only the newest chip row is refreshed: earlier answers keep their own follow-up chips.
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getType() == ChatMessage.TYPE_SUGGESTED_QUERIES) {
                messages.set(i, ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
                adapter.notifyItemChanged(i);
                return;
            }
        }
    }

    /**
     * Loads follow-up chips from {@code POST api/chat/suggestions}. Failures are silent by design:
     * the default questions from {@code chat_default_suggestions} stay visible.
     */
    private void fetchAiSuggestions(boolean forceRefresh) {
        if (activeSuggestionsRequest != null) {
            activeSuggestionsRequest.cancel();
        }
        activeSuggestionsRequest = AiChatRepository.getInstance().fetchSuggestions(
                lastUserMessage,
                lastAnswer,
                aiSessionId,
                forceRefresh,
                new ArrayList<>(quickSuggestions),
                suggestions -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (suggestions.isEmpty()) {
                        if (forceRefresh) {
                            // Backend unreachable: still give the tap some visible feedback.
                            Collections.shuffle(quickSuggestions);
                            updateSuggestedQueriesInFeed();
                        }
                        return;
                    }
                    quickSuggestions.clear();
                    quickSuggestions.addAll(suggestions);
                    updateSuggestedQueriesInFeed();
                });
    }

    /**
     * Refresh tapped on a chip row: asks the backend for a different set, excludes the chips that
     * are already visible in that exact row and replaces them in place.
     */
    private void refreshSuggestionsAt(int position) {
        if (position < 0 || position >= messages.size()) {
            return;
        }
        ChatMessage row = messages.get(position);
        if (row.getType() != ChatMessage.TYPE_SUGGESTED_QUERIES) {
            return;
        }
        List<String> currentChips = new ArrayList<>(row.getSuggestedQueries());
        if (activeSuggestionsRequest != null) {
            activeSuggestionsRequest.cancel();
        }
        activeSuggestionsRequest = AiChatRepository.getInstance().fetchSuggestions(
                lastUserMessage,
                lastAnswer,
                aiSessionId,
                true,
                currentChips,
                suggestions -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (suggestions.isEmpty()) {
                        // Never leave the tap without feedback.
                        ActionMessage.showInfo(TravellerChatFragment.this,
                                getString(R.string.chat_suggestions_refresh_failed));
                        return;
                    }
                    if (position >= messages.size()
                            || messages.get(position).getType() != ChatMessage.TYPE_SUGGESTED_QUERIES) {
                        return;
                    }
                    messages.set(position,
                            ChatMessage.suggestedQueries(new ArrayList<>(suggestions)));
                    adapter.notifyItemChanged(position);
                });
    }

    private void handlePlaceCardClick(AiPlaceSuggestion place) {
        if (place == null) {
            return;
        }
        // Use the same localized name the user just tapped.
        String name = place.getDisplayName(LocaleHelper.isKhmer(requireContext()));
        if (name == null) {
            return;
        }
        KeyboardUtils.hideKeyboard(etMessage);
        sendUserMessage(getString(R.string.chat_card_ask_about, name));
    }

    private void handleSuggestedQueryClick(String query) {
        String cleanQuery = query.replaceFirst("^[^\\p{L}\\p{N}]+", "").trim();
        sendUserMessage(cleanQuery.isEmpty() ? query : cleanQuery);
    }

    private void submitTypedMessage() {
        String text = etMessage.getText() == null ? "" : etMessage.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        etMessage.setText("");
        sendUserMessage(text);
    }

    private void handleRegenerateAtPosition(int position) {
        if (position < 0 || position >= messages.size()) {
            return;
        }
        String userQuery = null;
        for (int i = position - 1; i >= 0; i--) {
            if (messages.get(i).getType() == ChatMessage.TYPE_USER_TEXT) {
                userQuery = messages.get(i).getMessage();
                break;
            }
        }
        if (userQuery == null || userQuery.isEmpty()) {
            return;
        }

        messages.set(position, ChatMessage.aiText(THINKING_PLACEHOLDER, getString(R.string.chat_just_now)));
        adapter.notifyItemChanged(position);
        sendAiChatApi(userQuery, position);
    }

    private void sendUserMessage(String userText) {
        String now = getCurrentTime();

        if (editingUserMsgIndex >= 0 && editingUserMsgIndex < messages.size()) {
            // In-place editing of an existing user message
            int userPos = editingUserMsgIndex;
            messages.set(userPos, ChatMessage.userText(userText, now));
            adapter.notifyItemChanged(userPos);
            editingUserMsgIndex = -1;

            int aiTargetIndex = userPos + 1;
            if (aiTargetIndex < messages.size() &&
                    (messages.get(aiTargetIndex).getType() == ChatMessage.TYPE_AI_TEXT ||
                     messages.get(aiTargetIndex).getType() == ChatMessage.TYPE_AI_ITINERARY)) {
                messages.set(aiTargetIndex, ChatMessage.aiText(THINKING_PLACEHOLDER, getString(R.string.chat_just_now)));
                adapter.notifyItemChanged(aiTargetIndex);
                sendAiChatApi(userText, aiTargetIndex);
            } else {
                ChatMessage typingMsg = ChatMessage.aiText(THINKING_PLACEHOLDER, getString(R.string.chat_just_now));
                messages.add(userPos + 1, typingMsg);
                adapter.notifyItemInserted(userPos + 1);
                sendAiChatApi(userText, userPos + 1);
            }
            return;
        }

        // New message submission
        messages.add(ChatMessage.userText(userText, now));
        updateEmptyStateVisibility();
        int userPos = messages.size() - 1;
        adapter.notifyItemInserted(userPos);

        ChatMessage typingMsg = ChatMessage.aiText(THINKING_PLACEHOLDER, getString(R.string.chat_just_now));
        messages.add(typingMsg);
        int typingPos = messages.size() - 1;
        adapter.notifyItemInserted(typingPos);
        rvChatMessages.smoothScrollToPosition(typingPos);

        sendAiChatApi(userText, typingPos);
    }

    private void sendAiChatApi(String userText, int targetAiIndex) {
        if (activeChatRequest != null) {
            activeChatRequest.cancel();
        }
        lastUserMessage = userText;
        // AiChatRepository retries timeouts/5xx twice with backoff and drops a rejected session.
        activeChatRequest = AiChatRepository.getInstance().sendMessage(
                userText,
                aiSessionId,
                reply -> renderAiReply(targetAiIndex, reply)
        );
    }

    /**
     * Renders a structured reply: answer bubble, itinerary card, destination card row and follow-up
     * chips. A reply that only carries an itinerary or place cards is still shown - only a reply
     * with no usable content at all falls back to the error bubble.
     */
    private void renderAiReply(int targetIndex, @NonNull AiChatRepository.AiReply reply) {
        if (!isAdded() || getView() == null) {
            return;
        }
        String timestamp = getCurrentTime();
        if (!reply.isSuccess()) {
            int errorRes = reply.isNetworkError()
                    ? R.string.chat_error_network
                    : R.string.chat_error_general;
            updateAiMessageAtIndex(targetIndex, ChatMessage.aiText(
                    getString(errorRes) + "\n\n" + getString(R.string.chat_retry_hint),
                    timestamp));
            return;
        }

        if (reply.getSessionId() != null) {
            aiSessionId = reply.getSessionId();
        }

        String answer = reply.getAnswer() != null ? reply.getAnswer().trim() : "";
        AiItineraryData itinerary = reply.getItinerary();
        boolean hasItinerary = itinerary != null && !itinerary.buildBody().isEmpty();
        List<AiPlaceSuggestion> places = reply.getPlaces();
        List<String> chips = reply.getSuggestions();

        if (answer.isEmpty() && !hasItinerary && places.isEmpty()) {
            updateAiMessageAtIndex(targetIndex,
                    ChatMessage.aiText(getString(R.string.chat_error_general), timestamp));
            return;
        }
        lastAnswer = answer;

        ChatMessage primary;
        if (!answer.isEmpty()) {
            primary = ChatMessage.aiText(answer, timestamp);
        } else if (hasItinerary) {
            primary = buildItineraryMessage(itinerary, timestamp);
        } else {
            // Only destination cards came back: the card row itself replaces the placeholder.
            primary = ChatMessage.aiPlaces(new ArrayList<>(places));
        }
        int primaryIndex = setMessageAt(targetIndex, primary);

        List<ChatMessage> extras = new ArrayList<>();
        if (!answer.isEmpty() && hasItinerary) {
            extras.add(buildItineraryMessage(itinerary, timestamp));
        }
        if (!places.isEmpty() && primary.getType() != ChatMessage.TYPE_AI_PLACES) {
            extras.add(ChatMessage.aiPlaces(new ArrayList<>(places)));
        }
        if (!chips.isEmpty()) {
            extras.add(ChatMessage.suggestedQueries(new ArrayList<>(chips)));
        }
        insertReplyExtras(primaryIndex + 1, extras);

        if (!extras.isEmpty()) {
            rvChatMessages.smoothScrollToPosition(primaryIndex + extras.size());
        }
    }

    private ChatMessage buildItineraryMessage(@NonNull AiItineraryData itinerary, String timestamp) {
        return ChatMessage.aiItinerary(
                itinerary.getBadge(),
                itinerary.getDisplayTitle(),
                itinerary.getDurationLabel(),
                itinerary.buildBody(),
                timestamp
        );
    }

    /**
     * Drops the cards left behind by a previous answer (regenerate/edit) and inserts the new ones
     * directly under the answer bubble, notifying the adapter index by index.
     */
    private void insertReplyExtras(int insertAt, @NonNull List<ChatMessage> extras) {
        while (insertAt < messages.size() && isReplyExtra(messages.get(insertAt))) {
            messages.remove(insertAt);
            adapter.notifyItemRemoved(insertAt);
        }
        for (int i = 0; i < extras.size(); i++) {
            messages.add(insertAt + i, extras.get(i));
            adapter.notifyItemInserted(insertAt + i);
        }
    }

    private static boolean isReplyExtra(ChatMessage message) {
        int type = message.getType();
        return type == ChatMessage.TYPE_AI_ITINERARY
                || type == ChatMessage.TYPE_AI_PLACES
                || type == ChatMessage.TYPE_SUGGESTED_QUERIES;
    }

    private int setMessageAt(int index, ChatMessage replacement) {
        if (index >= 0 && index < messages.size()) {
            messages.set(index, replacement);
            adapter.notifyItemChanged(index);
            return index;
        }
        messages.add(replacement);
        int pos = messages.size() - 1;
        adapter.notifyItemInserted(pos);
        return pos;
    }

    private void updateAiMessageAtIndex(int targetIndex, ChatMessage replacement) {
        int index = setMessageAt(targetIndex, replacement);
        rvChatMessages.smoothScrollToPosition(index);
    }

    private void showQuickPromptsMenu(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        for (int i = 0; i < quickSuggestions.size(); i++) {
            String clean = quickSuggestions.get(i).replaceFirst("^[^\\p{L}\\p{N}]+", "").trim();
            menu.getMenu().add(0, i + 1, i, clean.isEmpty() ? quickSuggestions.get(i) : clean);
        }
        menu.setOnMenuItemClickListener(item -> {
            if (item.getTitle() != null) {
                sendUserMessage(item.getTitle().toString());
                return true;
            }
            return false;
        });
        menu.show();
    }

    private String getCurrentTime() {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date());
    }
}
