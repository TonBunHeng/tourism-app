package com.example.smarttourismapp.ui.traveller;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.AiChatHistoryStore;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.response.AiItineraryData;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.repository.AiChatHistoryRepository;
import com.example.smarttourismapp.data.repository.AiChatRepository;
import com.example.smarttourismapp.model.AiChatSession;
import com.example.smarttourismapp.ui.traveller.tools.ChatToolCards;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.adapters.ChatMessageAdapter;
import com.example.smarttourismapp.ui.adapters.ChatSessionAdapter;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Angkor Verse AI chat. Conversations are kept as sessions, like the web chat:
 * every chat is saved on the device ({@link AiChatHistoryStore}), synced with the account's
 * server history when signed in, and listed in a left drawer (New Chat, search, rename, delete).
 */
public class TravellerChatFragment extends Fragment {

    /** Placeholder bubble shown while a request is in flight or queued for a retry. */
    private static final String THINKING_PLACEHOLDER = ChatMessageAdapter.THINKING_PLACEHOLDER;

    /** Number of previous turns sent with each question (same as the web client). */
    private static final int HISTORY_TURNS = 10;

    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<String> quickSuggestions = new ArrayList<>();
    /** The 4 welcome topics on screen, picked from {@code chat_welcome_topic_titles} like the web. */
    private final List<String> welcomeTopics = new ArrayList<>();
    private String[] welcomeTopicTitles = new String[0];
    private String[] welcomeTopicPrompts = new String[0];
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ChatMessageAdapter adapter;
    private ChatMessageAdapter.QueryChipAdapter emptySuggestedAdapter;
    private RecyclerView rvChatMessages;
    private View layoutEmptyState;
    private EditText etMessage;
    /** The composer box; sits in the welcome screen while empty, docked at the bottom after. */
    private View cardComposer;
    private ViewGroup composerSlotCentered;
    private ViewGroup composerSlotBottom;
    private View layoutComposer;
    /** History key of the open conversation (web: currentSessionId). */
    @Nullable
    private String currentSessionId;
    /** session_id sent to the AI backend; starts equal to {@link #currentSessionId}. */
    private String aiSessionId = null;

    private AiChatHistoryRepository historyRepository;
    private AiChatHistoryStore historyStore;
    @Nullable
    private DrawerLayout drawerLayout;
    @Nullable
    private ChatSessionAdapter sessionAdapter;
    @Nullable
    private View layoutSessionsEmpty;
    @Nullable
    private OnBackPressedCallback closeDrawerCallback;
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

