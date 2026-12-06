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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;

/**
 * Navy-header screen whose body is built in code into {@link #content}, with an optional
 * bottom bar of up to two buttons. Used for detail pages and forms.
 */
public abstract class BaseDetailFragment extends Fragment {

    protected LinearLayout content;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progress;
    private View bottomBar;
    private MaterialButton btnPrimary;
    private MaterialButton btnSecondary;
    private TextView headerTitle;
    private TextView headerSubtitle;
    private TextView headerAction;

    @NonNull
    protected abstract String screenTitle();

    /** Builds or rebuilds the body. Called once the view exists and on pull-to-refresh. */
    protected abstract void load();

    /** Forms turn this off so a stray pull does not wipe what was typed. */
    protected boolean refreshable() {
        return true;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_parity_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        content = view.findViewById(R.id.content);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        progress = view.findViewById(R.id.progress);
        bottomBar = view.findViewById(R.id.bottomBar);
        btnPrimary = view.findViewById(R.id.btnPrimary);
        btnSecondary = view.findViewById(R.id.btnSecondary);
        headerTitle = view.findViewById(R.id.tvHeaderTitle);
        headerSubtitle = view.findViewById(R.id.tvHeaderSubtitle);
        headerAction = view.findViewById(R.id.btnHeaderAction);
        headerTitle.setText(screenTitle());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
        });
        swipeRefresh.setColorSchemeResources(R.color.traveller_navy);
        swipeRefresh.setEnabled(refreshable());
        swipeRefresh.setOnRefreshListener(this::load);
        load();
    }

    protected void setHeaderTitle(@Nullable String title) {
        if (headerTitle != null && title != null && !title.isEmpty()) {
            headerTitle.setText(title);
        }
    }

    protected void setHeaderSubtitle(@Nullable String subtitle) {
        if (headerSubtitle == null) {
            return;
        }
        boolean show = subtitle != null && !subtitle.isEmpty();
        headerSubtitle.setText(subtitle);
        headerSubtitle.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    protected void setHeaderAction(@Nullable String text, @Nullable View.OnClickListener listener) {
        if (headerAction == null) {
            return;
        }
        boolean show = text != null && listener != null;
        headerAction.setVisibility(show ? View.VISIBLE : View.GONE);
        headerAction.setText(text);
        headerAction.setOnClickListener(listener);
    }

    protected void setPrimary(@Nullable String text, @Nullable View.OnClickListener listener) {
        if (btnPrimary == null) {
            return;
        }
        boolean show = text != null && listener != null;
        btnPrimary.setVisibility(show ? View.VISIBLE : View.GONE);
        btnPrimary.setText(text);
        btnPrimary.setOnClickListener(listener);
        updateBottomBar();
    }

    protected void setSecondary(@Nullable String text, @Nullable View.OnClickListener listener) {
        if (btnSecondary == null) {
            return;
        }
        boolean show = text != null && listener != null;
        btnSecondary.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSecondary.setText(text);
        btnSecondary.setOnClickListener(listener);
        updateBottomBar();
    }

    private void updateBottomBar() {
        boolean any = btnPrimary.getVisibility() == View.VISIBLE || btnSecondary.getVisibility() == View.VISIBLE;
        bottomBar.setVisibility(any ? View.VISIBLE : View.GONE);
    }

    /** Spinner for the first load; pull-to-refresh keeps its own indicator. */
    protected void showLoading(boolean show) {
        if (progress == null) {
            return;
        }
        if (show && swipeRefresh.isRefreshing()) {
            return;
        }
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            swipeRefresh.setRefreshing(false);
        }
    }

    /** Disables the bottom buttons while a submit is running. */
    protected void setBusy(boolean busy) {
        if (btnPrimary != null) {
            btnPrimary.setEnabled(!busy);
            btnPrimary.setAlpha(busy ? 0.6f : 1f);
        }
        if (btnSecondary != null) {
            btnSecondary.setEnabled(!busy);
        }
    }

    /** Replaces the body with a centered message (load failure, nothing to show). */
    protected void showMessage(@NonNull String message) {
        content.removeAllViews();
        TextView tv = UiKit.body(requireContext(), message);
        tv.setGravity(android.view.Gravity.CENTER);
        tv.setPadding(0, UiKit.dp(requireContext(), 60), 0, 0);
        content.addView(tv);
    }

    protected void goBack() {
        if (isAdded()) {
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
        }
    }
}
