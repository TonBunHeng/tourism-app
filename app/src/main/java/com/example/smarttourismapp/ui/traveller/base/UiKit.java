package com.example.smarttourismapp.ui.traveller.base;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.google.android.material.button.MaterialButton;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Builds the small, repeated pieces of the traveller feature screens in code (cards, rows,
 * pills, inputs, buttons) with the app's existing colors and drawables, so every screen
 * looks like the hand-written ones and follows light/dark theme.
 */
public final class UiKit {

    public enum Tone { NEUTRAL, INFO, SUCCESS, WARNING, DANGER }

    private static final LruCache<String, Bitmap> VIDEO_THUMB_CACHE = new LruCache<>(24);
    private static final ExecutorService VIDEO_THUMB_EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private UiKit() {
    }

    public static int dp(@NonNull Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static int color(@NonNull Context c, @ColorRes int res) {
        return ContextCompat.getColor(c, res);
    }

    private static LinearLayout.LayoutParams matchWrap(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    /** White rounded card that stacks its children vertically. */
    @NonNull
    public static LinearLayout card(@NonNull Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_profile_card);
        int pad = dp(c, 16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = matchWrap(0);
        lp.bottomMargin = dp(c, 12);
        card.setLayoutParams(lp);
        return card;
    }

    @NonNull
    public static TextView title(@NonNull Context c, @Nullable CharSequence text) {
        TextView tv = text(c, text, 20f, R.color.traveller_text_dark, true);
        tv.setLayoutParams(matchWrap(0));
        return tv;
    }

    @NonNull
    public static TextView sectionTitle(@NonNull Context c, @Nullable CharSequence text) {
        TextView tv = text(c, text, 15.5f, R.color.traveller_text_dark, true);
        LinearLayout.LayoutParams lp = matchWrap(0);
        lp.bottomMargin = dp(c, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    @NonNull
    public static TextView body(@NonNull Context c, @Nullable CharSequence text) {
        TextView tv = text(c, text, 13.5f, R.color.traveller_text_muted, false);
        tv.setLineSpacing(dp(c, 3), 1f);
        tv.setLayoutParams(matchWrap(dp(c, 4)));
        return tv;
    }

    @NonNull
    public static TextView caption(@NonNull Context c, @Nullable CharSequence text) {
        TextView tv = text(c, text, 12f, R.color.traveller_text_hint, false);
        tv.setLayoutParams(matchWrap(dp(c, 2)));
        return tv;
    }

    @NonNull
    public static TextView text(@NonNull Context c, @Nullable CharSequence text, float sizeSp,
                                @ColorRes int colorRes, boolean bold) {
        TextView tv = new TextView(c);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color(c, colorRes));
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return tv;
    }

    /** "Label ........ value" row; skipped by callers when the value is empty. */
    @NonNull
    public static LinearLayout infoRow(@NonNull Context c, @NonNull CharSequence label, @Nullable CharSequence value) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(matchWrap(dp(c, 8)));

        TextView tvLabel = text(c, label, 13f, R.color.traveller_text_muted, false);
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvValue = text(c, value, 13.5f, R.color.traveller_text_dark, true);
        tvValue.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f);
        vlp.setMarginStart(dp(c, 12));
        tvValue.setLayoutParams(vlp);
        row.addView(tvLabel);
        row.addView(tvValue);
        return row;
    }

    /** Adds an info row only when the value is present. */
    public static void addInfo(@NonNull ViewGroup parent, @NonNull CharSequence label, @Nullable CharSequence value) {
        if (value != null && value.length() > 0) {
            parent.addView(infoRow(parent.getContext(), label, value));
        }
    }

    /** Adds a tappable info row, its value shown as a link, only when the value is present. */
    public static void addLinkInfo(@NonNull ViewGroup parent, @NonNull CharSequence label,
                                   @Nullable CharSequence value, @NonNull View.OnClickListener listener) {
        if (value == null || value.length() == 0) {
            return;
        }
        LinearLayout row = infoRow(parent.getContext(), label, value);
        TextView tvValue = (TextView) row.getChildAt(1);
        tvValue.setTextColor(color(parent.getContext(), R.color.primary));
        tvValue.setPaintFlags(tvValue.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        makeTappable(row, listener);
        parent.addView(row);
    }

    @NonNull
    public static View divider(@NonNull Context c) {
        View v = new View(c);
        v.setBackgroundColor(color(c, R.color.app_divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.topMargin = dp(c, 12);
        lp.bottomMargin = dp(c, 4);
        v.setLayoutParams(lp);
        return v;
    }

    /** Small rounded status/tag pill. */
    @NonNull
    public static TextView pill(@NonNull Context c, @Nullable CharSequence text, @NonNull Tone tone) {
        TextView tv = text(c, text, 11f, R.color.traveller_tag_text, true);
        tv.setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3));
        stylePill(tv, tone);
        return tv;
    }

    /** Applies the tone's background and text color to an existing pill view. */
    public static void stylePill(@NonNull TextView tv, @NonNull Tone tone) {
        Context c = tv.getContext();
        int bg;
        int fg;
        switch (tone) {
            case INFO:
                bg = R.color.traveller_tag_highlight_bg;
                fg = R.color.traveller_tag_highlight_text;
                break;
            case SUCCESS:
                bg = R.color.traveller_tag_green_bg;
                fg = R.color.traveller_tag_green_text;
                break;
            case WARNING:
                bg = R.color.app_soft_blue_bg;
                fg = R.color.warning;
                break;
            case DANGER:
                bg = R.color.app_danger_bg;
                fg = R.color.app_danger;
                break;
            case NEUTRAL:
            default:
                bg = R.color.traveller_tag_bg;
                fg = R.color.traveller_tag_text;
                break;
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(c, 12));
        shape.setColor(color(c, bg));
        tv.setBackground(shape);
        tv.setTextColor(color(c, fg));
    }

    /** Maps booking/payment/trip statuses to a pill tone. */
    @NonNull
    public static Tone toneFor(@Nullable String status) {
        String s = status == null ? "" : status.toLowerCase(Locale.US);
        if (s.contains("cancel") || s.contains("reject") || s.contains("fail") || s.contains("expired")
                || s.contains("declin")) {
            return Tone.DANGER;
        }
        if (s.contains("confirm") || s.contains("complete") || s.equals("paid") || s.contains("success")
                || s.contains("approved") || s.contains("verified") || s.contains("unlocked")) {
            return Tone.SUCCESS;
        }
        if (s.contains("pending") || s.contains("await") || s.contains("refund") || s.contains("partial")
                || s.contains("unpaid") || s.contains("processing")) {
            return Tone.WARNING;
        }
        if (s.contains("planning") || s.contains("upcoming") || s.contains("active")) {
            return Tone.INFO;
        }
        return Tone.NEUTRAL;
    }

    /** Horizontal row that wraps pills/tags (simple left-to-right flow, scrolls if long). */
    @NonNull
    public static LinearLayout pillRow(@NonNull Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(matchWrap(dp(c, 8)));
        return row;
    }

    public static void addPill(@NonNull LinearLayout row, @Nullable CharSequence text, @NonNull Tone tone) {
        if (text == null || text.length() == 0) {
            return;
        }
        TextView pill = pill(row.getContext(), text, tone);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(row.getContext(), 6));
        pill.setLayoutParams(lp);
        row.addView(pill);
    }

    @NonNull
    public static MaterialButton button(@NonNull Context c, @NonNull CharSequence text, boolean primary) {
        MaterialButton b = primary
                ? new MaterialButton(c)
                : new MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14f);
        b.setCornerRadius(dp(c, 14));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setMinHeight(dp(c, 48));
        if (primary) {
            b.setBackgroundTintList(ColorStateList.valueOf(color(c, R.color.traveller_navy)));
            b.setTextColor(Color.WHITE);
        } else {
            b.setTextColor(color(c, R.color.app_dialog_accent));
            b.setStrokeColor(ColorStateList.valueOf(color(c, R.color.app_dialog_accent)));
            b.setStrokeWidth(dp(c, 1));
        }
        b.setLayoutParams(matchWrap(dp(c, 10)));
        return b;
    }

