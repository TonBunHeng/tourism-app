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
    private int views;
    private int commentCount;
    @Nullable
    private MaterialButton likeButton;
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
            TextView placeView = UiKit.caption(c, place);
            setStartIcon(placeView, R.drawable.ic_location_pin, R.color.traveller_text_muted, 14);
            placeView.setPadding(0, UiKit.dp(c, 4), 0, 0);
            main.addView(placeView);
        }
        String description = Json.str(g, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.body(c, description));
        }
        liked = Json.bool(g, "is_liked", "isLiked", "liked");
        likes = Json.integer(g, "likes_count", "like_count");
        views = Json.integer(g, "views_count", "views");
        commentCount = Json.integer(g, "comments_count", "comment_count");
        TextView stats = UiKit.caption(c, "");
        stats.setPadding(0, UiKit.dp(c, 8), 0, 0);
        statsView = stats;
        main.addView(stats);
        showStats();

        // Like and Share side by side, as pill buttons with icons.
        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = UiKit.dp(c, 14);
        actions.setLayoutParams(alp);
        MaterialButton like = pillButton(c);
        likeButton = like;
        styleLike(like);
        like.setOnClickListener(v -> toggleLike(like));
        actions.addView(like, new LinearLayout.LayoutParams(0, UiKit.dp(c, 46), 1f));
        MaterialButton share = pillButton(c);
        share.setText(R.string.dc_share);
        share.setIconResource(R.drawable.ic_share);
        tintPill(share, R.color.traveller_text_dark, R.color.traveller_card_bg, R.color.traveller_card_stroke);
        String shareUrl = ApiClient.resolveMediaUrl(url);
        share.setOnClickListener(v -> shareItem(title, place, shareUrl));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, UiKit.dp(c, 46), 1f);
        slp.setMarginStart(UiKit.dp(c, 10));
        actions.addView(share, slp);
        main.addView(actions);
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
                views = Json.integer(update, "views_count", "views");
                likes = Json.integer(update, "likes_count", "likes");
                commentCount = Json.integer(update, "comments_count");
                showStats();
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
        likeButton = null;
        if (activeVideoView != null) {
            try {
                activeVideoView.stopPlayback();
            } catch (Exception ignored) {
            }
            activeVideoView = null;
        }
        super.onDestroyView();
    }

    private void showStats() {
        if (statsView != null && isAdded()) {
            statsView.setText(DiscoverListFragment.galleryStatsLine(requireContext(), liked, likes, commentCount, views));
        }
    }

    @NonNull
    private static MaterialButton pillButton(@NonNull Context c) {
        MaterialButton b = new MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setAllCaps(false);
        b.setTextSize(14f);
        b.setCornerRadius(UiKit.dp(c, 23));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setIconSize(UiKit.dp(c, 18));
        b.setIconPadding(UiKit.dp(c, 8));
        b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        b.setStrokeWidth(UiKit.dp(c, 1));
        return b;
    }

    private static void tintPill(@NonNull MaterialButton b, int fg, int bg, int stroke) {
        Context c = b.getContext();
        int fgColor = ContextCompat.getColor(c, fg);
        b.setTextColor(fgColor);
        b.setIconTint(ColorStateList.valueOf(fgColor));
        b.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(c, bg)));
        b.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(c, stroke)));
    }

    /** Liked: red heart on a soft red pill. Not liked: outline heart on white. */
    private void styleLike(@NonNull MaterialButton b) {
        b.setText(liked ? R.string.dc_liked_action : R.string.dc_like_action);
        b.setIconResource(liked ? R.drawable.ic_saved_heart_filled : R.drawable.ic_saved_heart_outline);
        if (liked) {
            tintPill(b, R.color.app_danger, R.color.app_danger_bg, R.color.app_danger_bg);
        } else {
            tintPill(b, R.color.traveller_text_dark, R.color.traveller_card_bg, R.color.traveller_card_stroke);
        }
    }

    private void shareItem(@NonNull String title, @NonNull String place, @Nullable String link) {
        StringBuilder text = new StringBuilder(title);
        if (!place.isEmpty()) {
            text.append(" — ").append(place);
        }
        if (link != null && !link.isEmpty()) {
            text.append('\n').append(link);
        }
        android.content.Intent send = new android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                .putExtra(android.content.Intent.EXTRA_TEXT, text.toString());
        startActivity(android.content.Intent.createChooser(send, getString(R.string.dc_share)));
    }

    /** Icon before a text view's text, tinted and sized. */
    private static void setStartIcon(@NonNull TextView tv, int icon, int tint, int sizeDp) {
        android.graphics.drawable.Drawable d = ContextCompat.getDrawable(tv.getContext(), icon);
        if (d == null) {
            return;
        }
        d = d.mutate();
        d.setTint(ContextCompat.getColor(tv.getContext(), tint));
        int size = UiKit.dp(tv.getContext(), sizeDp);
        d.setBounds(0, 0, size, size);
        tv.setCompoundDrawablesRelative(d, null, null, null);
        tv.setCompoundDrawablePadding(UiKit.dp(tv.getContext(), 6));
        tv.setGravity(Gravity.CENTER_VERTICAL);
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
                button.setEnabled(true);
                styleLike(button);
                showStats();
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
        int total = comments.size();
        for (JsonObject cm : comments) {
            total += Json.list(cm, "replies").size();
        }
        if (total != commentCount) {
            commentCount = total;
            showStats();
        }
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
        // Round send button, like the AI chat's.
        ImageView send = new ImageView(c);
        send.setImageResource(R.drawable.ic_chat_send_up);
        send.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        send.setScaleType(ImageView.ScaleType.CENTER);
        GradientDrawable sendBg = new GradientDrawable();
        sendBg.setShape(GradientDrawable.OVAL);
        sendBg.setColor(ContextCompat.getColor(c, R.color.traveller_navy));
        send.setBackground(sendBg);
        send.setContentDescription(getString(R.string.dc_post));
        send.setClickable(true);
        send.setFocusable(true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(UiKit.dp(c, 46), UiKit.dp(c, 46));
        slp.setMarginStart(UiKit.dp(c, 10));
        send.setLayoutParams(slp);
        send.setOnClickListener(v -> postComment(input, send));
        composer.addView(input);
        composer.addView(send);
        commentsCard.addView(composer);
    }

    /**
     * One comment or reply: avatar, name and time, the text, then thumbs up/down with counts,
     * Reply (top level only) and a trash icon on the traveller's own comments.
     */
    private void addComment(Context c, JsonObject cm, long myId, boolean isReply) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, isReply ? 10 : 12);
        if (isReply) {
            lp.setMarginStart(UiKit.dp(c, 46));
        }
        row.setLayoutParams(lp);

        String author = Json.str(cm, "user_name", "author_name", "author", "name");
        JsonObject user = Json.obj(cm, "user");
        String avatarUrl = Json.str(cm, "avatar_url", "user_avatar", "avatar");
        if (avatarUrl.isEmpty()) {
            avatarUrl = Json.str(user, "avatar_url", "avatar");
        }
        row.addView(avatar(c, author, avatarUrl, isReply ? 28 : 36));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        colLp.setMarginStart(UiKit.dp(c, 10));
        row.addView(col, colLp);

        // Name in bold, then the time in grey on the same line.
        android.text.SpannableStringBuilder head = new android.text.SpannableStringBuilder(author);
        head.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, head.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        head.setSpan(new android.text.style.ForegroundColorSpan(ContextCompat.getColor(c, R.color.traveller_text_dark)),
                0, head.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        String when = Json.str(cm, "created_at_human", "date");
        if (!when.isEmpty()) {
            head.append("  ·  ").append(when);
        }
        col.addView(UiKit.text(c, head, 13f, R.color.traveller_text_hint, false));
        TextView text = UiKit.text(c, Json.str(cm, "comment", "text", "content", "message"), 14f,
                R.color.traveller_text_dark, false);
        text.setPadding(0, UiKit.dp(c, 3), 0, 0);
        text.setLineSpacing(UiKit.dp(c, 2), 1f);
        col.addView(text);

        long commentId = Json.id(cm);
        String myReaction = Json.str(cm, "user_reaction");
        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, UiKit.dp(c, 4), 0, 0);
        actions.addView(action(c, R.drawable.ic_chat_thumbs_up, String.valueOf(Json.integer(cm, "likes_count")),
                "like".equals(myReaction), v -> react(commentId, "like")));
        actions.addView(action(c, R.drawable.ic_chat_thumbs_down, String.valueOf(Json.integer(cm, "dislikes_count")),
                "dislike".equals(myReaction), v -> react(commentId, "dislike")));
        if (!isReply) {
            actions.addView(action(c, 0, getString(R.string.ix_reply), false, v -> promptReply(commentId, author)));
        }
        if (Json.id(cm, "user_id") == myId && myId > 0) {
            View spacer = new View(c);
            actions.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
            ImageView delete = new ImageView(c);
            delete.setImageResource(R.drawable.ic_chat_trash);
            delete.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
            delete.setScaleType(ImageView.ScaleType.CENTER);
            delete.setContentDescription(getString(R.string.dc_delete_comment));
            UiKit.makeTappable(delete, v -> Pickers.confirm(c, getString(R.string.dc_delete_comment),
                    getString(R.string.dc_delete_comment_message), getString(R.string.dc_delete), true,
                    () -> deleteComment(commentId)));
            actions.addView(delete, new LinearLayout.LayoutParams(UiKit.dp(c, 32), UiKit.dp(c, 32)));
        }
        col.addView(actions);
        commentsCard.addView(row);
    }

    /** Photo avatar when there is one, else the first letter on a soft navy circle. */
    @NonNull
    private static View avatar(@NonNull Context c, @NonNull String name, @NonNull String url, int sizeDp) {
        int size = UiKit.dp(c, sizeDp);
        FrameLayout box = new FrameLayout(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(ContextCompat.getColor(c, R.color.app_icon_circle_bg));
        box.setBackground(circle);
        String initial = name.trim().isEmpty() ? "?" : name.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        TextView letter = UiKit.text(c, initial, sizeDp * 0.42f, R.color.traveller_navy, true);
        letter.setGravity(Gravity.CENTER);
        box.addView(letter, new FrameLayout.LayoutParams(size, size));
        String resolved = ApiClient.resolveMediaUrl(url);
        if (resolved != null && !resolved.isEmpty()) {
            ImageView photo = new ImageView(c);
            box.addView(photo, new FrameLayout.LayoutParams(size, size));
            com.bumptech.glide.Glide.with(c).load(resolved).circleCrop().into(photo);
        }
        return box;
    }

    /** Small tappable action: optional icon and a label, navy when it is the traveller's choice. */
    private TextView action(Context c, int icon, String label, boolean active, View.OnClickListener listener) {
        int color = active ? R.color.app_dialog_accent : R.color.traveller_text_hint;
        TextView tv = UiKit.text(c, label, 12.5f, color, active);
        if (icon != 0) {
            setStartIcon(tv, icon, color, 16);
            tv.setCompoundDrawablePadding(UiKit.dp(c, 5));
        }
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setMinHeight(UiKit.dp(c, 32));
        tv.setPadding(0, 0, UiKit.dp(c, 18), 0);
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

    private void postComment(EditText input, View send) {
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
