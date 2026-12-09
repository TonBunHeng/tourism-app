package com.example.smarttourismapp.ui.traveller.discover;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.booking.BookingsFragment;
import com.example.smarttourismapp.ui.traveller.trips.TripsFragment;

/** Dedicated screen listing all Plan & book shortcuts as rich cards. */
public class PlanAndBookFragment extends Fragment {

    public static PlanAndBookFragment newInstance() {
        return new PlanAndBookFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_plan_and_book, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ((TextView) view.findViewById(R.id.tvHeaderTitle)).setText(R.string.home_discover_title);
        TextView subtitle = view.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(R.string.home_plan_book_subtitle);
        subtitle.setVisibility(View.VISIBLE);
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        view.findViewById(R.id.cardPlanTours).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_TOURS)));
        view.findViewById(R.id.cardPlanGuides).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_GUIDES)));
        view.findViewById(R.id.cardPlanEvents).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_EVENTS)));
        view.findViewById(R.id.cardPlanBusinesses).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_BUSINESSES)));
        view.findViewById(R.id.cardPlanGallery).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_GALLERIES)));
        view.findViewById(R.id.cardPlanProvinces).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_PROVINCES)));
        view.findViewById(R.id.cardPlanCategories).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_CATEGORIES)));
        view.findViewById(R.id.cardPlanAiTools).setOnClickListener(v ->
                TravellerNav.push(this, com.example.smarttourismapp.ui.traveller.ai.AiToolsFragment.newInstance(null)));
        view.findViewById(R.id.cardPlanTravelTools).setOnClickListener(v ->
                TravellerNav.push(this, new com.example.smarttourismapp.ui.traveller.tools.TravelToolsFragment()));
        view.findViewById(R.id.cardPlanTrips).setOnClickListener(v ->
                TravellerNav.pushSignedIn(this, new TripsFragment()));
        view.findViewById(R.id.cardPlanBookings).setOnClickListener(v ->
                TravellerNav.pushSignedIn(this, new BookingsFragment()));
    }
}