    @NonNull
    public static MaterialButton dangerButton(@NonNull Context c, @NonNull CharSequence text) {
        MaterialButton b = button(c, text, false);
        int danger = color(c, R.color.app_danger);
        b.setTextColor(danger);
        b.setStrokeColor(ColorStateList.valueOf(danger));
        return b;
    }

    /** Field label shown above an input. */
    @NonNull
    public static TextView label(@NonNull Context c, @NonNull CharSequence text) {
        TextView tv = text(c, text, 13f, R.color.traveller_text_dark, true);
        LinearLayout.LayoutParams lp = matchWrap(dp(c, 14));
        lp.bottomMargin = dp(c, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    /** Text input styled like the edit-profile fields. */
    @NonNull
    public static EditText input(@NonNull Context c, @Nullable CharSequence hint, int inputType) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setInputType(inputType);
        et.setBackgroundResource(R.drawable.bg_edit_input_box);
        et.setTextColor(color(c, R.color.traveller_text_dark));
        et.setHintTextColor(color(c, R.color.traveller_text_hint));
        et.setTextSize(14.5f);
        int padH = dp(c, 14);
        int padV = dp(c, 12);
        et.setPadding(padH, padV, padH, padV);
        boolean multiline = (inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        if (multiline) {
            et.setMinLines(3);
            et.setGravity(Gravity.TOP | Gravity.START);
        } else {
            et.setSingleLine(true);
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            et.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        et.setLayoutParams(matchWrap(0));
        return et;
    }

    /** Read-only, tappable field (date/time/choice pickers) styled like an input. */
    @NonNull
    public static TextView selector(@NonNull Context c, @Nullable CharSequence value) {
        TextView tv = text(c, value, 14.5f, R.color.traveller_text_dark, false);
        tv.setBackgroundResource(R.drawable.bg_edit_input_box);
        int padH = dp(c, 14);
        int padV = dp(c, 13);
        tv.setPadding(padH, padV, padH, padV);
        tv.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_chevron_down, 0);
        tv.setCompoundDrawablePadding(dp(c, 8));
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(color(c, R.color.traveller_text_hint)));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setMaxLines(2);
        tv.setLayoutParams(matchWrap(0));
        return tv;
    }

    /** Full-width image, rounded via the card clip. */
    @NonNull
    public static ImageView heroImage(@NonNull Context c, @Nullable String url, int heightDp) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
        iv.setClipToOutline(true);
        iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(c, 18));
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp));
        lp.bottomMargin = dp(c, 14);
        iv.setLayoutParams(lp);
        loadImage(iv, url);
        return iv;
    }

    public static void loadImage(@NonNull ImageView target, @Nullable String url) {
        String resolved = ApiClient.resolveMediaUrl(url);
        target.setTag(R.id.tag_video_thumb_url, resolved);
        if (resolved == null) {
            target.setImageResource(R.drawable.img_angkor_wat);
            return;
        }
        if (isVideoUrl(resolved)) {
            loadVideoThumb(target, resolved);
            return;
        }
        Glide.with(target.getContext())
                .load(resolved)
                .placeholder(R.drawable.bg_shimmer_image_placeholder)
                .error(R.drawable.img_angkor_wat)
                .centerCrop()
                .into(target);
    }

    private static boolean isVideoUrl(@NonNull String url) {
        String lower = url.toLowerCase(Locale.US);
        int q = lower.indexOf('?');
        if (q >= 0) {
            lower = lower.substring(0, q);
        }
        return lower.endsWith(".mp4")
                || lower.endsWith(".mov")
                || lower.endsWith(".webm")
                || lower.endsWith(".m4v")
                || lower.endsWith("/media");
    }

    private static void loadVideoThumb(@NonNull ImageView target, @NonNull String resolvedUrl) {
        Bitmap cached = VIDEO_THUMB_CACHE.get(resolvedUrl);
        if (cached != null && !cached.isRecycled()) {
            target.setScaleType(ImageView.ScaleType.CENTER_CROP);
            target.setImageBitmap(cached);
            return;
        }
        target.setImageResource(R.drawable.bg_shimmer_image_placeholder);
        File cacheDir = new File(target.getContext().getApplicationContext().getCacheDir(), "video_thumbs");
        VIDEO_THUMB_EXECUTOR.execute(() -> {
            Bitmap frame = videoFrame(resolvedUrl, cacheDir);
            if (frame != null) {
                VIDEO_THUMB_CACHE.put(resolvedUrl, frame);
            }
            final Bitmap result = frame;
            MAIN_HANDLER.post(() -> {
                Object currentTag = target.getTag(R.id.tag_video_thumb_url);
                if (!resolvedUrl.equals(currentTag)) {
                    return;
                }
                if (result != null && !result.isRecycled()) {
                    target.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    target.setImageBitmap(result);
                } else {
                    target.setImageResource(R.drawable.img_angkor_wat);
                }
            });
        });
    }

    /** Videos larger than this are not downloaded just for a thumbnail. */
    private static final long VIDEO_THUMB_MAX_DOWNLOAD = 40L * 1024 * 1024;
    /** Thumbnails are kept this wide; a list cell is under 100dp. */
    private static final int VIDEO_THUMB_WIDTH = 480;

    /**
     * A still from a video, from the disk cache when there is one. Streaming the frame works when
     * the file's index (moov) comes first; when it is at the end and the server cannot serve byte
     * ranges (php artisan serve), streaming fails, so the video is downloaded once to read it.
     * The frame is saved as a JPEG either way, so each video is only read once.
     */
    @Nullable
    private static Bitmap videoFrame(@NonNull String url, @NonNull File cacheDir) {
        String key = Integer.toHexString(url.hashCode());
        File jpeg = new File(cacheDir, key + ".jpg");
        if (jpeg.isFile()) {
            Bitmap saved = BitmapFactory.decodeFile(jpeg.getAbsolutePath());
            if (saved != null) {
                return saved;
            }
        }
        Bitmap frame = null;
        MediaMetadataRetriever streamed = new MediaMetadataRetriever();
        try {
            streamed.setDataSource(url, new HashMap<>());
            frame = grabFrame(streamed);
        } catch (Exception e) {
            android.util.Log.d("UiKit", "Streaming video thumbnail failed, downloading: " + e.getMessage());
        } finally {
            releaseQuietly(streamed);
        }
        if (frame == null) {
            frame = frameFromDownload(url, new File(cacheDir, key + "-" + Thread.currentThread().getId() + ".part"));
        }
        if (frame == null) {
            return null;
        }
        frame = scaleToWidth(frame, VIDEO_THUMB_WIDTH);
        if (cacheDir.isDirectory() || cacheDir.mkdirs()) {
            try (FileOutputStream out = new FileOutputStream(jpeg)) {
                frame.compress(Bitmap.CompressFormat.JPEG, 85, out);
            } catch (Exception ignored) {
                // Only the disk copy is lost; the frame is still shown and kept in memory.
            }
        }
        return frame;
    }

    @Nullable
    private static Bitmap frameFromDownload(@NonNull String url, @NonNull File part) {
        File dir = part.getParentFile();
        if (dir == null || (!dir.isDirectory() && !dir.mkdirs())) {
            return null;
        }
        HttpURLConnection conn = null;
        MediaMetadataRetriever local = new MediaMetadataRetriever();
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(20_000);
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK
                    || conn.getContentLengthLong() > VIDEO_THUMB_MAX_DOWNLOAD) {
                return null;
            }
            long total = 0;
            try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > VIDEO_THUMB_MAX_DOWNLOAD) {
                        return null;
                    }
                    out.write(buf, 0, n);
                }
            }
            local.setDataSource(part.getAbsolutePath());
            return grabFrame(local);
        } catch (Exception e) {
            android.util.Log.w("UiKit", "Video thumbnail download failed: " + e.getMessage());
            return null;
        } finally {
            releaseQuietly(local);
            if (conn != null) {
                conn.disconnect();
            }
            //noinspection ResultOfMethodCallIgnored
            part.delete();
        }
    }

    /** A frame one second in (past black intros), else the first one. */
    @Nullable
    private static Bitmap grabFrame(@NonNull MediaMetadataRetriever retriever) {
        Bitmap frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
        return frame != null ? frame : retriever.getFrameAtTime(0L);
    }

    @NonNull
    private static Bitmap scaleToWidth(@NonNull Bitmap frame, int width) {
        if (frame.getWidth() <= width) {
            return frame;
        }
        int height = Math.max(1, Math.round(frame.getHeight() * (width / (float) frame.getWidth())));
        Bitmap scaled = Bitmap.createScaledBitmap(frame, width, height, true);
        if (scaled != frame) {
            frame.recycle();
        }
        return scaled;
    }

    private static void releaseQuietly(@NonNull MediaMetadataRetriever retriever) {
        try {
            retriever.release();
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ grouped rows
    // The Settings / Privacy & Security look built in code: a small capital label above a white
    // card of rows, each row an icon circle, a title over its description, and an optional
    // control on the right.

    /** Small capital label above a group card. {@code spaced} adds the gap after a previous group. */
    @NonNull
    public static TextView groupLabel(@NonNull Context c, @NonNull CharSequence text, boolean spaced) {
        TextView tv = text(c, text, 11.5f, R.color.notif_section_label, true);
        tv.setAllCaps(true);
        tv.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(c, 4));
        lp.topMargin = dp(c, spaced ? 22 : 4);
        lp.bottomMargin = dp(c, 10);
        tv.setLayoutParams(lp);
        return tv;
    }

    /** White rounded card holding rows; rows bring their own padding. */
    @NonNull
    public static LinearLayout groupCard(@NonNull Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_profile_card);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    /** Divider between rows, starting under the text (past the icon). */
    @NonNull
    public static View groupDivider(@NonNull Context c) {
        View v = new View(c);
        v.setBackgroundColor(color(c, R.color.app_divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.setMarginStart(dp(c, 70));
        v.setLayoutParams(lp);
        return v;
    }

    /**
     * Icon circle, then title over description (description hidden when empty). Append a control
     * (switch, value, pill) to the returned row for the right-hand side.
     */
    @NonNull
    public static LinearLayout iconRow(@NonNull Context c, int icon, @NonNull CharSequence title,
                                       @Nullable CharSequence hint, boolean danger) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(c, 16);
        row.setPadding(pad, dp(c, 14), pad, dp(c, 14));

        android.widget.FrameLayout circle = new android.widget.FrameLayout(c);
        circle.setBackgroundResource(danger ? R.drawable.bg_biz_avatar_soft_red : R.drawable.bg_profile_icon_circle);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(color(c, danger ? R.color.app_danger : R.color.traveller_navy)));
        circle.addView(iv, new android.widget.FrameLayout.LayoutParams(dp(c, 20), dp(c, 20), Gravity.CENTER));
        row.addView(circle, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(c, title, 14.5f, R.color.traveller_text_dark, true));
        if (hint != null && hint.length() > 0) {
            TextView h = text(c, hint, 12f, R.color.traveller_text_hint, false);
            h.setPadding(0, dp(c, 2), 0, 0);
            texts.addView(h);
        }
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(c, 14));
        tlp.setMarginEnd(dp(c, 10));
        row.addView(texts, tlp);
        return row;
    }

    /** Tinted circle with an icon at half its size (navy, or red for {@code danger}). */
    @NonNull
    public static android.widget.FrameLayout iconCircle(@NonNull Context c, int icon, int sizeDp, boolean danger) {
        android.widget.FrameLayout circle = new android.widget.FrameLayout(c);
        circle.setBackgroundResource(danger ? R.drawable.bg_biz_avatar_soft_red : R.drawable.bg_profile_icon_circle);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(color(c, danger ? R.color.app_danger : R.color.traveller_navy)));
        int iconSize = dp(c, Math.round(sizeDp / 2f));
        circle.addView(iv, new android.widget.FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        circle.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return circle;
    }

    /** Solid rounded background in one of the app colors. */
    @NonNull
    public static GradientDrawable rounded(@NonNull Context c, @ColorRes int colorRes, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color(c, colorRes));
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    /** Ripple for a tappable row. */
    public static void makeTappable(@NonNull View row, @NonNull View.OnClickListener listener) {
        android.util.TypedValue ripple = new android.util.TypedValue();
        row.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        row.setOnClickListener(listener);
    }

    /** Trailing chevron for rows that open something. */
    @NonNull
    public static ImageView chevron(@NonNull Context c) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(R.drawable.ic_chevron_right);
        iv.setImageTintList(ColorStateList.valueOf(color(c, R.color.notif_chevron_color)));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16)));
        return iv;
    }

    /** Filter chip used in list headers. */
    @NonNull
    public static TextView chip(@NonNull Context c, @NonNull CharSequence text, boolean selected) {
        TextView tv = text(c, text, 13f, R.color.traveller_text_dark, true);
        tv.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(c, 8));
        tv.setLayoutParams(lp);
        setChipSelected(tv, selected);
        return tv;
    }

    public static void setChipSelected(@NonNull TextView chip, boolean selected) {
        Context c = chip.getContext();
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chip.setTextColor(selected ? Color.WHITE : color(c, R.color.traveller_text_dark));
    }

    /** Renders {@code content} as a QR code bitmap, or null when it cannot be encoded. */
    @Nullable
    public static Bitmap qrBitmap(@Nullable String content, int sizePx) {
        if (content == null || content.isEmpty()) {
            return null;
        }
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            int w = matrix.getWidth();
            int h = matrix.getHeight();
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                int offset = y * w;
                for (int x = 0; x < w; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            bmp.setPixels(pixels, 0, w, 0, 0, w, h);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    /** Star string such as "★★★★☆". */
    @NonNull
    public static String stars(double rating) {
        int full = (int) Math.round(Math.max(0, Math.min(5, rating)));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            sb.append(i < full ? '★' : '☆');
        }
        return sb.toString();
    }
}
