package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;

/** Gallery photo/video with inline video playback, likes and comments (web: Galleries lightbox). */
public class GalleryDetailFragment extends JsonDetailFragment {

    private boolean liked;
    private int likes;
    private boolean viewRecorded;
    private LinearLayout commentsCard;
    @Nullable
    private TextView statsView;
    private boolean triedMediaEndpoint;
    @Nullable
    private VideoView activeVideoView;

    @NonNull
    public static GalleryDetailFragment newInstance(long id) {
        GalleryDetailFragment f = new GalleryDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dc_gallery_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getGallery(argId());
    }

    @Override
    protected void render(@NonNull JsonObject g) {
        Context c = requireContext();
        recordViewOnce();
        String title = Json.str(g, "title");
        setHeaderSubtitle(title);
        boolean video = "video".equalsIgnoreCase(Json.str(g, "type", "media_type"));
        String url = Json.str(g, "url", "media_url");
        if (url.isEmpty()) {
            url = Json.str(g, "stream_url");
        }
        if (url.isEmpty() && video) {
            // The item has no direct link: play it through the API's media endpoint.
            url = ApiClient.galleryMediaUrl(argId());
        }

        if (video && !url.isEmpty()) {
            content.addView(buildInlineVideoCard(c, DiscoverListFragment.galleryThumb(g), url));
        } else {
            content.addView(UiKit.heroImage(c, url, 260));
        }

        LinearLayout main = UiKit.card(c);
        main.addView(UiKit.title(c, title));
        String place = Json.str(g, "place", "category");
        if (!place.isEmpty()) {
            main.addView(UiKit.caption(c, place));
        }
        String description = Json.str(g, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.body(c, description));
        }
        liked = Json.bool(g, "is_liked", "isLiked", "liked");
        likes = Json.integer(g, "likes_count", "like_count");
        TextView stats = UiKit.caption(c, getString(R.string.dc_views, Json.integer(g, "views_count", "views")));
        statsView = stats;
        main.addView(stats);
        MaterialButton like = UiKit.button(c, likeLabel(), liked);
        like.setOnClickListener(v -> toggleLike(like));
        main.addView(like);
        content.addView(main);

