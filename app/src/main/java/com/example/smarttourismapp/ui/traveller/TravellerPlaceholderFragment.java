package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;

public class TravellerPlaceholderFragment extends Fragment {

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_SUBTITLE = "arg_subtitle";
    private static final String ARG_ICON = "arg_icon";

    public static TravellerPlaceholderFragment newInstance(
            String title,
            String subtitle,
            @DrawableRes int iconRes
    ) {
        TravellerPlaceholderFragment fragment = new TravellerPlaceholderFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_SUBTITLE, subtitle);
        args.putInt(ARG_ICON, iconRes);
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
        return inflater.inflate(R.layout.fragment_traveller_placeholder, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvHeaderTitle = view.findViewById(R.id.tvHeaderTitle);
        TextView tvPlaceholderTitle = view.findViewById(R.id.tvPlaceholderTitle);
        TextView tvPlaceholderSubtitle = view.findViewById(R.id.tvPlaceholderSubtitle);
        ImageView ivPlaceholderIcon = view.findViewById(R.id.ivPlaceholderIcon);

        Bundle args = getArguments();
        if (args != null) {
            String title = args.getString(ARG_TITLE, "");
            String subtitle = args.getString(ARG_SUBTITLE, "");
            int iconRes = args.getInt(ARG_ICON, R.drawable.ic_nav_explore);

            tvHeaderTitle.setText(title);
            tvPlaceholderTitle.setText(title);
            tvPlaceholderSubtitle.setText(subtitle);
            ivPlaceholderIcon.setImageResource(iconRes);
        }
    }
}
