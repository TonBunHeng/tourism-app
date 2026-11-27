package com.example.smarttourismapp.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;

/**
 * Notifications screen — shows today's unread alerts and yesterday's
 * read notifications grouped by time-period.
 */
public class NotificationsFragment extends Fragment {

    public static NotificationsFragment newInstance() {
        return new NotificationsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ── Back button ──────────────────────────────────────────────
        view.findViewById(R.id.ivBack).setOnClickListener(v -> {
            requireActivity().onBackPressed();
        });

        // ── Mark all read ────────────────────────────────────────────
        LinearLayout btnMarkAllRead = view.findViewById(R.id.btnMarkAllRead);
        btnMarkAllRead.setOnClickListener(v ->
                Toast.makeText(requireContext(), "All notifications marked as read",
                        Toast.LENGTH_SHORT).show()
        );

        // ── Filter icon ──────────────────────────────────────────────
        view.findViewById(R.id.ivFilter).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Filter", Toast.LENGTH_SHORT).show()
        );

        // ── Tab – All (already selected by default) ──────────────────
        view.findViewById(R.id.tabAll).setOnClickListener(v ->
                Toast.makeText(requireContext(), "All", Toast.LENGTH_SHORT).show()
        );

        // ── Tab – Trips & Bookings ───────────────────────────────────
        view.findViewById(R.id.tabTrips).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Trips & Bookings", Toast.LENGTH_SHORT).show()
        );

        // ── Tab – AI Insights ────────────────────────────────────────
        view.findViewById(R.id.tabAi).setOnClickListener(v ->
                Toast.makeText(requireContext(), "AI Insights", Toast.LENGTH_SHORT).show()
        );

        // ── Notification cards ───────────────────────────────────────
        view.findViewById(R.id.cardAngkorWat).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Angkor Wat Sunrise Reminder",
                        Toast.LENGTH_SHORT).show()
        );

        view.findViewById(R.id.cardKohRong).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Koh Rong Speed Ferry Confirmed",
                        Toast.LENGTH_SHORT).show()
        );

        view.findViewById(R.id.cardPerk).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Special Offer: 20% Off Heritage Pass",
                        Toast.LENGTH_SHORT).show()
        );

        view.findViewById(R.id.cardGuide).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Crowd Alert: Bayon Temple",
                        Toast.LENGTH_SHORT).show()
        );

        // ── Archive link ─────────────────────────────────────────────
        view.findViewById(R.id.tvArchive).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Archive", Toast.LENGTH_SHORT).show()
        );
    }
}