        commentsCard = UiKit.card(c);
        content.addView(commentsCard);
        loadComments();
        refreshLiveStats();
    }

    /**
     * Reads the {@code gallery_update} snapshot from {@code galleries/{id}/stream} so the view
     * count includes the view just recorded and other travellers' likes.
     */
    private void refreshLiveStats() {
        ApiClient.getTravelApi().streamGallery(argId()).enqueue(new retrofit2.Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(@NonNull retrofit2.Call<okhttp3.ResponseBody> call,
                                   @NonNull retrofit2.Response<okhttp3.ResponseBody> response) {
                JsonObject update = null;
                try (okhttp3.ResponseBody body = response.body()) {
                    if (response.isSuccessful() && body != null) {
                        update = GallerySse.parseUpdate(body.string());
                    }
                } catch (java.io.IOException ignored) {
                }
                if (update == null || !isAdded() || statsView == null) {
                    return;
                }
                statsView.setText(getString(R.string.ix_gallery_live_stats,
                        Json.integer(update, "views_count", "views"),
                        Json.integer(update, "likes_count", "likes"),
                        Json.integer(update, "comments_count")));
            }

            @Override
            public void onFailure(@NonNull retrofit2.Call<okhttp3.ResponseBody> call, @NonNull Throwable t) {
                // The counts from the detail response stay on screen.
            }
        });
    }

    @NonNull
    private View buildInlineVideoCard(@NonNull Context c, @Nullable String thumbUrl, @NonNull String videoUrl) {
        MaterialCardView card = new MaterialCardView(c);
        card.setRadius(UiKit.dp(c, 18));
        card.setCardElevation(UiKit.dp(c, 2));
        card.setCardBackgroundColor(Color.BLACK);
        card.setStrokeColor(ContextCompat.getColor(c, R.color.traveller_card_stroke));
        card.setStrokeWidth(UiKit.dp(c, 1));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 240));
        cardLp.bottomMargin = UiKit.dp(c, 14);
        card.setLayoutParams(cardLp);

        FrameLayout frame = new FrameLayout(c);
        frame.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        VideoView videoView = new VideoView(c);
        FrameLayout.LayoutParams videoLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER);
        videoView.setLayoutParams(videoLp);
        videoView.setVisibility(View.GONE);
        activeVideoView = videoView;

        ImageView thumb = new ImageView(c);
        thumb.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        UiKit.loadImage(thumb, thumbUrl);

        FrameLayout playBadge = new FrameLayout(c);
        int size = UiKit.dp(c, 58);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
        playBadge.setLayoutParams(badgeLp);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        badgeBg.setColor(0xA6000000);
        badgeBg.setStroke(UiKit.dp(c, 1.5f), 0xCCFFFFFF);
        playBadge.setBackground(badgeBg);
        playBadge.setContentDescription(getString(R.string.dc_play_video));

        ImageView playIcon = new ImageView(c);
        int iconSize = UiKit.dp(c, 30);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER);
        playIcon.setLayoutParams(iconLp);
        playIcon.setImageResource(R.drawable.ic_play_arrow);
        playIcon.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        playBadge.addView(playIcon);

        ProgressBar spinner = new ProgressBar(c);
        int spinSize = UiKit.dp(c, 38);
        FrameLayout.LayoutParams spinLp = new FrameLayout.LayoutParams(spinSize, spinSize, Gravity.CENTER);
        spinner.setLayoutParams(spinLp);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        spinner.setVisibility(View.GONE);

        frame.addView(videoView);
        frame.addView(thumb);
        frame.addView(playBadge);
        frame.addView(spinner);
        card.addView(frame);

        String resolved = ApiClient.resolveMediaUrl(videoUrl);
        MediaController controller = new MediaController(c);
        controller.setAnchorView(frame);
        videoView.setMediaController(controller);

        videoView.setOnPreparedListener(mp -> {
            if (!isAdded()) {
                return;
            }
            spinner.setVisibility(View.GONE);
            thumb.setVisibility(View.GONE);
            playBadge.setVisibility(View.GONE);
            videoView.start();
        });
        videoView.setOnCompletionListener(mp -> {
            if (!isAdded()) {
                return;
            }
            thumb.setVisibility(View.VISIBLE);
            playBadge.setVisibility(View.VISIBLE);
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            if (!isAdded()) {
                return true;
            }
            if (!triedMediaEndpoint) {
                // The stored URL failed (e.g. a storage path the device cannot reach directly):
                // retry once through the API's media endpoint, which serves or redirects to the file.
                triedMediaEndpoint = true;
                videoView.setVideoURI(Uri.parse(ApiClient.galleryMediaUrl(argId())));
                return true;
            }
            spinner.setVisibility(View.GONE);
            videoView.setVisibility(View.GONE);
            thumb.setVisibility(View.VISIBLE);
            playBadge.setVisibility(View.VISIBLE);
            openExternal(resolved);
            return true;
        });

        View.OnClickListener startVideo = v -> {
            if (resolved == null) {
                return;
            }
            if (videoView.getVisibility() == View.VISIBLE && videoView.isPlaying()) {
                return;
            }
            playBadge.setVisibility(View.GONE);
            spinner.setVisibility(View.VISIBLE);
            videoView.setVisibility(View.VISIBLE);
            videoView.setVideoURI(Uri.parse(resolved));
            videoView.requestFocus();
        };
        card.setOnClickListener(startVideo);
        playBadge.setOnClickListener(startVideo);

        return card;
    }

    @Override
    public void onDestroyView() {
        statsView = null;
        if (activeVideoView != null) {
            try {
                activeVideoView.stopPlayback();
            } catch (Exception ignored) {
            }
            activeVideoView = null;
        }
        super.onDestroyView();
    }

    private String likeLabel() {
        return getString(liked ? R.string.dc_liked : R.string.dc_like, likes);
    }

    private void recordViewOnce() {
        if (viewRecorded) {
            return;
        }
        viewRecorded = true;
        JsonCall.enqueue(this, ApiClient.getTravelApi().recordGalleryView(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
            }

            @Override
            public void onError(@NonNull String message) {
            }
        });
    }

    private void toggleLike(MaterialButton button) {
        if (!TravellerNav.isSignedIn(this)) {
            return;
        }
        button.setEnabled(false);
        JsonCall.enqueue(this, ApiClient.getTravelApi().toggleGalleryLike(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject data = JsonCall.dataObject(body);
                liked = Json.bool(data, "is_liked", "isLiked", "liked");
                likes = Json.integer(data, "likes_count", "like_count", "likes");
                int index = ((LinearLayout) button.getParent()).indexOfChild(button);
                LinearLayout parent = (LinearLayout) button.getParent();
                parent.removeView(button);
                MaterialButton fresh = UiKit.button(requireContext(), likeLabel(), liked);
                fresh.setOnClickListener(v -> toggleLike(fresh));
                parent.addView(fresh, index);
            }

            @Override
            public void onError(@NonNull String message) {
                button.setEnabled(true);
                ActionMessage.showError(GalleryDetailFragment.this, message);
            }
        });
    }

    private void loadComments() {
        commentsCard.removeAllViews();
        commentsCard.addView(UiKit.sectionTitle(requireContext(), getString(R.string.dc_comments)));
        commentsCard.addView(UiKit.caption(requireContext(), getString(R.string.rv_loading)));
        JsonCall.enqueue(this, ApiClient.getTravelApi().getGalleryComments(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                renderComments(Json.list(JsonCall.data(body), "comments", "data"));
            }

            @Override
            public void onError(@NonNull String message) {
                renderComments(java.util.Collections.emptyList());
            }
        });
    }

    private void renderComments(List<JsonObject> comments) {
        Context c = requireContext();
        commentsCard.removeAllViews();
        commentsCard.addView(UiKit.sectionTitle(c, getString(R.string.dc_comments_count, comments.size())));
        User me = SessionManager.getInstance(c).getUser();
        long myId = me != null ? me.getId() : -1;
        if (comments.isEmpty()) {
            commentsCard.addView(UiKit.body(c, getString(R.string.dc_comments_empty)));
        }
        for (int i = 0; i < comments.size(); i++) {
            JsonObject cm = comments.get(i);
            if (i > 0) {
                commentsCard.addView(UiKit.divider(c));
            }
            addComment(c, cm, myId, false);
            for (JsonObject reply : Json.list(cm, "replies")) {
                addComment(c, reply, myId, true);
            }
        }

        LinearLayout composer = new LinearLayout(c);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = UiKit.dp(c, 14);
        composer.setLayoutParams(clp);
        EditText input = UiKit.input(c, getString(R.string.dc_comment_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton send = UiKit.button(c, getString(R.string.dc_post), true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMarginStart(UiKit.dp(c, 8));
        send.setLayoutParams(slp);
        send.setOnClickListener(v -> postComment(input, send));
        composer.addView(input);
        composer.addView(send);
        commentsCard.addView(composer);
    }

    /** One comment or reply: author, text, 👍/👎 counts, Reply (top level) and Delete (own). */
    private void addComment(Context c, JsonObject cm, long myId, boolean isReply) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (isReply) {
            lp.setMarginStart(UiKit.dp(c, 20));
            lp.topMargin = UiKit.dp(c, 8);
        }
        box.setLayoutParams(lp);
        String author = Json.str(cm, "user_name", "author_name", "author", "name");
        box.addView(UiKit.text(c, DiscoverListFragment.join((isReply ? "↳ " : "") + author,
                Json.str(cm, "created_at_human", "date")), 12.5f, R.color.traveller_text_muted, true));
        box.addView(UiKit.body(c, Json.str(cm, "comment", "text", "content", "message")));

        long commentId = Json.id(cm);
        String myReaction = Json.str(cm, "user_reaction");
        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 2));
        actions.addView(action(c, getString(R.string.ix_react_like, Json.integer(cm, "likes_count")),
                "like".equals(myReaction), v -> react(commentId, "like")));
        actions.addView(action(c, getString(R.string.ix_react_dislike, Json.integer(cm, "dislikes_count")),
                "dislike".equals(myReaction), v -> react(commentId, "dislike")));
        if (!isReply) {
            actions.addView(action(c, getString(R.string.ix_reply), false, v -> promptReply(commentId, author)));
        }
        if (Json.id(cm, "user_id") == myId && myId > 0) {
            TextView delete = action(c, getString(R.string.dc_delete_comment), false, v ->
                    Pickers.confirm(c, getString(R.string.dc_delete_comment),
                            getString(R.string.dc_delete_comment_message), getString(R.string.dc_delete), true,
                            () -> deleteComment(commentId)));
            delete.setTextColor(androidx.core.content.ContextCompat.getColor(c, R.color.app_danger));
            actions.addView(delete);
        }
        box.addView(actions);
        commentsCard.addView(box);
    }

    private TextView action(Context c, String label, boolean active, View.OnClickListener listener) {
        TextView tv = UiKit.text(c, label, 12.5f, active ? R.color.app_dialog_accent : R.color.traveller_text_hint, active);
        tv.setPadding(0, UiKit.dp(c, 4), UiKit.dp(c, 16), UiKit.dp(c, 4));
        tv.setOnClickListener(listener);
        return tv;
    }

    /** Sending the reaction already chosen removes it (server toggles). */
    private void react(long commentId, String reaction) {
        if (!TravellerNav.isSignedIn(this)) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("reaction", reaction);
        JsonCall.enqueue(this, ApiClient.getTravelApi().reactGalleryComment(commentId, body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                loadComments();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(GalleryDetailFragment.this, message);
            }
        });
    }

    private void promptReply(long parentId, String author) {
        if (!TravellerNav.isSignedIn(this)) {
            return;
        }
        Pickers.promptText(requireContext(), getString(R.string.ix_reply_to, author), null,
                getString(R.string.dc_comment_hint), null, true, true, getString(R.string.dc_post), text -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("comment", text);
                    body.addProperty("parent_id", parentId);
                    JsonCall.enqueue(this, ApiClient.getTravelApi().replyGalleryComment(argId(), body), new JsonCall.Result() {
                        @Override
                        public void onSuccess(@NonNull JsonObject response) {
                            loadComments();
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            ActionMessage.showError(GalleryDetailFragment.this, message);
                        }
                    });
                });
    }

    private void postComment(EditText input, MaterialButton send) {
        String text = input.getText().toString().trim();
        if (text.isEmpty() || !TravellerNav.isSignedIn(this)) {
            return;
        }
        KeyboardUtils.hideKeyboard(input);
        send.setEnabled(false);
        JsonObject body = new JsonObject();
        body.addProperty("comment", text);
        JsonCall.enqueue(this, ApiClient.getTravelApi().addGalleryComment(argId(), body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                loadComments();
            }

            @Override
            public void onError(@NonNull String message) {
                send.setEnabled(true);
                ActionMessage.showError(GalleryDetailFragment.this, message);
            }
        });
    }

    private void deleteComment(long commentId) {
        JsonCall.enqueue(this, ApiClient.getTravelApi().deleteGalleryComment(commentId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                loadComments();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(GalleryDetailFragment.this, message);
            }
        });
    }
}
