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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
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
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TravellerChatFragment extends Fragment {

    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<String> quickSuggestions = new ArrayList<>(Arrays.asList(
            "\uD83C\uDF05 Best sunrise at Angkor Wat",
            "\uD83D\uDEA4 Koh Rong boat schedule",
            "\uD83C\uDFDB\uFE0F Siem Reap food & night market"
    ));
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ChatMessageAdapter adapter;
    private RecyclerView rvChatMessages;
    private EditText etMessage;
    private String aiSessionId = null;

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
        ImageButton btnMore = view.findViewById(R.id.btnMore);
        View btnProfile = view.findViewById(R.id.btnProfile);
        View btnReset = view.findViewById(R.id.btnReset);
        ImageButton btnAttach = view.findViewById(R.id.btnAttach);
        ImageButton btnSend = view.findViewById(R.id.btnSend);
        etMessage = view.findViewById(R.id.etMessage);
        rvChatMessages = view.findViewById(R.id.rvChatMessages);

        rvChatMessages.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ChatMessageAdapter(messages, this::handleSuggestedQueryClick);
        rvChatMessages.setAdapter(adapter);

        if (messages.isEmpty()) {
            loadInitialConversation();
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

        btnMore.setOnClickListener(this::showMoreMenu);

        btnProfile.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etMessage);
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openProfileTab();
            } else {
                showToast(UserUiHelper.getDisplayName(requireContext()));
            }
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

    private String personalizedWelcome() {
        String name = UserUiHelper.getDisplayName(requireContext());
        return getString(R.string.chat_welcome_message)
                .replace("linart", name)
                .replace("Traveller", name);
    }

    private void loadInitialConversation() {
        messages.clear();
        messages.add(ChatMessage.dateDivider("Today, " + getCurrentTime()));
        messages.add(ChatMessage.aiText(
                personalizedWelcome(),
                getString(R.string.chat_just_now)
        ));
        messages.add(ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
        adapter.notifyDataSetChanged();
    }

    private void loadSampleItinerary() {
        messages.clear();
        messages.add(ChatMessage.dateDivider(getString(R.string.chat_date_today)));
        messages.add(ChatMessage.aiText(
                personalizedWelcome(),
                getString(R.string.chat_just_now)
        ));
        messages.add(ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
        messages.add(ChatMessage.userText(
                getString(R.string.chat_sample_user_query),
                getCurrentTime()
        ));
        messages.add(ChatMessage.aiItinerary(
                getString(R.string.chat_sample_itinerary_badge),
                getString(R.string.chat_sample_itinerary_title),
                getString(R.string.chat_sample_itinerary_duration),
                getString(R.string.chat_sample_itinerary_body),
                getCurrentTime()
        ));
        adapter.notifyDataSetChanged();
    }

    private void resetConversation() {
        mainHandler.removeCallbacksAndMessages(null);
        aiSessionId = null;
        loadInitialConversation();
        rvChatMessages.scrollToPosition(0);
        fetchAiSuggestions();
        showToast("Conversation reset");
    }

    private void fetchAiSuggestions() {
        ApiClient.getApiService().getAiSuggestions().enqueue(new Callback<AiSuggestionsResponse>() {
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
                    for (int i = 0; i < messages.size(); i++) {
                        if (messages.get(i).getType() == ChatMessage.TYPE_SUGGESTED_QUERIES) {
                            messages.set(i, ChatMessage.suggestedQueries(new ArrayList<>(quickSuggestions)));
                            adapter.notifyItemChanged(i);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<AiSuggestionsResponse> call, @NonNull Throwable t) {
                // Keep default fallback suggestions when offline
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

    private void sendUserMessage(String userText) {
        String now = getCurrentTime();
        messages.add(ChatMessage.userText(userText, now));
        int userPos = messages.size() - 1;
        adapter.notifyItemInserted(userPos);

        ChatMessage typingMsg = ChatMessage.aiText("Thinking...", getString(R.string.chat_just_now));
        messages.add(typingMsg);
        int typingPos = messages.size() - 1;
        adapter.notifyItemInserted(typingPos);
        rvChatMessages.smoothScrollToPosition(typingPos);

        ApiClient.getApiService()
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
                                replaceTypingMessage(typingMsg, ChatMessage.aiText(replyText, getCurrentTime()));
                                return;
                            }
                        }
                        replaceTypingMessage(typingMsg, buildSmartReply(userText, getCurrentTime()));
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiResponse<AiChatResponseData>> call,
                            @NonNull Throwable t
                    ) {
                        if (!isAdded()) {
                            return;
                        }
                        replaceTypingMessage(typingMsg, buildSmartReply(userText, getCurrentTime()));
                    }
                });
    }

    private void replaceTypingMessage(ChatMessage typingMsg, ChatMessage replacement) {
        int idx = messages.indexOf(typingMsg);
        if (idx >= 0) {
            messages.set(idx, replacement);
            adapter.notifyItemChanged(idx);
            rvChatMessages.smoothScrollToPosition(idx);
        } else {
            messages.add(replacement);
            int pos = messages.size() - 1;
            adapter.notifyItemInserted(pos);
            rvChatMessages.smoothScrollToPosition(pos);
        }
    }

    private ChatMessage buildSmartReply(String query, String time) {
        String lower = query.toLowerCase(Locale.US);

        if (lower.contains("sunrise") || lower.contains("angkor")) {
            return ChatMessage.aiItinerary(
                    "Sunrise Spot",
                    "Angkor Wat Reflection Guide",
                    "5:00 - 7:30\nAM",
                    "Arrive at the West Causeway by 5:00 AM and walk to the left (northern) reflection pond for the classic five-tower silhouette.\n\nTip: Bring a valid Angkor Pass purchased the evening before and carry a small flashlight.",
                    time
            );
        }

        if (lower.contains("koh rong") || lower.contains("boat") || lower.contains("ferry") || lower.contains("beach")) {
            return ChatMessage.aiItinerary(
                    "Island Ferry",
                    "Sihanoukville to Koh Rong",
                    "45 mins\nspeedboat",
                    "High-speed ferries depart Serendipity Pier daily at 8:00 AM, 11:00 AM, 2:00 PM, and 4:00 PM (~$25 round trip).\n\nStop at Koh Touch for lively cafés or Long Set Beach for calm turquoise waters.",
                    time
            );
        }

        if (lower.contains("phnom penh") || lower.contains("palace") || lower.contains("food") || lower.contains("market")) {
            return ChatMessage.aiItinerary(
                    "City & Food",
                    "Phnom Penh Cultural & Culinary Walk",
                    "Half Day • ~4\nhrs",
                    "Start at the Royal Palace & Silver Pagoda in the morning, enjoy Nom Banh Chok near Central Market, and finish with sunset cocktails along Sisowath Quay.",
                    time
            );
        }

        return ChatMessage.aiText(
                "Across Cambodia, I recommend pairing early-morning temple visits in Siem Reap with coastal downtime in Koh Rong or Kampot. Ask me for ferry times, restaurant picks, or a custom multi-day route!",
                time
        );
    }

    private void showMoreMenu(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 1, 0, "Reset conversation");
        menu.getMenu().add(0, 2, 1, "Restore sample itinerary");
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                resetConversation();
                return true;
            } else if (item.getItemId() == 2) {
                loadSampleItinerary();
                rvChatMessages.smoothScrollToPosition(messages.size() - 1);
                return true;
            }
            return false;
        });
        menu.show();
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

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
