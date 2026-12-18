package com.example.smarttourismapp.ui.traveller.base;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Brings a screen back to where it was scrolled when the user returns to it with Back.
 *
 * <p>A screen opened on top replaces the one below, whose view is then rebuilt on Back. Android
 * restores a scroll position only for views with an id, and only if the content is already there
 * on the first layout; most screens reload their content from the network, so the position is
 * lost and they open at the top. This records every vertical scroller of the outgoing screen and,
 * once the returning screen's content is tall enough, scrolls it back. It gives up as soon as the
 * user scrolls, or after {@link #RESTORE_WINDOW_MS}.
 */
public final class ScrollMemory extends FragmentManager.FragmentLifecycleCallbacks {

    private static final long RESTORE_WINDOW_MS = 8000;

    private final int containerId;
    private final Map<Fragment, List<Saved>> saved = new WeakHashMap<>();
    private final Map<Fragment, Restorer> active = new WeakHashMap<>();

    private ScrollMemory(int containerId) {
        this.containerId = containerId;
    }

    /** Remembers scroll positions of screens shown in {@code containerId}. */
    @NonNull
    public static ScrollMemory install(@NonNull FragmentActivity activity, int containerId) {
        ScrollMemory memory = new ScrollMemory(containerId);
        activity.getSupportFragmentManager().registerFragmentLifecycleCallbacks(memory, false);
        return memory;
    }

    /** Drops every remembered position, e.g. when a bottom tab starts afresh. */
    public void forgetAll() {
        saved.clear();
    }

    @Override
    public void onFragmentViewDestroyed(@NonNull FragmentManager fm, @NonNull Fragment f) {
        if (f.getId() != containerId) {
            return;
        }
        Restorer restorer = active.remove(f);
        View root = f.getView();
        List<Saved> positions = root == null ? new ArrayList<>() : capture(root);
        if (restorer != null) {
            // Still waiting for content: keep the targets the user never got back to.
            restorer.stop();
            for (Saved pending : restorer.pending) {
                replace(positions, pending);
            }
        }
        if (positions.isEmpty()) {
            saved.remove(f);
        } else {
            saved.put(f, positions);
        }
    }

    @Override
    public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                      @NonNull View v, @Nullable Bundle savedInstanceState) {
        if (f.getId() != containerId) {
            return;
        }
        List<Saved> positions = saved.remove(f);
        if (positions == null || positions.isEmpty()) {
            return;
        }
        Restorer restorer = new Restorer(v, positions);
        active.put(f, restorer);
        restorer.start();
    }

    // ------------------------------------------------------------------ capture

    @NonNull
    private static List<Saved> capture(@NonNull View root) {
        List<View> scrollers = new ArrayList<>();
        collect(root, scrollers);
        List<Saved> out = new ArrayList<>();
        for (int i = 0; i < scrollers.size(); i++) {
            View v = scrollers.get(i);
            if (v instanceof RecyclerView) {
                RecyclerView rv = (RecyclerView) v;
                RecyclerView.LayoutManager lm = rv.getLayoutManager();
                if (lm == null || rv.getChildCount() == 0) {
                    continue;
                }
                View first = firstChild(rv);
                int position = first == null ? RecyclerView.NO_POSITION : rv.getChildAdapterPosition(first);
                if (position == RecyclerView.NO_POSITION) {
                    continue;
                }
                int offset = lm.getDecoratedTop(first) - rv.getPaddingTop();
                if (position > 0 || offset < 0) {
                    out.add(Saved.list(i, position, offset));
                }
            } else if (v.getScrollY() > 0) {
                out.add(Saved.scroll(i, v.getScrollY()));
            }
        }
        return out;
    }

    /** The topmost laid-out item; children are not always in adapter order. */
    @Nullable
    private static View firstChild(@NonNull RecyclerView rv) {
        View best = null;
        int bestPosition = Integer.MAX_VALUE;
        for (int i = 0; i < rv.getChildCount(); i++) {
            View child = rv.getChildAt(i);
            int position = rv.getChildAdapterPosition(child);
            if (position != RecyclerView.NO_POSITION && position < bestPosition) {
                best = child;
                bestPosition = position;
            }
        }
        return best;
    }

    /** Vertical scrollers in layout order; a parent always comes before what it contains. */
    private static void collect(@NonNull View view, @NonNull List<View> out) {
        if (view instanceof RecyclerView) {
            RecyclerView.LayoutManager lm = ((RecyclerView) view).getLayoutManager();
            if (lm != null && lm.canScrollVertically()) {
                out.add(view);
            }
            return; // item views are recycled; their contents are not screen state
        }
        if (view instanceof NestedScrollView || view instanceof ScrollView) {
            out.add(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collect(group.getChildAt(i), out);
            }
        }
    }

    private static void replace(@NonNull List<Saved> positions, @NonNull Saved target) {
        for (Iterator<Saved> it = positions.iterator(); it.hasNext(); ) {
            if (it.next().index == target.index) {
                it.remove();
            }
        }
        positions.add(target.copy());
    }

    // ------------------------------------------------------------------ restore

    /** One remembered position: a scroll offset, or a list item and its top edge. */
    private static final class Saved {
        private static final int UNSET = Integer.MIN_VALUE;

        final int index;
        final boolean isList;
        final int y;
        final int position;
        final int offset;
        /** Where the scroller was last left by Android or by us; anything else means the user moved it. */
        int expected = UNSET;

        private Saved(int index, boolean isList, int y, int position, int offset) {
            this.index = index;
            this.isList = isList;
            this.y = y;
            this.position = position;
            this.offset = offset;
        }

        static Saved scroll(int index, int y) {
            return new Saved(index, false, y, 0, 0);
        }

        static Saved list(int index, int position, int offset) {
            return new Saved(index, true, 0, position, offset);
        }

        Saved copy() {
            return new Saved(index, isList, y, position, offset);
        }

        /** @return true when finished: restored, or no longer worth trying */
        boolean apply(@NonNull View v, boolean userTouched) {
            if (userTouched) {
                return true;
            }
            if (isList) {
                return v instanceof RecyclerView ? applyList((RecyclerView) v) : true;
            }
            return v instanceof RecyclerView || applyScroll(v);
        }

        private boolean applyScroll(@NonNull View v) {
            int current = v.getScrollY();
            if (expected == UNSET) {
                expected = current;
            } else if (current != expected) {
                return true;
            }
            if (current == y) {
                return true;
            }
            int to = Math.min(y, maxScroll(v));
            if (to > current) {
                v.scrollTo(v.getScrollX(), to);
            }
            expected = v.getScrollY();
            return expected == y;
        }

        private boolean applyList(@NonNull RecyclerView rv) {
            RecyclerView.Adapter<?> adapter = rv.getAdapter();
            RecyclerView.LayoutManager lm = rv.getLayoutManager();
            if (adapter == null || lm == null || adapter.getItemCount() <= position) {
                return false; // content not loaded yet
            }
            View first = firstChild(rv);
            if (first != null && rv.getChildAdapterPosition(first) == position
                    && Math.abs(lm.getDecoratedTop(first) - rv.getPaddingTop() - offset) <= 1) {
                return true; // Android already put it back
            }
            if (lm instanceof LinearLayoutManager) {
                ((LinearLayoutManager) lm).scrollToPositionWithOffset(position, offset);
            } else if (lm instanceof StaggeredGridLayoutManager) {
                ((StaggeredGridLayoutManager) lm).scrollToPositionWithOffset(position, offset);
            } else {
                lm.scrollToPosition(position);
            }
            return true;
        }

        private static int maxScroll(@NonNull View v) {
            if (!(v instanceof ViewGroup) || ((ViewGroup) v).getChildCount() == 0) {
                return 0;
            }
            View child = ((ViewGroup) v).getChildAt(0);
            int margins = 0;
            if (child.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
                margins = lp.topMargin + lp.bottomMargin;
            }
            int viewport = v.getHeight() - v.getPaddingTop() - v.getPaddingBottom();
            return Math.max(0, child.getHeight() + margins - viewport);
        }
    }

    /** Re-applies the saved positions after each layout until they stick or the user scrolls. */
    private static final class Restorer implements ViewTreeObserver.OnGlobalLayoutListener {
        private final View root;
        final List<Saved> pending;
        private final long deadline;
        private final List<RecyclerView> watched = new ArrayList<>();
        private boolean userTouched;
        private boolean stopped;

        private final RecyclerView.OnItemTouchListener touchWatcher = new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    userTouched = true;
                }
                return false;
            }
        };

        Restorer(@NonNull View root, @NonNull List<Saved> pending) {
            this.root = root;
            this.pending = new ArrayList<>(pending);
            this.deadline = SystemClock.uptimeMillis() + RESTORE_WINDOW_MS;
        }

        void start() {
            root.getViewTreeObserver().addOnGlobalLayoutListener(this);
            root.postDelayed(this::stop, RESTORE_WINDOW_MS);
        }

        void stop() {
            if (stopped) {
                return;
            }
            stopped = true;
            root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
            for (RecyclerView rv : watched) {
                rv.removeOnItemTouchListener(touchWatcher);
            }
            watched.clear();
        }

        @Override
        public void onGlobalLayout() {
            if (stopped) {
                return;
            }
            if (SystemClock.uptimeMillis() > deadline) {
                stop();
                return;
            }
            List<View> scrollers = new ArrayList<>();
            collect(root, scrollers);
            for (Iterator<Saved> it = pending.iterator(); it.hasNext(); ) {
                Saved target = it.next();
                if (target.index >= scrollers.size()) {
                    continue; // not built yet
                }
                View v = scrollers.get(target.index);
                if (v instanceof RecyclerView && !watched.contains(v)) {
                    ((RecyclerView) v).addOnItemTouchListener(touchWatcher);
                    watched.add((RecyclerView) v);
                }
                if (target.apply(v, userTouched)) {
                    it.remove();
                }
            }
            if (pending.isEmpty()) {
                stop();
            }
        }
    }
}
