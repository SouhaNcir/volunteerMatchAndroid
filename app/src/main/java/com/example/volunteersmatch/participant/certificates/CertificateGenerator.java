package com.example.volunteersmatch.participant.certificates;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.core.content.res.ResourcesCompat;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.models.Registration;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Draws a one-page A4 volunteering certificate with android.graphics.pdf (no library needed). */
public final class CertificateGenerator {
    private CertificateGenerator() {}

    private static final int W = 595;   // A4 at 72 dpi
    private static final int H = 842;
    private static final int MARGIN = 64;

    private static final int PINK = 0xFFFF0066;
    private static final int LIME = 0xFFA8EA16;
    private static final int BLUE = 0xFF3366FF;
    private static final int CREAM = 0xFFFFFEF3;
    private static final int INK = 0xFF252525;
    private static final int GRAY = 0xFF6B6B6B;

    public static void write(Context ctx, Registration r, OutputStream out) throws IOException {
        PdfDocument doc = new PdfDocument();
        try {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, 1).create();
            PdfDocument.Page page = doc.startPage(info);
            draw(ctx, r, page.getCanvas());
            doc.finishPage(page);
            doc.writeTo(out);
        } finally {
            doc.close();
        }
    }

    private static void draw(Context ctx, Registration r, Canvas c) {
        Typeface serif = ResourcesCompat.getFont(ctx, R.font.dm_serif_display);
        Typeface sans = ResourcesCompat.getFont(ctx, R.font.dm_sans_regular);
        Typeface sansBold = ResourcesCompat.getFont(ctx, R.font.dm_sans_bold);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Background + top bar
        p.setColor(CREAM);
        c.drawRect(0, 0, W, H, p);
        p.setColor(PINK);
        c.drawRect(0, 0, W, 18, p);

        // Frame
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(INK);
        c.drawRoundRect(new RectF(32, 48, W - 32, H - 40), 20, 20, p);
        p.setStyle(Paint.Style.FILL);

        float y = 96;
        y = drawCentered(c, "VOLUNTEERSMATCH", paint(sansBold, 12, BLUE), y) + 28;
        y = drawCentered(c, "Certificate of\nVolunteering", paint(serif, 40, INK), y) + 36;

        y = drawCentered(c, "This certifies that", paint(sans, 14, GRAY), y) + 12;
        String name = r.participantName == null ? "" : r.participantName;
        y = drawCentered(c, name, paint(serif, 32, PINK), y) + 20;

        y = drawCentered(c, "has volunteered at", paint(sans, 14, GRAY), y) + 12;
        y = drawCentered(c, r.eventTitle == null ? "" : r.eventTitle, paint(serif, 26, INK), y) + 12;
        y = drawCentered(c, "organized by " + (r.associationName == null ? "" : r.associationName),
                paint(sansBold, 14, BLUE), y) + 20;

        y = drawCentered(c, DateUtils.fullDate(r.eventStartAt), paint(sans, 14, INK), y) + 4;
        y = drawCentered(c, DateUtils.timeRange(r.eventStartAt, r.eventEndAt), paint(sans, 14, INK), y) + 36;

        // Hours box
        float boxTop = y;
        p.setColor(LIME);
        c.drawRoundRect(new RectF(MARGIN + 60, boxTop, W - MARGIN - 60, boxTop + 110), 16, 16, p);
        drawCentered(c, EventUi.formatHours(r.validatedHours), paint(serif, 44, INK), boxTop + 14);
        drawCentered(c, "validated volunteer hours", paint(sansBold, 13, INK), boxTop + 74);

        // Footer
        String issued = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(new Date());
        float fy = H - 150;
        fy = drawCentered(c, "Issued on " + issued, paint(sans, 12, GRAY), fy) + 4;
        fy = drawCentered(c, "Certificate ID: " + r.id, paint(sans, 10, GRAY), fy) + 16;
        drawCentered(c, "Small actions. Big impact.", paint(serif, 18, INK), fy);
    }

    private static TextPaint paint(Typeface tf, float size, int color) {
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        if (tf != null) tp.setTypeface(tf);
        tp.setTextSize(size);
        tp.setColor(color);
        return tp;
    }

    /** Draws centered, wrapped text starting at y. Returns the y just below it. */
    private static float drawCentered(Canvas c, String text, TextPaint tp, float y) {
        int width = W - 2 * MARGIN;
        StaticLayout layout = StaticLayout.Builder.obtain(text, 0, text.length(), tp, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build();
        c.save();
        c.translate(MARGIN, y);
        layout.draw(c);
        c.restore();
        return y + layout.getHeight();
    }
}