    private void loadWelcomeTopics() {
        String language = LocaleHelper.getCurrentLanguageTag(requireContext());
        Configuration config = new Configuration(getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(language));
        Resources resources = requireContext().createConfigurationContext(config).getResources();
        welcomeTopicTitles = resources.getStringArray(R.array.chat_welcome_topic_titles);
        welcomeTopicPrompts = resources.getStringArray(R.array.chat_welcome_topic_prompts);
        quickSuggestions.clear();
        quickSuggestions.addAll(Arrays.asList(resources.getStringArray(R.array.chat_default_suggestions)));
        pickWelcomeTopics();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AiChatRepository.init(requireContext());
        historyRepository = new AiChatHistoryRepository(requireContext());
        historyStore = historyRepository.getStore();

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        View btnHistory = view.findViewById(R.id.btnHistory);
        View btnNewChat = view.findViewById(R.id.btnNewChat);
        ImageButton btnAttach = view.findViewById(R.id.btnAttach);
        ImageButton btnSend = view.findViewById(R.id.btnSend);
        etMessage = view.findViewById(R.id.etMessage);
        rvChatMessages = view.findViewById(R.id.rvChatMessages);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        cardComposer = view.findViewById(R.id.cardComposer);
        composerSlotCentered = view.findViewById(R.id.composerSlotCentered);
        composerSlotBottom = view.findViewById(R.id.composerSlotBottom);
        layoutComposer = view.findViewById(R.id.layoutComposer);
        RecyclerView rvEmptySuggestedTopics = view.findViewById(R.id.rvEmptySuggestedTopics);
        View btnRefreshEmptySuggestions = view.findViewById(R.id.btnRefreshEmptySuggestions);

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
                ActionMessage.showInfo(TravellerChatFragment.this,
                        getString(R.string.chat_editing_message));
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

        // Welcome topics come from a local pool in the current language (web: 4 random picks).
        loadWelcomeTopics();

        if (rvEmptySuggestedTopics != null) {
            // One column, like the web topic grid on phone widths.
            rvEmptySuggestedTopics.setLayoutManager(new LinearLayoutManager(requireContext()));
            emptySuggestedAdapter = new ChatMessageAdapter.QueryChipAdapter(
                    welcomeTopics,
                    this::handleWelcomeTopicClick
            );
            rvEmptySuggestedTopics.setAdapter(emptySuggestedAdapter);
        }

        if (btnRefreshEmptySuggestions != null) {
            View refreshIcon = view.findViewById(R.id.ivRefreshEmptySuggestions);
            btnRefreshEmptySuggestions.setOnClickListener(v -> {
                // Web: instant swap to 4 other topics while the icon turns half a circle.
                pickWelcomeTopics();
                if (emptySuggestedAdapter != null) {
                    emptySuggestedAdapter.notifyDataSetChanged();
                }
                if (refreshIcon != null) {
                    refreshIcon.animate().cancel();
                    refreshIcon.setRotation(0f);
                    refreshIcon.animate().rotation(-180f).setDuration(500).start();
                }
            });
        }

        setupHistoryDrawer(view);

        if (currentSessionId == null) {
            loadInitialConversation();
        } else {
            updateEmptyStateVisibility();
            if (!messages.isEmpty()) {
                rvChatMessages.scrollToPosition(messages.size() - 1);
            }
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

        btnHistory.setOnClickListener(v -> openHistoryDrawer());

        btnNewChat.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            startNewChat(true);
        });

