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
        main.addView(stats);
        MaterialButton like = UiKit.button(c, likeLabel(), liked);
        like.setOnClickListener(v -> toggleLike(like));
        main.addView(like);
        content.addView(main);

        commentsCard = UiKit.card(c);
        content.addView(commentsCard);
        loadComments();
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
            String author = Json.str(cm, "user_name", "author_name", "author", "name");
            commentsCard.addView(UiKit.text(c, DiscoverListFragment.join(author,
                    Json.str(cm, "created_at_human", "date")), 12.5f, R.color.traveller_text_muted, true));
            commentsCard.addView(UiKit.body(c, Json.str(cm, "comment", "text", "content", "message")));
            for (JsonObject reply : Json.list(cm, "replies")) {
                commentsCard.addView(UiKit.caption(c, "↳ " + Json.str(reply, "user_name", "author_name") + ": "
                        + Json.str(reply, "comment", "text", "content")));
            }
            if (Json.id(cm, "user_id") == myId && myId > 0) {
                TextView delete = UiKit.text(c, getString(R.string.dc_delete_comment), 12.5f, R.color.app_danger, true);
                delete.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 2));
                long commentId = Json.id(cm);
                delete.setOnClickListener(v -> Pickers.confirm(c, getString(R.string.dc_delete_comment),
                        getString(R.string.dc_delete_comment_message), getString(R.string.dc_delete), true,
                        () -> deleteComment(commentId)));
                commentsCard.addView(delete);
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
