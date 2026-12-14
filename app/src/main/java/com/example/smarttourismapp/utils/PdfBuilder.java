package com.example.smarttourismapp.utils;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Lays text out on A4 pages with {@link PdfDocument}, flowing onto new pages as needed. Text is
 * drawn with the system fonts, so Khmer and French render the same as on screen. The colours are
 * fixed for print and do not follow the app's dark theme.
 *
 * <p>Call the block methods in reading order, then {@link #writeTo(OutputStream)} once.
 */
public final class PdfBuilder {

    private static final int PAGE_WIDTH = 595;   // A4 in PostScript points
    private static final int PAGE_HEIGHT = 842;
    private static final float MARGIN = 48f;
    private static final float FOOTER = 28f;

    private static final int NAVY = 0xFF003E83;
    private static final int DARK = 0xFF0F172A;
    private static final int MUTED = 0xFF475569;
    private static final int HINT = 0xFF94A3B8;
    private static final int RULE = 0xFFE2E8F0;

    private final PdfDocument document = new PdfDocument();
    private final String footerText;
    private final float contentWidth = PAGE_WIDTH - 2 * MARGIN;
    private final float bottom = PAGE_HEIGHT - MARGIN - FOOTER;

    @Nullable
    private PdfDocument.Page page;
    private Canvas canvas;
    private float y;
    private int pageNumber;
    private boolean written;

    /** @param footerText shown at the bottom left of every page, beside the page number. */
    public PdfBuilder(@NonNull String footerText) {
        this.footerText = footerText;
        newPage();
    }

    // ------------------------------------------------------------------ blocks

    public PdfBuilder title(@Nullable CharSequence text) {
        return block(text, 22f, NAVY, true, 4f);
    }

    public PdfBuilder subtitle(@Nullable CharSequence text) {
        return block(text, 11f, MUTED, false, 2f);
    }

    /** Section heading with a little room above it. */
    public PdfBuilder heading(@Nullable CharSequence text) {
        if (isBlank(text)) {
            return this;
        }
        space(14f);
        keepWithNext(15f, 60f);
        return block(text, 15f, NAVY, true, 6f);
    }

    public PdfBuilder subheading(@Nullable CharSequence text) {
        if (isBlank(text)) {
            return this;
        }
        keepWithNext(12.5f, 40f);
        return block(text, 12.5f, DARK, true, 2f);
    }

    /** Small bold accent line, such as a time of day above an activity. */
    public PdfBuilder label(@Nullable CharSequence text) {
        if (isBlank(text)) {
            return this;
        }
        // Room for the title and first line of what it labels, so a time never ends a page alone.
        keepWithNext(9.5f, 80f);
        return block(text, 9.5f, NAVY, true, 1f);
    }

    public PdfBuilder text(@Nullable CharSequence text) {
        return block(text, 10.5f, DARK, false, 3f);
    }

    public PdfBuilder muted(@Nullable CharSequence text) {
        return block(text, 9.5f, MUTED, false, 2f);
    }

    public PdfBuilder note(@Nullable CharSequence text) {
        return block(text, 8.5f, HINT, false, 2f);
    }

    public PdfBuilder bullet(@Nullable CharSequence text) {
        if (isBlank(text)) {
            return this;
        }
        TextPaint dot = paint(10.5f, DARK, false);
        StaticLayout layout = layout(text, dot, contentWidth - 14f, Layout.Alignment.ALIGN_NORMAL);
        ensureRoom(layout.getLineBottom(0));
        canvas.drawText("•", MARGIN + 2f, y + layout.getLineBaseline(0), dot);
        draw(layout, MARGIN + 14f);
        y += 3f;
        return this;
    }

    /** Label on the left, value on the right; {@code strong} for a total line. */
    public PdfBuilder row(@Nullable CharSequence label, @Nullable CharSequence value, boolean strong) {
        if (isBlank(label) && isBlank(value)) {
            return this;
        }
        float size = strong ? 12f : 10.5f;
        float half = contentWidth * 0.6f;
        StaticLayout left = layout(label == null ? "" : label, paint(size, strong ? DARK : MUTED, strong), half,
                Layout.Alignment.ALIGN_NORMAL);
        StaticLayout right = layout(value == null ? "" : value, paint(size, strong ? NAVY : DARK, true),
                contentWidth - half, Layout.Alignment.ALIGN_OPPOSITE);
        float height = Math.max(left.getHeight(), right.getHeight());
        ensureRoom(height);
        drawAt(left, MARGIN, y);
        drawAt(right, MARGIN + half, y);
        y += height + 4f;
        return this;
    }

    public PdfBuilder divider() {
        ensureRoom(12f);
        y += 5f;
        Paint p = new Paint();
        p.setColor(RULE);
        p.setStrokeWidth(0.8f);
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, p);
        y += 7f;
        return this;
    }

    public PdfBuilder space(float points) {
        if (y > MARGIN) {
            y = Math.min(y + points, bottom);
        }
        return this;
    }

    /** Finishes the document and writes it out. The builder cannot be used afterwards. */
    public void writeTo(@NonNull OutputStream out) throws IOException {
        if (written) {
            throw new IllegalStateException("PDF already written");
        }
        written = true;
        finishPage();
        try {
            document.writeTo(out);
        } finally {
            document.close();
        }
    }

    // ------------------------------------------------------------------ layout

    private PdfBuilder block(@Nullable CharSequence text, float size, int color, boolean bold, float after) {
        if (isBlank(text)) {
            return this;
        }
        draw(layout(text, paint(size, color, bold), contentWidth, Layout.Alignment.ALIGN_NORMAL), MARGIN);
        y += after;
        return this;
    }

    /** Draws {@code layout} at the cursor, splitting it between lines when it runs past the page. */
    private void draw(@NonNull StaticLayout layout, float x) {
        int line = 0;
        int lines = layout.getLineCount();
        while (line < lines) {
            float room = bottom - y;
            int last = line;
            float top = layout.getLineTop(line);
            while (last < lines && layout.getLineBottom(last) - top <= room) {
                last++;
            }
            if (last == line) {
                if (y > MARGIN) {
                    newPage();
                    continue;
                }
                last = line + 1; // a single line taller than a page: draw it anyway
            }
            float sliceBottom = layout.getLineBottom(last - 1);
            canvas.save();
            canvas.translate(x, y - top);
            canvas.clipRect(0, top, layout.getWidth(), sliceBottom);
            layout.draw(canvas);
            canvas.restore();
            y += sliceBottom - top;
            line = last;
        }
    }

    private void drawAt(@NonNull StaticLayout layout, float x, float atY) {
        canvas.save();
        canvas.translate(x, atY);
        layout.draw(canvas);
        canvas.restore();
    }

    /** Moves to a new page unless {@code needed} points (capped at a page) fit below the cursor. */
    private void ensureRoom(float needed) {
        if (y + needed > bottom && y > MARGIN) {
            newPage();
        }
    }

    /** Keeps a heading from being left alone at the bottom of a page. */
    private void keepWithNext(float size, float following) {
        ensureRoom(lineHeight(paint(size, DARK, true)) + following);
    }

    private void newPage() {
        finishPage();
        pageNumber++;
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create();
        page = document.startPage(info);
        canvas = page.getCanvas();
        canvas.drawColor(Color.WHITE);
        y = MARGIN;
    }

    private void finishPage() {
        if (page == null) {
            return;
        }
        TextPaint p = paint(8f, HINT, false);
        float baseline = PAGE_HEIGHT - MARGIN + 10f;
        Paint rule = new Paint();
        rule.setColor(RULE);
        rule.setStrokeWidth(0.6f);
        canvas.drawLine(MARGIN, baseline - 14f, PAGE_WIDTH - MARGIN, baseline - 14f, rule);
        canvas.drawText(footerText, MARGIN, baseline, p);
        String number = String.valueOf(pageNumber);
        canvas.drawText(number, PAGE_WIDTH - MARGIN - p.measureText(number), baseline, p);
        document.finishPage(page);
        page = null;
    }

    @NonNull
    private static StaticLayout layout(@NonNull CharSequence text, @NonNull TextPaint paint, float width,
                                       @NonNull Layout.Alignment alignment) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, Math.max(1, (int) width))
                .setAlignment(alignment)
                .setLineSpacing(1.5f, 1.08f)
                .setIncludePad(true)
                .build();
    }

    @NonNull
    private static TextPaint paint(float size, int color, boolean bold) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        return p;
    }

    private static float lineHeight(@NonNull TextPaint p) {
        return p.descent() - p.ascent();
    }

    private static boolean isBlank(@Nullable CharSequence text) {
        return text == null || text.toString().trim().isEmpty();
    }
}
