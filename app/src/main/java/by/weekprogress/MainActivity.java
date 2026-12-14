package by.weekprogress;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(10, 17, 19);
    private static final int PANEL = Color.rgb(21, 31, 33);
    private static final int PANEL_ALT = Color.rgb(27, 39, 41);
    private static final int MINT = Color.rgb(104, 225, 190);
    private static final int TEXT = Color.rgb(239, 246, 243);
    private static final int MUTED = Color.rgb(147, 168, 161);
    private static final long MINUTE = 60_000L;
    private static final long DAY_TOTAL = 700L * MINUTE;
    private static final long WEEK_TOTAL = 5L * DAY_TOTAL;

    private final Handler handler = new Handler();
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateUi(System.currentTimeMillis());
            handler.postDelayed(this, 1000L);
        }
    };

    private RingView ring;
    private DaysView days;
    private TextView status;
    private TextView counted;
    private TextView remaining;
    private TextView today;
    private TextView footer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(24), dp(22), dp(28));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        TextView eyebrow = text("ТВОЯ РАБОЧАЯ НЕДЕЛЯ", 12, MUTED, true);
        eyebrow.setLetterSpacing(0.13f);
        page.addView(eyebrow);

        TextView heading = text("Прогресс недели", 29, TEXT, true);
        LinearLayout.LayoutParams headingLp = params(-1, -2);
        headingLp.topMargin = dp(7);
        page.addView(heading, headingLp);

        TextView subtitle = text("От понедельника 06:30 до пятницы 19:10", 14, MUTED, false);
        LinearLayout.LayoutParams subLp = params(-1, -2);
        subLp.topMargin = dp(5);
        page.addView(subtitle, subLp);

        LinearLayout hero = panel();
        LinearLayout.LayoutParams heroLp = params(-1, -2);
        heroLp.topMargin = dp(22);
        page.addView(hero, heroLp);

        ring = new RingView();
        hero.addView(ring, new LinearLayout.LayoutParams(-1, dp(258)));

        status = text("Считаем время недели…", 14, MINT, true);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), 0, dp(12), dp(19));
        hero.addView(status, params(-1, -2));

        LinearLayout statRow = new LinearLayout(this);
        statRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams statRowLp = params(-1, -2);
        statRowLp.topMargin = dp(15);
        page.addView(statRow, statRowLp);

        LinearLayout leftCard = statCard("УЖЕ ЗАСЧИТАНО");
        counted = (TextView) leftCard.getChildAt(1);
        LinearLayout rightCard = statCard("ОСТАЛОСЬ");
        remaining = (TextView) rightCard.getChildAt(1);

        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1f);
        half.rightMargin = dp(7);
        statRow.addView(leftCard, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, -2, 1f);
        half2.leftMargin = dp(7);
        statRow.addView(rightCard, half2);

        LinearLayout dayPanel = panel();
        LinearLayout.LayoutParams dayPanelLp = params(-1, -2);
        dayPanelLp.topMargin = dp(15);
        page.addView(dayPanel, dayPanelLp);

        TextView daysTitle = text("КАК ИДЁТ НЕДЕЛЯ", 12, MUTED, true);
        daysTitle.setLetterSpacing(0.10f);
        dayPanel.addView(daysTitle, withMargins(-1, -2, dp(17), dp(16), dp(17), 0));

        days = new DaysView();
        dayPanel.addView(days, withMargins(-1, dp(57), dp(17), dp(8), dp(17), dp(16)));

        LinearLayout todayPanel = panel();
        LinearLayout.LayoutParams todayPanelLp = params(-1, -2);
        todayPanelLp.topMargin = dp(15);
        page.addView(todayPanel, todayPanelLp);

        TextView todayTitle = text("ГРАФИК ЗАЧЁТА", 12, MUTED, true);
        todayTitle.setLetterSpacing(0.10f);
        todayPanel.addView(todayTitle, withMargins(-1, -2, dp(17), dp(15), dp(17), 0));

        today = text("06:30–13:00   ·   14:00–19:10", 15, TEXT, true);
        todayPanel.addView(today, withMargins(-1, -2, dp(17), 0, dp(17), dp(7)));

        TextView breakInfo = text("Обед 13:00–14:00 не засчитывается. Ночью и в выходные процент не меняется.", 13, MUTED, false);
        breakInfo.setLineSpacing(dp(3), 1f);
        todayPanel.addView(breakInfo, withMargins(-1, -2, dp(17), 0, dp(17), dp(16)));

        footer = text("Неделя обновляется автоматически по времени телефона.", 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footLp = params(-1, -2);
        footLp.topMargin = dp(19);
        page.addView(footer, footLp);

        setContentView(scroll);
        updateUi(System.currentTimeMillis());
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    private void updateUi(long now) {
        Calendar monday = mondayStart(now);
        long elapsed = elapsedUntil(monday.getTimeInMillis(), now);
        long bounded = Math.max(0L, Math.min(WEEK_TOTAL, elapsed));
        float progress = (float) bounded / (float) WEEK_TOTAL;

        if (ring != null) ring.setProgress(progress);
        if (counted != null) counted.setText(formatDuration(bounded));
        if (remaining != null) remaining.setText(formatDuration(WEEK_TOTAL - bounded));
        if (days != null) days.setFractions(monday.getTimeInMillis(), now);
        if (status != null) status.setText(statusFor(monday.getTimeInMillis(), now, progress));
        if (footer != null) footer.setText("58 ч 20 мин учитываемого времени за неделю");
    }

    private Calendar mondayStart(long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        int day = c.get(Calendar.DAY_OF_WEEK);
        int back = (day + 5) % 7;
        c.add(Calendar.DAY_OF_MONTH, -back);
        c.set(Calendar.HOUR_OF_DAY, 6);
        c.set(Calendar.MINUTE, 30);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (now < c.getTimeInMillis()) c.add(Calendar.DAY_OF_MONTH, -7);
        return c;
    }

    private long elapsedUntil(long monday, long now) {
        long result = 0L;
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(monday);
        for (int i = 0; i < 5; i++) {
            result += overlap(now, at(day, 6, 30), at(day, 13, 0));
            result += overlap(now, at(day, 14, 0), at(day, 19, 10));
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        return result;
    }

    private long overlap(long now, long start, long end) {
        if (now <= start) return 0L;
        return Math.max(0L, Math.min(now, end) - start);
    }

    private long at(Calendar date, int hour, int minute) {
        Calendar c = (Calendar) date.clone();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private String statusFor(long monday, long now, float progress) {
        if (progress >= 0.999999f) return "Готово! Рабочая неделя позади";
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(monday);
        for (int i = 0; i < 5; i++) {
            long morningStart = at(day, 6, 30);
            long lunchStart = at(day, 13, 0);
            long afternoonStart = at(day, 14, 0);
            long dayEnd = at(day, 19, 10);
            if (now >= morningStart && now < lunchStart) return "Время засчитывается";
            if (now >= lunchStart && now < afternoonStart) return "Обед — прогресс на паузе";
            if (now >= afternoonStart && now < dayEnd) return "Время засчитывается";
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        Calendar current = Calendar.getInstance();
        current.setTimeInMillis(now);
        int dow = current.get(Calendar.DAY_OF_WEEK);
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) return "Выходные — прогресс сохранён";
        return "На сегодня зачёт времени завершён";
    }

    private String formatDuration(long millis) {
        long minutes = Math.max(0L, millis / MINUTE);
        return String.format(Locale.getDefault(), "%d ч %02d мин", minutes / 60L, minutes % 60L);
    }

    private LinearLayout panel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(PANEL);
        bg.setCornerRadius(dp(22));
        box.setBackground(bg);
        return box;
    }

    private LinearLayout statCard(String title) {
        LinearLayout box = panel();
        box.setBackground(round(PANEL_ALT, 19));
        box.setPadding(dp(14), dp(15), dp(12), dp(16));
        TextView label = text(title, 10, MUTED, true);
        label.setLetterSpacing(0.06f);
        box.addView(label, params(-1, -2));
        TextView value = text("0 ч 00 мин", 17, TEXT, true);
        LinearLayout.LayoutParams valueLp = params(-1, -2);
        valueLp.topMargin = dp(9);
        box.addView(value, valueLp);
        return box;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(true);
        return t;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private LinearLayout.LayoutParams withMargins(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.setMargins(left, top, right, bottom);
        return p;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private class RingView extends View {
        private final Paint track = new Paint(3);
        private final Paint arc = new Paint(3);
        private final Paint main = new Paint(3);
        private final Paint caption = new Paint(3);
        private float fraction;

        RingView() {
            super(MainActivity.this);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeCap(Paint.Cap.ROUND);
            track.setStrokeWidth(dp(13));
            track.setColor(Color.rgb(42, 59, 59));
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setStrokeWidth(dp(13));
            arc.setColor(MINT);
            main.setColor(TEXT);
            main.setTextAlign(Paint.Align.CENTER);
            main.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            main.setTextSize(dp(57));
            caption.setColor(MUTED);
            caption.setTextAlign(Paint.Align.CENTER);
            caption.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            caption.setTextSize(dp(11));
        }

        void setProgress(float value) {
            fraction = Math.max(0f, Math.min(1f, value));
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(getWidth() * 0.31f, getHeight() * 0.39f);
            RectF oval = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
            canvas.drawArc(oval, 0, 360, false, track);
            if (fraction > 0f) canvas.drawArc(oval, -90, fraction * 360f, false, arc);
            String value = String.format(Locale.getDefault(), "%.1f%%", fraction * 100f);
            canvas.drawText(value, cx, cy + dp(18), main);
            canvas.drawText("ПУТЬ ДО ПЯТНИЦЫ", cx, cy + dp(43), caption);
        }
    }

    private class DaysView extends View {
        private final Paint p = new Paint(3);
        private final String[] labels = {"ПН", "ВТ", "СР", "ЧТ", "ПТ"};
        private final float[] values = new float[5];

        DaysView() { super(MainActivity.this); }

        void setFractions(long monday, long now) {
            Calendar day = Calendar.getInstance();
            day.setTimeInMillis(monday);
            for (int i = 0; i < 5; i++) {
                long done = overlap(now, at(day, 6, 30), at(day, 13, 0))
                        + overlap(now, at(day, 14, 0), at(day, 19, 10));
                values[i] = Math.max(0f, Math.min(1f, (float) done / (float) DAY_TOTAL));
                day.add(Calendar.DAY_OF_MONTH, 1);
            }
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float gap = dp(8);
            float column = (width - gap * 4f) / 5f;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            p.setTextSize(dp(10));
            p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 5; i++) {
                float x = i * (column + gap);
                p.setColor(MUTED);
                canvas.drawText(labels[i], x + column / 2f, dp(12), p);
                RectF bg = new RectF(x, dp(25), x + column, dp(39));
                p.setColor(Color.rgb(42, 59, 59));
                canvas.drawRoundRect(bg, dp(7), dp(7), p);
                if (values[i] > 0f) {
                    RectF fg = new RectF(x, dp(25), x + Math.max(dp(5), column * values[i]), dp(39));
                    p.setColor(MINT);
                    canvas.drawRoundRect(fg, dp(7), dp(7), p);
                }
            }
        }
    }
}