        btnAttach.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            showQuickPromptsMenu(v);
        });

        btnSend.setOnClickListener(v -> submitTypedMessage());
        // Web: the send button is greyed out until there is something to send.
        btnSend.setEnabled(false);
        btnSend.setAlpha(0.3f);
        etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                boolean canSend = s.toString().trim().length() > 0;
                btnSend.setEnabled(canSend);
                btnSend.setAlpha(canSend ? 1f : 0.3f);
            }
        });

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
        // Placeholders are skipped, so this only flushes finished bubbles.
        persistConversation();
        drawerLayout = null;
        sessionAdapter = null;
        layoutSessionsEmpty = null;
        closeDrawerCallback = null;
    }

    private void cancelActiveRequests() {
        if (activeChatRequest != null) {
            activeChatRequest.cancel();
            activeChatRequest = null;
        }
        cancelSuggestionsRequest();
    }

    /** Stops a running suggestions request and the Refresh spinner it may be showing. */
    private void cancelSuggestionsRequest() {
        if (activeSuggestionsRequest != null) {
            activeSuggestionsRequest.cancel();
            activeSuggestionsRequest = null;
        }
        if (adapter != null) {
            adapter.setRefreshingSuggestions(null);
        }
    }

    /** Four random welcome topics, avoiding the ones on screen when the pool allows (web). */
    private void pickWelcomeTopics() {
        List<String> pool = new ArrayList<>(Arrays.asList(welcomeTopicTitles));
        List<String> fresh = new ArrayList<>(pool);
        fresh.removeAll(welcomeTopics);
        List<String> source = fresh.size() >= 4 ? fresh : pool;
        Collections.shuffle(source);
        welcomeTopics.clear();
        welcomeTopics.addAll(source.subList(0, Math.min(4, source.size())));
    }

    /** Welcome topics send their full prompt, as on the web, not the short title. */
    private void handleWelcomeTopicClick(String title) {
        int index = Arrays.asList(welcomeTopicTitles).indexOf(title);
        if (index >= 0 && index < welcomeTopicPrompts.length) {
            KeyboardUtils.hideKeyboard(etMessage);
            sendUserMessage(welcomeTopicPrompts[index]);
            return;
        }
        handleSuggestedQueryClick(title);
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
        boolean empty = messages.isEmpty();
        if (layoutEmptyState != null) {
            layoutEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        if (rvChatMessages != null) {
            rvChatMessages.setVisibility(empty ? View.GONE : View.VISIBLE);
        }
        placeComposer(empty);
    }

    /**
     * Web layout: on the welcome screen the composer sits under the headline; once the chat has
     * messages it is docked at the bottom with the disclaimer under it.
     */
    private void placeComposer(boolean centered) {
        if (cardComposer == null || composerSlotCentered == null || composerSlotBottom == null) {
            return;
        }
        ViewGroup target = centered ? composerSlotCentered : composerSlotBottom;
        if (cardComposer.getParent() != target) {
            boolean hadFocus = etMessage != null && etMessage.hasFocus();
            ViewGroup parent = (ViewGroup) cardComposer.getParent();
            if (parent != null) {
                parent.removeView(cardComposer);
            }
            target.addView(cardComposer);
            if (hadFocus) {
                etMessage.requestFocus();
            }
        }
        if (layoutComposer != null) {
            layoutComposer.setVisibility(centered ? View.GONE : View.VISIBLE);
        }
    }

    /** Reopens the last active conversation (as the web does) or starts a fresh one. */
    private void loadInitialConversation() {
        String lastId = historyStore.getLastActiveSessionId();
        AiChatSession last = historyStore.getSession(lastId);
        if (last != null) {
            showSession(last);
        } else {
            startNewChat(false);
        }
    }

    /**
     * Web "New Chat": the current conversation stays in the history list and an empty one with
     * a new session id is opened.
     */
    private void startNewChat(boolean announce) {
        cancelActiveRequests();
        mainHandler.removeCallbacksAndMessages(null);
        persistConversation();
        currentSessionId = historyStore.newSessionId();
        aiSessionId = currentSessionId;
        historyStore.setLastActiveSessionId(null);
        lastUserMessage = null;
        lastAnswer = null;
        editingUserMsgIndex = -1;
        messages.clear();
        adapter.notifyDataSetChanged();
        updateEmptyStateVisibility();
        if (sessionAdapter != null) {
            sessionAdapter.setSelectedSessionId(currentSessionId);
        }
        if (announce) {
            fetchAiSuggestions(false);
            ActionMessage.showInfo(this, getString(R.string.chat_new_started));
        }
    }

    /** Opens a saved conversation: local copy first, server copy when the phone has none. */
    private void showSession(@NonNull AiChatSession session) {
        cancelActiveRequests();
        mainHandler.removeCallbacksAndMessages(null);
        final String sessionId = session.getSessionId();
        currentSessionId = sessionId;
        aiSessionId = session.getAiSessionId() != null ? session.getAiSessionId() : sessionId;
        historyStore.setLastActiveSessionId(sessionId);
        editingUserMsgIndex = -1;
        lastUserMessage = null;
        lastAnswer = null;
        messages.clear();
        adapter.notifyDataSetChanged();
        if (sessionAdapter != null) {
            sessionAdapter.setSelectedSessionId(sessionId);
        }

        historyRepository.loadMessages(sessionId, loaded -> {
            if (!isAdded() || getView() == null || !sessionId.equals(currentSessionId)) {
                return;
            }
            messages.clear();
            messages.addAll(loaded);
            restoreLastTurn();
            adapter.notifyDataSetChanged();
            updateEmptyStateVisibility();
            if (!messages.isEmpty()) {
                rvChatMessages.scrollToPosition(messages.size() - 1);
            }
        });
        updateEmptyStateVisibility();
    }

    /** Restores the context used for follow-up suggestions after reopening a conversation. */
    private void restoreLastTurn() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage m = messages.get(i);
            if (lastAnswer == null && m.getType() == ChatMessage.TYPE_AI_TEXT) {
                lastAnswer = m.getMessage();
            }
            if (m.getType() == ChatMessage.TYPE_USER_TEXT) {
                lastUserMessage = m.getMessage();
                return;
            }
        }
    }

    /** Saves the open conversation and refreshes the drawer list. */
    private void persistConversation() {
        if (currentSessionId == null || historyStore == null || messages.isEmpty()) {
            return;
        }
        historyStore.saveMessages(currentSessionId, new ArrayList<>(messages), aiSessionId,
                THINKING_PLACEHOLDER);
        if (sessionAdapter != null) {
            sessionAdapter.setSessions(historyStore.getSessions());
            updateSessionsEmptyState();
        }
    }

    // ------------------------------------------------------------------ history drawer

    private void setupHistoryDrawer(@NonNull View root) {
        drawerLayout = root.findViewById(R.id.drawerChat);
        layoutSessionsEmpty = root.findViewById(R.id.layoutSessionsEmpty);
        RecyclerView rvSessions = root.findViewById(R.id.rvChatSessions);
        EditText etSearch = root.findViewById(R.id.etSearchSessions);
        View btnClearSearch = root.findViewById(R.id.btnClearSessionSearch);
        View btnDrawerNewChat = root.findViewById(R.id.btnDrawerNewChat);

        sessionAdapter = new ChatSessionAdapter(new ChatSessionAdapter.Listener() {
            @Override
            public void onSessionClicked(@NonNull AiChatSession session) {
                closeHistoryDrawer();
                if (!session.getSessionId().equals(currentSessionId)) {
                    persistConversation();
                    showSession(session);
                }
            }

            @Override
            public void onSessionMenu(@NonNull View anchor, @NonNull AiChatSession session) {
                showSessionMenu(anchor, session);
            }
        });
        sessionAdapter.setSelectedSessionId(currentSessionId);
        rvSessions.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvSessions.setAdapter(sessionAdapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (sessionAdapter != null) {
                    sessionAdapter.setQuery(s.toString());
                    updateSessionsEmptyState();
                }
            }
        });
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));

        btnDrawerNewChat.setOnClickListener(v -> {
            closeHistoryDrawer();
            startNewChat(true);
        });

        closeDrawerCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                closeHistoryDrawer();
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), closeDrawerCallback);

        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                if (closeDrawerCallback != null) {
                    closeDrawerCallback.setEnabled(true);
                }
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                if (closeDrawerCallback != null) {
                    closeDrawerCallback.setEnabled(false);
                }
                KeyboardUtils.hideKeyboard(etSearch);
            }

            @Override
            public void onDrawerStateChanged(int newState) {
                if (newState == DrawerLayout.STATE_DRAGGING) {
                    // Swiped open from the edge: make sure the list is fresh.
                    refreshSessions();
                    bindDrawerAccount(root);
                }
            }
        });

        bindDrawerAccount(root);
        refreshSessions();
    }

    private void openHistoryDrawer() {
        if (drawerLayout == null || getView() == null) {
            return;
        }
        KeyboardUtils.hideKeyboard(etMessage);
        persistConversation();
        refreshSessions();
        bindDrawerAccount(getView());
        drawerLayout.openDrawer(GravityCompat.START);
    }

    private void closeHistoryDrawer() {
        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
    }

    /** Local list right away, then the merged server list for signed-in users. */
    private void refreshSessions() {
        historyRepository.loadSessions(sessions -> {
            if (sessionAdapter == null || !isAdded()) {
                return;
            }
            sessionAdapter.setSessions(sessions);
            sessionAdapter.setSelectedSessionId(currentSessionId);
            updateSessionsEmptyState();
        });
    }

    private void updateSessionsEmptyState() {
        if (layoutSessionsEmpty != null && sessionAdapter != null) {
            layoutSessionsEmpty.setVisibility(sessionAdapter.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    /** Footer of the drawer: avatar/initial, name and account type, like the web sidebar. */
    private void bindDrawerAccount(@NonNull View root) {
        TextView tvInitial = root.findViewById(R.id.tvDrawerAvatarInitial);
        ImageView ivAvatar = root.findViewById(R.id.ivDrawerAvatar);
        TextView tvName = root.findViewById(R.id.tvDrawerUserName);
        TextView tvType = root.findViewById(R.id.tvDrawerAccountType);

        SessionManager session = SessionManager.getInstance(requireContext());
        User user = session.isLoggedIn() ? session.getUser() : null;
        String name = user != null && user.getName() != null && !user.getName().trim().isEmpty()
                ? user.getName().trim()
                : getString(R.string.chat_guest_name);
        tvName.setText(name);
        tvInitial.setText(name.substring(0, 1).toUpperCase(Locale.getDefault()));
        if (user == null) {
            tvType.setText(R.string.chat_account_guest);
        } else {
            tvType.setText(R.string.chat_account_tourist);
        }

        String avatarUrl = user != null ? ApiClient.resolveMediaUrl(user.getAvatar()) : null;
        if (avatarUrl != null) {
            ivAvatar.setVisibility(View.VISIBLE);
            Glide.with(this).load(avatarUrl).circleCrop().into(ivAvatar);
        } else {
            ivAvatar.setVisibility(View.GONE);
        }
    }

    private void showSessionMenu(@NonNull View anchor, @NonNull AiChatSession session) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 1, 0, R.string.chat_rename);
        menu.getMenu().add(0, 2, 1, R.string.chat_delete);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                showRenameDialog(session);
            } else if (item.getItemId() == 2) {
                confirmDeleteSession(session);
            }
            return true;
        });
        menu.show();
    }

    private void showRenameDialog(@NonNull AiChatSession session) {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(true);
        input.setText(session.getTitle());
        input.setSelectAllOnFocus(true);
        FrameLayout container = new FrameLayout(requireContext());
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.chat_rename_title)
                .setView(container)
                .setNegativeButton(R.string.chat_dialog_cancel, null)
                .setPositiveButton(R.string.chat_dialog_save, (dialog, which) -> {
                    String title = input.getText() == null ? "" : input.getText().toString().trim();
                    if (title.isEmpty()) {
                        return;
                    }
                    historyRepository.renameSession(session.getSessionId(), title);
                    refreshSessions();
                })
                .show();
        input.requestFocus();
    }

    private void confirmDeleteSession(@NonNull AiChatSession session) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.chat_delete_confirm)
                .setMessage(session.getTitle())
                .setNegativeButton(R.string.chat_dialog_cancel, null)
                .setPositiveButton(R.string.chat_delete, (dialog, which) -> {
                    boolean wasOpen = session.getSessionId().equals(currentSessionId);
                    if (wasOpen) {
                        // Nothing may write the deleted chat back to storage.
                        cancelActiveRequests();
                        messages.clear();
                    }
                    historyRepository.deleteSession(session.getSessionId());
                    if (wasOpen) {
                        startNewChat(false);
                        fetchAiSuggestions(false);
                    }
                    refreshSessions();
                    ActionMessage.showInfo(this, getString(R.string.chat_deleted));
                })
                .show();
    }

    private void updateSuggestedQueriesInFeed() {
        if (emptySuggestedAdapter != null) {
            emptySuggestedAdapter.notifyDataSetChanged();
        }
        // Only the newest chip row is refreshed: earlier answers keep their own follow-up chips.
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getType() == ChatMessage.TYPE_SUGGESTED_QUERIES) {
                messages.set(i, ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
                adapter.notifySuggestionsChanged(i);
                return;
            }
        }
    }

    /**
     * Loads follow-up chips from {@code POST api/chat/suggestions}. Failures are silent by design:
     * the default questions from {@code chat_default_suggestions} stay visible.
     */
    private void fetchAiSuggestions(boolean forceRefresh) {
        cancelSuggestionsRequest();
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
        cancelSuggestionsRequest();
        // Web: the icon spins, the label reads "Refreshing..." and the chips fade until new ones arrive.
        adapter.setRefreshingSuggestions(row);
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
                    activeSuggestionsRequest = null;
                    adapter.setRefreshingSuggestions(null);
                    if (suggestions.isEmpty()) {
                        // Never leave the tap without feedback.
                        ActionMessage.showInfo(TravellerChatFragment.this,
                                getString(R.string.chat_suggestions_refresh_failed));
                        return;
                    }
                    // Rows may have moved while loading: find the refreshed row again.
                    int rowIndex = -1;
                    for (int i = 0; i < messages.size(); i++) {
                        if (messages.get(i) == row) {
                            rowIndex = i;
                            break;
                        }
                    }
                    if (rowIndex < 0) {
                        return;
                    }
                    messages.set(rowIndex,
                            ChatMessage.suggestedQueries(new ArrayList<>(suggestions)));
                    adapter.notifySuggestionsChanged(rowIndex);
                    persistConversation();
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
        adapter.refreshSuggestionVisibility();
        rvChatMessages.smoothScrollToPosition(typingPos);

        sendAiChatApi(userText, typingPos);
        // The question is in history right away; the answer is added when it arrives.
        persistConversation();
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
                buildHistoryPayload(targetAiIndex, userText),
                reply -> renderAiReply(targetAiIndex, reply)
        );
    }

    /**
     * Previous turns (role/content) before the bubble being answered, last
     * {@value #HISTORY_TURNS} only, without placeholders, error notices or the question itself -
     * the same payload the web client sends.
     */
    @NonNull
    private List<AiChatRequest.HistoryItem> buildHistoryPayload(int targetAiIndex, String userText) {
        String networkError = getString(R.string.chat_error_network);
        String generalError = getString(R.string.chat_error_general);
        List<AiChatRequest.HistoryItem> history = new ArrayList<>();
        int end = Math.min(targetAiIndex, messages.size());
        for (int i = 0; i < end; i++) {
            ChatMessage m = messages.get(i);
            String text = m.getMessage() == null ? "" : m.getMessage().trim();
            if (text.isEmpty()) {
                continue;
            }
            if (m.getType() == ChatMessage.TYPE_USER_TEXT) {
                history.add(new AiChatRequest.HistoryItem("user", text));
            } else if (m.getType() == ChatMessage.TYPE_AI_TEXT
                    || m.getType() == ChatMessage.TYPE_AI_ITINERARY) {
                if (THINKING_PLACEHOLDER.equals(text)
                        || text.startsWith(networkError) || text.startsWith(generalError)) {
                    continue;
                }
                history.add(new AiChatRequest.HistoryItem("assistant", text));
            }
        }
        if (!history.isEmpty()) {
            AiChatRequest.HistoryItem last = history.get(history.size() - 1);
            if ("user".equals(last.getRole()) && last.getContent().equals(userText.trim())) {
                history.remove(history.size() - 1);
            }
        }
        return history.size() > HISTORY_TURNS
                ? new ArrayList<>(history.subList(history.size() - HISTORY_TURNS, history.size()))
                : history;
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
            persistConversation();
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
        // Weather, exchange rate, transport and events the assistant looked up (or could not).
        List<ChatMessage> toolCards = ChatToolCards.build(reply.getTools(), chatLabels(), timestamp);

        if (answer.isEmpty() && !hasItinerary && places.isEmpty()) {
            updateAiMessageAtIndex(targetIndex,
                    ChatMessage.aiText(getString(R.string.chat_error_general), timestamp));
            persistConversation();
            return;
        }
        lastAnswer = answer;

        ChatMessage primary;
        if (!answer.isEmpty()) {
            // Web: source cards sit in the answer bubble when no other card is attached.
            boolean hasCards = hasItinerary || !places.isEmpty() || !toolCards.isEmpty();
            primary = ChatMessage.aiText(answer, timestamp,
                    hasCards ? null : new ArrayList<>(reply.getSources()));
        } else if (hasItinerary) {
            primary = buildItineraryMessage(itinerary, timestamp);
        } else {
            // Only destination cards came back: the card row itself replaces the placeholder.
            primary = ChatMessage.aiPlaces(new ArrayList<>(places));
        }
        int primaryIndex = setMessageAt(targetIndex, primary);

        List<ChatMessage> extras = new ArrayList<>();
        extras.addAll(toolCards);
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
        adapter.refreshSuggestionVisibility();

        // Keep the beginning of a long answer in view, above the cards and suggestions.
        RecyclerView.LayoutManager manager = rvChatMessages.getLayoutManager();
        if (manager instanceof LinearLayoutManager) {
            rvChatMessages.stopScroll();
            ((LinearLayoutManager) manager).scrollToPositionWithOffset(primaryIndex, 0);
        }
        persistConversation();
    }

    @NonNull
    private ChatToolCards.Labels chatLabels() {
        boolean khmer = "km".equals(getResources().getConfiguration().locale.getLanguage());
        return new ChatToolCards.Labels() {
            @NonNull
            @Override
            public String get(int id, Object... args) {
                return getString(id, args);
            }

            @Override
            public boolean khmer() {
                return khmer;
            }
        };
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
