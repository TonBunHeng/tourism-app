package com.example.smarttourismapp.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.LeadingMarginSpan;
import android.text.style.LineBackgroundSpan;
import android.text.style.LineHeightSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders AI chat answers like the live web chat's MarkdownRenderer (angkorvers.vercel.app):
 * headings, dot bullets, "1." lists, quotes, rules, tables, dark code blocks, bold, italic,
 * strikethrough, purple inline code and underlined links.
 * The message text itself stays raw Markdown, so copy and history are unchanged.
 */
public final class ChatMarkdown {

    private static final Pattern HEADING = Pattern.compile("^(#{1,4})\\s+(.+)$");
    private static final Pattern BULLET = Pattern.compile("^\\s*[-*•]\\s+(.+)$");
    private static final Pattern NUMBERED = Pattern.compile("^\\s*(\\d+)\\.\\s+(.+)$");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s\\-:]+(\\|[\\s\\-:]+)+\\|$");
    private static final Pattern LINE_BREAK_TAG = Pattern.compile("(?i)[ \\t]*<br\\s*/?>[ \\t]*");
    private static final Pattern RULE = Pattern.compile("^(\\*{3,}|-{3,})$");

    private static final Pattern CODE = Pattern.compile("^`([^`]+)`");
    private static final Pattern BOLD = Pattern.compile("^(\\*\\*|__)(.+?)\\1");
    private static final Pattern STRIKE = Pattern.compile("^~~([^~]+)~~");
    private static final Pattern LINK = Pattern.compile("^\\[([^\\]]+)]\\(([^)]+)\\)");
    private static final Pattern ITALIC = Pattern.compile("^(\\*|_)([^*_]+)\\1");
    private static final Pattern SPECIAL = Pattern.compile("(\\*|_|`|\\[|~~)");

    /** Web: blocks are spaced by space-y-2 (8px); a blank line adds an h-1 spacer plus one more gap. */
    private static final float BLOCK_GAP_DP = 8f;
    private static final float BLANK_LINE_EXTRA_DP = 12f;

    private ChatMarkdown() {
    }

    /** True when the text has links, so the TextView needs a movement method. */
    public static boolean hasLinks(@NonNull CharSequence rendered) {
        return rendered instanceof Spanned
                && ((Spanned) rendered).getSpans(0, rendered.length(), URLSpan.class).length > 0;
    }

    @NonNull
    public static CharSequence render(@NonNull Context context, String markdown) {
        if (markdown == null || markdown.trim().isEmpty()) {
            return "";
        }
        Style style = new Style(context);
        SpannableStringBuilder out = new SpannableStringBuilder();
        List<Block> blocks = new ArrayList<>();
        String[] lines = markdown.replace("\r\n", "\n").split("\n", -1);

        int i = 0;
        while (i < lines.length) {
            String line = lines[i];
            String trimmed = line.trim();

            // Fenced code block: dark panel, light monospace text
            if (trimmed.startsWith("```")) {
                i++;
                StringBuilder code = new StringBuilder();
                while (i < lines.length && !lines[i].trim().startsWith("```")) {
                    if (code.length() > 0) {
                        code.append('\n');
                    }
                    code.append(lines[i]);
                    i++;
                }
                i++; // closing fence
                int start = out.length();
                out.append(code.length() == 0 ? " " : code);
                int end = out.length();
                out.setSpan(new TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(0.88f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.codeBlockText), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new CodeBlockSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                blocks.add(new Block(start, end, style.dp(4), style.dp(4)));
                continue;
            }

            // Table: rows of |a|b|; the row above a |---| separator is the header
            if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.length() > 1) {
                List<String[]> rows = new ArrayList<>();
                int headerIndex = -1;
                while (i < lines.length) {
                    String row = lines[i].trim();
                    if (!(row.startsWith("|") && row.endsWith("|") && row.length() > 1)) {
                        break;
                    }
                    i++;
                    if (TABLE_SEPARATOR.matcher(row).matches()) {
                        if (!rows.isEmpty()) {
                            headerIndex = rows.size() - 1;
                        }
                        continue;
                    }
                    rows.add(row.substring(1, row.length() - 1).split("\\|", -1));
                }
                for (int r = 0; r < rows.size(); r++) {
                    String[] cells = rows.get(r);
                    int start = out.length();
                    for (int c = 0; c < cells.length; c++) {
                        if (c > 0) {
                            int sepStart = out.length();
                            out.append("   │   ");
                            out.setSpan(new ForegroundColorSpan(style.border), sepStart, out.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        }
                        appendInline(out, cells[c].trim(), style);
                    }
                    int end = out.length();
                    out.setSpan(new RelativeSizeSpan(0.88f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (r == headerIndex) {
                        out.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        out.setSpan(new ForegroundColorSpan(style.strong), start, end,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    blocks.add(new Block(start, end, 0, style.dp(r == rows.size() - 1 ? BLOCK_GAP_DP : 6)));
                }
                continue;
            }

            Matcher heading = HEADING.matcher(trimmed);
            if (heading.matches()) {
                int level = heading.group(1).length();
                float size = level == 1 ? 1.38f : level == 2 ? 1.24f : level == 3 ? 1.1f : 1.03f;
                int start = out.length();
                appendInline(out, heading.group(2).trim(), style);
                int end = out.length();
                out.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(size), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(level == 4 ? style.body : style.strong), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (level == 1) {
                    // Web h1: a thin rule under the heading
                    out.setSpan(new UnderRuleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                Block headingBlock = new Block(start, end, style.dp(level <= 2 ? 8 : 4),
                        style.dp(level == 1 ? 12 : BLOCK_GAP_DP));
                headingBlock.ownsGapBefore = true;
                blocks.add(headingBlock);
                i++;
                continue;
            }

            if (line.startsWith("> ")) {
                int start = out.length();
                appendInline(out, trimmed.substring(1).trim(), style);
                int end = out.length();
                out.setSpan(new StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.quoteText), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new QuoteSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                blocks.add(new Block(start, end, style.dp(2), style.dp(BLOCK_GAP_DP + 2)));
                i++;
                continue;
            }

            if (RULE.matcher(trimmed).matches()) {
                int start = out.length();
                out.append(' ');
                out.setSpan(new HorizontalRuleSpan(style), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                // A short line, so the rule doesn't sit in a full text line of empty space.
                out.setSpan(new RelativeSizeSpan(0.5f), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                Block rule = new Block(start, out.length(), style.dp(4), style.dp(BLOCK_GAP_DP + 4));
                rule.ownsGapBefore = true;
                blocks.add(rule);
                i++;
                continue;
            }

            Matcher bullet = BULLET.matcher(line);
            if (bullet.matches()) {
                int start = out.length();
                appendInline(out, bullet.group(1).trim(), style);
                int end = out.length();
                out.setSpan(new DotSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                blocks.add(new Block(start, end, 0, style.dp(BLOCK_GAP_DP)));
                i++;
                continue;
            }

            Matcher numbered = NUMBERED.matcher(line);
            if (numbered.matches()) {
                int start = out.length();
                appendInline(out, numbered.group(2).trim(), style);
                int end = out.length();
                out.setSpan(new NumberSpan(numbered.group(1) + ".", style), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                blocks.add(new Block(start, end, 0, style.dp(BLOCK_GAP_DP)));
                i++;
                continue;
            }

            if (trimmed.isEmpty()) {
                // Web "spacer": a blank line widens the gap after the previous block.
                if (!blocks.isEmpty()) {
                    blocks.get(blocks.size() - 1).blankLines++;
                }
                i++;
                continue;
            }

            int start = out.length();
            appendInline(out, trimmed, style);
            blocks.add(new Block(start, out.length(), 0, style.dp(BLOCK_GAP_DP)));
            i++;
        }

        // Blocks are separated by newlines; spacing comes from the block spans, not blank lines.
        SpannableStringBuilder result = new SpannableStringBuilder();
        for (int b = 0; b < blocks.size(); b++) {
            Block block = blocks.get(b);
            int offset = result.length();
            result.append(out.subSequence(block.start, block.end));
            boolean last = b == blocks.size() - 1;
            if (!last) {
                result.append('\n');
            }
            int before = b == 0 ? 0 : block.spaceBefore;
            // A blank line widens the gap, unless the next block (rule, heading) brings its own.
            boolean nextOwnsGap = !last && blocks.get(b + 1).ownsGapBefore;
            int after = last ? 0 : block.spaceAfter
                    + (block.blankLines > 0 && !nextOwnsGap ? style.dp(BLANK_LINE_EXTRA_DP) : 0);
            if (before > 0 || after > 0) {
                result.setSpan(new BlockSpacingSpan(before, after), offset, result.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return result;
    }

    /** Inline code, bold, strikethrough, links and italic, in the web parser's order. */
    private static void appendInline(SpannableStringBuilder out, String text, Style style) {
        // The AI puts HTML line breaks in table cells; show them as real breaks, not "<br>".
        String remaining = LINE_BREAK_TAG.matcher(text).replaceAll("\n");
        while (!remaining.isEmpty()) {
            Matcher m = CODE.matcher(remaining);
            if (m.find()) {
                int start = out.length();
                out.append(' ').append(m.group(1)).append(' ');
                int end = out.length();
                out.setSpan(new TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(0.88f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(style.codeBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.codeInline), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                remaining = remaining.substring(m.end());
                continue;
            }
            m = BOLD.matcher(remaining);
            if (m.find()) {
                int start = out.length();
                appendInline(out, m.group(2), style);
                out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.strong), start, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                remaining = remaining.substring(m.end());
                continue;
            }
            m = STRIKE.matcher(remaining);
            if (m.find()) {
                int start = out.length();
                out.append(m.group(1));
                out.setSpan(new StrikethroughSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.strike), start, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                remaining = remaining.substring(m.end());
                continue;
            }
            m = LINK.matcher(remaining);
            if (m.find()) {
                int start = out.length();
                appendInline(out, m.group(1), style);
                String url = m.group(2).trim();
                if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("mailto:")) {
                    out.setSpan(new URLSpan(url), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                out.setSpan(new ForegroundColorSpan(style.link), start, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                remaining = remaining.substring(m.end());
                continue;
            }
            m = ITALIC.matcher(remaining);
            // "_" only opens italic at a word start, so snake_case words stay intact.
            if (m.find() && (m.group(1).equals("*") || isWordStart(out))) {
                int start = out.length();
                out.append(m.group(2));
                out.setSpan(new StyleSpan(Typeface.ITALIC), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(style.body), start, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                remaining = remaining.substring(m.end());
                continue;
            }
            Matcher next = SPECIAL.matcher(remaining);
            if (!next.find()) {
                out.append(remaining);
                return;
            }
            int at = next.start();
            if (at == 0) {
                out.append(remaining.charAt(0));
                remaining = remaining.substring(1);
            } else {
                out.append(remaining, 0, at);
                remaining = remaining.substring(at);
            }
        }
    }

    private static boolean isWordStart(SpannableStringBuilder out) {
        if (out.length() == 0) {
            return true;
        }
        char previous = out.charAt(out.length() - 1);
        return !Character.isLetterOrDigit(previous);
    }

    private static final class Block {
        final int start;
        final int end;
        final int spaceBefore;
        final int spaceAfter;
        int blankLines;
        boolean ownsGapBefore;

        Block(int start, int end, int spaceBefore, int spaceAfter) {
            this.start = start;
            this.end = end;
            this.spaceBefore = spaceBefore;
            this.spaceAfter = spaceAfter;
        }
    }

    private static final class Style {
        final float density;
        final int strong;
        final int body;
        final int link;
        final int codeBg;
        final int codeInline;
        final int codeBlockBg;
        final int codeBlockText;
        final int border;
        final int rule;
        final int bullet;
        final int number;
        final int strike;
        final int quoteBar;
        final int quoteBg;
        final int quoteText;

        Style(Context context) {
            density = context.getResources().getDisplayMetrics().density;
            strong = ContextCompat.getColor(context, R.color.aichat_text);
            body = ContextCompat.getColor(context, R.color.aichat_text_body);
            link = ContextCompat.getColor(context, R.color.aichat_link);
            codeBg = ContextCompat.getColor(context, R.color.aichat_code_bg);
            codeInline = ContextCompat.getColor(context, R.color.aichat_code_inline);
            codeBlockBg = ContextCompat.getColor(context, R.color.aichat_code_block_bg);
            codeBlockText = ContextCompat.getColor(context, R.color.aichat_code_block_text);
            border = ContextCompat.getColor(context, R.color.aichat_input_border);
            rule = ContextCompat.getColor(context, R.color.aichat_border);
            bullet = ContextCompat.getColor(context, R.color.aichat_bullet);
            number = ContextCompat.getColor(context, R.color.aichat_text_secondary);
            strike = ContextCompat.getColor(context, R.color.aichat_text_hint);
            quoteBar = ContextCompat.getColor(context, R.color.aichat_quote_bar);
            quoteBg = ContextCompat.getColor(context, R.color.aichat_quote_bg);
            quoteText = ContextCompat.getColor(context, R.color.aichat_icon);
        }

        int dp(float value) {
            return Math.round(value * density);
        }
    }

    /** Extra space above the first line and below the last line of a block. */
    private static final class BlockSpacingSpan implements LineHeightSpan {
        private final int before;
        private final int after;

        BlockSpacingSpan(int before, int after) {
            this.before = before;
            this.after = after;
        }

        @Override
        public void chooseHeight(CharSequence text, int start, int end, int spanstartv, int lineHeight,
                                 Paint.FontMetricsInt fm) {
            Spanned spanned = (Spanned) text;
            if (before > 0 && start == spanned.getSpanStart(this)) {
                fm.ascent -= before;
                fm.top -= before;
            }
            if (after > 0 && end == spanned.getSpanEnd(this)) {
                fm.descent += after;
                fm.bottom += after;
            }
        }
    }

    private static boolean isFirstLine(CharSequence text, Object span, int start) {
        return text instanceof Spanned && ((Spanned) text).getSpanStart(span) == start;
    }

    /** Web bullet: a 6px zinc-500 dot (pl-1, then an 8px gap before the text). */
    private static final class DotSpan implements LeadingMarginSpan {
        private final Style style;

        DotSpan(Style style) {
            this.style = style;
        }

        @Override
        public int getLeadingMargin(boolean first) {
            return style.dp(4 + 6 + 8);
        }

        @Override
        public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
                                      CharSequence text, int start, int end, boolean first, Layout layout) {
            if (!isFirstLine(text, this, start)) {
                return;
            }
            Paint.Style oldStyle = p.getStyle();
            int oldColor = p.getColor();
            p.setStyle(Paint.Style.FILL);
            p.setColor(style.bullet);
            float radius = style.dp(3);
            float cx = x + dir * (style.dp(4) + radius);
            c.drawCircle(cx, baseline - p.getTextSize() * 0.33f, radius, p);
            p.setColor(oldColor);
            p.setStyle(oldStyle);
        }
    }

    /** Web ordered item: "N." in small semibold zinc-700, at least 16px wide, then an 8px gap. */
    private static final class NumberSpan implements LeadingMarginSpan {
        private final String label;
        private final Style style;

        NumberSpan(String label, Style style) {
            this.label = label;
            this.style = style;
        }

        @Override
        public int getLeadingMargin(boolean first) {
            return style.dp(4 + (label.length() > 2 ? 22 : 16) + 8);
        }

        @Override
        public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
                                      CharSequence text, int start, int end, boolean first, Layout layout) {
            if (!isFirstLine(text, this, start)) {
                return;
            }
            int oldColor = p.getColor();
            float oldSize = p.getTextSize();
            Typeface oldTypeface = p.getTypeface();
            Paint.Align oldAlign = p.getTextAlign();
            p.setColor(style.number);
            p.setTextSize(oldSize * 0.83f);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextAlign(Paint.Align.LEFT);
            float left = dir > 0 ? x + style.dp(4) : x - getLeadingMargin(true) + style.dp(4);
            c.drawText(label, left, baseline, p);
            p.setTextAlign(oldAlign);
            p.setTypeface(oldTypeface);
            p.setTextSize(oldSize);
            p.setColor(oldColor);
        }
    }

    /** Web blockquote: 3px zinc-300 bar on the left, zinc-50 background, 14px inset. */
    private static final class QuoteSpan implements LeadingMarginSpan, LineBackgroundSpan {
        private final Style style;

        QuoteSpan(Style style) {
            this.style = style;
        }

        @Override
        public int getLeadingMargin(boolean first) {
            return style.dp(3 + 14);
        }

        @Override
        public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
                                      CharSequence text, int start, int end, boolean first, Layout layout) {
            Paint.Style oldStyle = p.getStyle();
            int oldColor = p.getColor();
            p.setStyle(Paint.Style.FILL);
            p.setColor(style.quoteBar);
            c.drawRect(x, top, x + dir * style.dp(3), bottom, p);
            p.setColor(oldColor);
            p.setStyle(oldStyle);
        }

        @Override
        public void drawBackground(@NonNull Canvas c, @NonNull Paint p, int left, int right, int top,
                                   int baseline, int bottom, @NonNull CharSequence text, int start, int end,
                                   int lineNumber) {
            int oldColor = p.getColor();
            p.setColor(style.quoteBg);
            c.drawRect(left, top, right, bottom, p);
            p.setColor(oldColor);
        }
    }

    /** Web code block: #0d1117 rounded panel behind the lines, with a 12px inset. */
    private static final class CodeBlockSpan implements LeadingMarginSpan, LineBackgroundSpan {
        private final Style style;

        CodeBlockSpan(Style style) {
            this.style = style;
        }

        @Override
        public int getLeadingMargin(boolean first) {
            return style.dp(12);
        }

        @Override
        public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
                                      CharSequence text, int start, int end, boolean first, Layout layout) {
        }

        @Override
        public void drawBackground(@NonNull Canvas c, @NonNull Paint p, int left, int right, int top,
                                   int baseline, int bottom, @NonNull CharSequence text, int start, int end,
                                   int lineNumber) {
            Spanned spanned = (Spanned) text;
            boolean firstLine = start <= spanned.getSpanStart(this);
            boolean lastLine = end >= spanned.getSpanEnd(this);
            int oldColor = p.getColor();
            p.setColor(style.codeBlockBg);
            float radius = style.dp(12);
            float pad = style.dp(6);
            RectF rect = new RectF(left, firstLine ? top - pad : top, right, lastLine ? bottom + pad : bottom);
            c.drawRect(rect.left, firstLine ? rect.top + radius : rect.top, rect.right,
                    lastLine ? rect.bottom - radius : rect.bottom, p);
            if (firstLine) {
                c.drawRoundRect(new RectF(rect.left, rect.top, rect.right, rect.top + 2 * radius), radius, radius, p);
            }
            if (lastLine) {
                c.drawRoundRect(new RectF(rect.left, rect.bottom - 2 * radius, rect.right, rect.bottom),
                        radius, radius, p);
            }
            p.setColor(oldColor);
        }
    }

    /** Web hr: a 1px zinc-200 line across the bubble. */
    private static final class HorizontalRuleSpan implements LineBackgroundSpan {
        private final Style style;

        HorizontalRuleSpan(Style style) {
            this.style = style;
        }

        @Override
        public void drawBackground(@NonNull Canvas c, @NonNull Paint p, int left, int right, int top,
                                   int baseline, int bottom, @NonNull CharSequence text, int start, int end,
                                   int lineNumber) {
            int oldColor = p.getColor();
            p.setColor(style.rule);
            float y = (top + bottom) / 2f;
            c.drawRect(left, y, right, y + Math.max(1f, style.density), p);
            p.setColor(oldColor);
        }
    }

    /** Web h1: thin zinc-200 border under the heading. */
    private static final class UnderRuleSpan implements LineBackgroundSpan {
        private final Style style;

        UnderRuleSpan(Style style) {
            this.style = style;
        }

        @Override
        public void drawBackground(@NonNull Canvas c, @NonNull Paint p, int left, int right, int top,
                                   int baseline, int bottom, @NonNull CharSequence text, int start, int end,
                                   int lineNumber) {
            Spanned spanned = (Spanned) text;
            if (end < spanned.getSpanEnd(this)) {
                return;
            }
            int oldColor = p.getColor();
            p.setColor(style.rule);
            float y = baseline + p.descent() + style.dp(4);
            c.drawRect(left, y, right, y + Math.max(1f, style.density), p);
            p.setColor(oldColor);
        }
    }
}
