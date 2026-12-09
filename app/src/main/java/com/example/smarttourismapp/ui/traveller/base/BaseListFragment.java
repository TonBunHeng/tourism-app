package com.example.smarttourismapp.ui.traveller.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Navy-header list screen with optional filter chips, pull-to-refresh and page-by-page loading.
 * Subclasses supply the request, how to turn a response into {@link CardItem}s and what a tap does.
 */
public abstract class BaseListFragment extends Fragment {

    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progress;
    private TextView tvEmpty;
    private CardAdapter adapter;
    private final List<TextView> chips = new ArrayList<>();

    @Nullable
    private String filterKey;
    private int page = 1;
    private int lastPage = 1;
    private boolean loading;
    @Nullable
    private Call<JsonObject> inFlight;

    @NonNull
    protected abstract String screenTitle();

    @Nullable
    protected String screenSubtitle() {
        return null;
    }

    /** Filter chips as {key, label} pairs; the first one is selected initially. */
    @Nullable
    protected List<String[]> filters() {
        return null;
    }

    @NonNull
    protected abstract Call<JsonObject> request(int page, @Nullable String filterKey);

    @NonNull
    protected abstract List<CardItem> parse(@NonNull JsonObject body);

    protected abstract void onItemClick(@NonNull CardItem item);

    @NonNull
    protected String emptyMessage() {
        return getString(R.string.parity_empty_generic);
    }

    /** Argument marking a list shown as a bottom-bar tab root: no back arrow. */
    public static final String ARG_AS_TAB = "as_tab";

    private boolean isTabRoot() {
        return getArguments() != null && getArguments().getBoolean(ARG_AS_TAB, false);
    }

    /** Override to show the header's right-hand action (e.g. "New trip"). */
    protected void configureHeaderAction(@NonNull TextView action) {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_parity_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.tvHeaderTitle)).setText(screenTitle());
        TextView subtitle = view.findViewById(R.id.tvHeaderSubtitle);
        String sub = screenSubtitle();
        if (sub != null && !sub.isEmpty()) {
            subtitle.setText(sub);
            subtitle.setVisibility(View.VISIBLE);
        }
        View back = view.findViewById(R.id.btnBack);
        back.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        if (isTabRoot()) {
            back.setVisibility(View.GONE);
        }
        configureHeaderAction(view.findViewById(R.id.btnHeaderAction));

        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        progress = view.findViewById(R.id.progress);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        RecyclerView recycler = view.findViewById(R.id.recycler);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        recycler.setLayoutManager(lm);
        adapter = new CardAdapter(this::onItemClick);
        recycler.setAdapter(adapter);
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && !loading && page < lastPage
                        && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    load(page + 1);
                }
            }
        });
        swipeRefresh.setColorSchemeResources(R.color.traveller_navy);
        swipeRefresh.setOnRefreshListener(this::reload);

        setupFilters(view);
        load(1);
    }

    private void setupFilters(@NonNull View view) {
        List<String[]> options = filters();
        if (options == null || options.isEmpty()) {
            return;
        }
        view.findViewById(R.id.chipScroll).setVisibility(View.VISIBLE);
        LinearLayout container = view.findViewById(R.id.chipContainer);
        chips.clear();
        if (filterKey == null) {
            filterKey = options.get(0)[0];
        }
        for (String[] option : options) {
            TextView chip = UiKit.chip(requireContext(), option[1], option[0].equals(filterKey));
            chip.setOnClickListener(v -> {
                if (option[0].equals(filterKey)) {
                    return;
                }
                filterKey = option[0];
                for (TextView c : chips) {
                    UiKit.setChipSelected(c, c == chip);
                }
                reload();
            });
            chips.add(chip);
            container.addView(chip);
        }
    }

    public void reload() {
        load(1);
    }

    private void load(int targetPage) {
        if (inFlight != null) {
            inFlight.cancel();
        }
        loading = true;
        if (targetPage == 1 && !swipeRefresh.isRefreshing()) {
            progress.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        }
        tvEmpty.setVisibility(View.GONE);
        Call<JsonObject> call = request(targetPage, filterKey);
        inFlight = call;
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                finish();
                page = targetPage;
                lastPage = Math.max(targetPage, readLastPage(body));
                List<CardItem> items = parse(body);
                if (targetPage == 1) {
                    adapter.setItems(items);
                } else {
                    adapter.addItems(items);
                }
                if (adapter.getItemCount() == 0) {
                    tvEmpty.setText(emptyMessage());
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(@NonNull String message) {
                finish();
                if (adapter.getItemCount() == 0) {
                    tvEmpty.setText(message);
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void finish() {
        loading = false;
        inFlight = null;
        progress.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);
    }

    /** Last page from {@code meta}, {@code pagination} or {@code data.pagination}; 1 when absent. */
    protected static int readLastPage(@NonNull JsonObject body) {
        JsonObject data = Json.obj(body, "data");
        JsonObject[] candidates = {
                Json.obj(body, "meta"),
                Json.obj(body, "pagination"),
                Json.obj(data, "pagination"),
                Json.obj(data, "meta"),
        };
        for (JsonObject c : candidates) {
            int last = Json.integer(c, "last_page");
            if (last > 0) {
                return last;
            }
        }
        return 1;
    }

    @Override
    public void onDestroyView() {
        if (inFlight != null) {
            inFlight.cancel();
            inFlight = null;
        }
        chips.clear();
        super.onDestroyView();
    }
}
