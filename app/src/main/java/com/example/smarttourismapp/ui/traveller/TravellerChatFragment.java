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
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.ui.adapters.ChatMessageAdapter;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TravellerChatFragment extends Fragment {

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
            public void onRefreshRequested() {
                Collections.shuffle(quickSuggestions);
                updateSuggestedQueriesInFeed();
                fetchAiSuggestions();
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
        });
        rvChatMessages.setAdapter(adapter);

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
                fetchAiSuggestions();
            });
        }

        if (messages.isEmpty()) {
            loadInitialConversation();
        } else {
            updateEmptyStateVisibility();
        }
        fetchAiSuggestions();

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
        mainHandler.removeCallbacksAndMessages(null);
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
        mainHandler.removeCallbacksAndMessages(null);
        aiSessionId = null;
        editingUserMsgIndex = -1;
        messages.clear();
        adapter.notifyDataSetChanged();
        updateEmptyStateVisibility();
        fetchAiSuggestions();
        ActionMessage.showInfo(this, "Conversation reset");
    }

    private void updateSuggestedQueriesInFeed() {
        if (emptySuggestedAdapter != null) {
            emptySuggestedAdapter.notifyDataSetChanged();
        }
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getType() == ChatMessage.TYPE_SUGGESTED_QUERIES) {
                messages.set(i, ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
                adapter.notifyItemChanged(i);
                break;
            }
        }
    }

    private void fetchAiSuggestions() {
        ApiClient.getAiApiService().getAiSuggestions().enqueue(new Callback<AiSuggestionsResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<AiSuggestionsResponse> call,
                    @NonNull Response<AiSuggestionsResponse> response
            ) {
                if (!isAdded() || !response.isSuccessful() || response.body() == null) {
                    return;
                }
                List<String> apiSuggestions = response.body().getSuggestions();
                if (apiSuggestions != null && !apiSuggestions.isEmpty()) {
                    quickSuggestions.clear();
                    quickSuggestions.addAll(apiSuggestions);
                    updateSuggestedQueriesInFeed();
                }
            }

            @Override
            public void onFailure(@NonNull Call<AiSuggestionsResponse> call, @NonNull Throwable t) {
                // Keep default suggestions when offline
            }
        });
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

        messages.set(position, ChatMessage.aiText("Thinking...", getString(R.string.chat_just_now)));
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
                messages.set(aiTargetIndex, ChatMessage.aiText("Thinking...", getString(R.string.chat_just_now)));
                adapter.notifyItemChanged(aiTargetIndex);
                sendAiChatApi(userText, aiTargetIndex);
            } else {
                ChatMessage typingMsg = ChatMessage.aiText("Thinking...", getString(R.string.chat_just_now));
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

        ChatMessage typingMsg = ChatMessage.aiText("Thinking...", getString(R.string.chat_just_now));
        messages.add(typingMsg);
        int typingPos = messages.size() - 1;
        adapter.notifyItemInserted(typingPos);
        rvChatMessages.smoothScrollToPosition(typingPos);

        sendAiChatApi(userText, typingPos);
    }

    private void sendAiChatApi(String userText, int targetAiIndex) {
        ApiClient.getAiApiService()
                .sendAiChat(new AiChatRequest(userText, aiSessionId))
                .enqueue(new Callback<ApiResponse<AiChatResponseData>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<AiChatResponseData>> call,
                            @NonNull Response<ApiResponse<AiChatResponseData>> response
                    ) {
                        if (!isAdded()) {
                            return;
                        }
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isSuccess()
                                && response.body().getData() != null) {
                            AiChatResponseData data = response.body().getData();
                            if (data.getSessionId() != null) {
                                aiSessionId = data.getSessionId();
                            }
                            String replyText = data.getBestReplyText();
                            if (!replyText.isEmpty()) {
                                updateAiMessageAtIndex(targetAiIndex, ChatMessage.aiText(replyText, getCurrentTime()));
                                return;
                            }
                        }
                        String errorMsg = getString(R.string.chat_error_general);
                        updateAiMessageAtIndex(targetAiIndex, ChatMessage.aiText(errorMsg, getCurrentTime()));
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiResponse<AiChatResponseData>> call,
                            @NonNull Throwable t
                    ) {
                        if (!isAdded()) {
                            return;
                        }
                        String errorMsg = getString(R.string.chat_error_network);
                        updateAiMessageAtIndex(targetAiIndex, ChatMessage.aiText(errorMsg, getCurrentTime()));
                    }
                });
    }

    private void updateAiMessageAtIndex(int targetIndex, ChatMessage replacement) {
        if (targetIndex >= 0 && targetIndex < messages.size()) {
            messages.set(targetIndex, replacement);
            adapter.notifyItemChanged(targetIndex);
            rvChatMessages.smoothScrollToPosition(targetIndex);
        } else {
            messages.add(replacement);
            int pos = messages.size() - 1;
            adapter.notifyItemInserted(pos);
            rvChatMessages.smoothScrollToPosition(pos);
        }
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
