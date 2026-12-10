package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

public class BusinessChatDetailFragment extends Fragment {

    private static final String ARG_INITIALS = "arg_initials";
    private static final String ARG_SENDER_NAME = "arg_sender_name";
    private static final String ARG_IS_ONLINE = "arg_is_online";

    public BusinessChatDetailFragment() {
    }

    public static BusinessChatDetailFragment newInstance(
            String initials,
            String senderName,
            boolean isOnline
    ) {
        BusinessChatDetailFragment fragment = new BusinessChatDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_INITIALS, initials);
        args.putString(ARG_SENDER_NAME, senderName);
        args.putBoolean(ARG_IS_ONLINE, isOnline);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_chat_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        ImageButton btnCall = view.findViewById(R.id.btnCall);
        ImageButton btnVideoCall = view.findViewById(R.id.btnVideoCall);
        TextView tvHeaderInitials = view.findViewById(R.id.tvHeaderInitials);
        View viewHeaderOnlineDot = view.findViewById(R.id.viewHeaderOnlineDot);

        Bundle args = getArguments();
        String initials = args != null ? args.getString(ARG_INITIALS, "JL") : "JL";
        String senderName = args != null ? args.getString(ARG_SENDER_NAME, "Jamie Lee") : "Jamie Lee";
        boolean isOnline = args == null || args.getBoolean(ARG_IS_ONLINE, true);

        tvHeaderInitials.setText(initials);
        viewHeaderOnlineDot.setVisibility(isOnline ? View.VISIBLE : View.GONE);

        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        btnCall.setOnClickListener(v ->
                ActionMessage.showInfo(this, getString(R.string.biz_chat_calling, senderName))
        );
        btnVideoCall.setOnClickListener(v ->
                ActionMessage.showInfo(this, getString(R.string.biz_chat_video_calling, senderName))
        );
    }
}
