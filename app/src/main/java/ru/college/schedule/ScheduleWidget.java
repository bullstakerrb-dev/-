package ru.college.schedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ScheduleWidget extends AppWidgetProvider {

    static final String A_WEEK_ON = "ru.college.schedule.WEEK_ON";
    static final String A_WEEK_OFF = "ru.college.schedule.WEEK_OFF";
    static final String A_SUB = "ru.college.schedule.SUB";
    static final String A_SWAP = "ru.college.schedule.SWAP";
    static final String A_VIEW = "ru.college.schedule.VIEW";
    static final String A_TICK = "ru.college.schedule.TICK";
    static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    static final int LESSON_MIN = 90;
    static final String[] STARTS = {"08:00", "09:50", "11:40", "13:45", "15:35", "17:25"};
    static final String[] DF = {"Воскресенье", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"};
    static final String[] DS = {"Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"};
    static final String[] MO = {"января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря"};

    static final int WHITE = Color.WHITE;
    static final int DIM = 0x8CFFFFFF;
    static final int FADED = 0x73FFFFFF;
    static final int CYAN = 0xFF64D2FF;

    // ───── данные ─────
    static final class Les {
        int dow, wk, sg;
        String t, k, ty, te, ro;
    }

    static final class Slot {
        String t;
        long s, e;
        List<Les> it = new ArrayList<>();
    }

    static final class NextDay {
        int off;
        Calendar d;
        List<Slot> sl;
    }

    static final class St {
        char m;
        Slot sl;
        List<Les> rest = new ArrayList<>();
        NextDay nd;
        long rf, from, until;
        String lb, msg;
    }

    static final List<Les> ALL = new ArrayList<>();
    static final Map<String, String> NAME = new HashMap<>();
    static final Map<String, String> SH = new HashMap<>();

    static void a(int dow, String t, String k, String ty, String te, String ro, int wk, int sg) {
        Les l = new Les();
        l.dow = dow; l.t = t; l.k = k; l.ty = ty; l.te = te; l.ro = ro; l.wk = wk; l.sg = sg;
        ALL.add(l);
    }

    static {
        NAME.put("PE", "Физическая культура");
        NAME.put("OAIP", "Основы алгоритмизации и программирования");
        NAME.put("BZD", "Безопасность жизнедеятельности");
        NAME.put("IT", "Информационные технологии в профессиональной деятельности");
        NAME.put("ENG", "Иностранный язык в профессиональной деятельности");
        NAME.put("HIST", "История России");
        NAME.put("ARCH", "Архитектура аппаратных средств");
        NAME.put("INFO", "Основы работы с информацией");
        NAME.put("NET", "Компьютерные сети");
        SH.put("PE", "Физкультура");
        SH.put("OAIP", "ОАиП");
        SH.put("BZD", "БЖД");
        SH.put("IT", "ИТ в ПД");
        SH.put("ENG", "Ин. язык");
        SH.put("HIST", "История России");
        SH.put("ARCH", "Архитектура АС");
        SH.put("INFO", "Раб. с информ.");
        SH.put("NET", "Комп. сети");

        String P = "Практика", LC = "Лекция", LB = "Лабораторная работа";
        // день, время, предмет, тип, преподаватель, аудитория, неделя (0 = любая), подгруппа (0 = все)
        a(1, "13:45", "PE", "", "Шерхалина Ю.Б.", "7б ПГУ", 0, 0);
        a(1, "15:35", "OAIP", P, "Мишин А.В.", "9-506", 0, 0);
        a(1, "17:25", "OAIP", LC, "Фролова Ж.Е.", "16-23", 0, 0);

        a(2, "08:00", "BZD", P, "Лучшева К.А.", "16-31", 2, 0);
        a(2, "09:50", "IT", LC, "Писарева М.С.", "16-23", 0, 0);
        a(2, "11:40", "OAIP", LB, "Мишин А.В.", "9-506", 0, 1);
        a(2, "11:40", "ENG", P, "Юрасова О.Н.", "8-807а", 0, 2);

        a(3, "09:50", "IT", P, "Писарева М.С.", "9-508", 0, 0);
        a(3, "11:40", "BZD", P, "Лучшева К.А.", "9-401", 0, 0);
        a(3, "13:45", "HIST", P, "Фурсов Ю.Л.", "9-412", 0, 0);

        a(4, "09:50", "ARCH", LC, "Вергазов Р.М.", "9-402", 0, 0);
        a(4, "11:40", "INFO", P, "Пудовкина О.Н.", "9-508", 0, 0);
        a(4, "13:45", "IT", LB, "Писарева М.С.", "9-505", 1, 1);
        a(4, "13:45", "NET", LB, "Степочкин А.С.", "13-27", 2, 1);
        a(4, "13:45", "NET", LB, "Степочкин А.С.", "13-17", 1, 2);
        a(4, "13:45", "IT", LB, "Писарева М.С.", "9-505", 2, 2);

        a(5, "11:40", "ARCH", P, "Вергазов Р.М.", "7а-212", 0, 0);
        a(5, "13:45", "BZD", LC, "Лучшева К.А.", "16-31", 0, 0);
        a(5, "15:35", "HIST", LC, "Фурсов Ю.Л.", "16-23", 0, 0);

        a(6, "11:40", "INFO", LC, "Пудовкина О.Н.", "7б-204", 0, 0);
        a(6, "13:45", "ENG", P, "Гуляева Т.П.", "12-339", 0, 1);
        a(6, "13:45", "OAIP", LB, "Мишин А.В.", "9-506", 0, 2);
        a(6, "15:35", "NET", P, "Степочкин А.С.", "7а-108", 1, 0);
        a(6, "17:25", "NET", LC, "Степочкин А.С.", "7а-425", 2, 0);
    }

    // ───── логика ─────
    static Calendar day0(Calendar c) {
        Calendar d = (Calendar) c.clone();
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        return d;
    }

    // 1-я неделя начинается с понедельника 31 августа 2026
    static int weekNo(Calendar c, boolean swap) {
        Calendar f = Calendar.getInstance();
        f.clear();
        f.set(2026, Calendar.AUGUST, 31);
        long days = Math.round((day0(c).getTimeInMillis() - f.getTimeInMillis()) / 86400000.0);
        long idx = Math.floorDiv(days, 7L);
        int w = (Math.floorMod(idx, 2L) == 0L) ? 1 : 2;
        return swap ? 3 - w : w;
    }

    static List<Les> items(int dow, int wk, int sg) {
        List<Les> r = new ArrayList<>();
        for (Les l : ALL) {
            if (l.dow == dow && (l.wk == 0 || l.wk == wk) && (l.sg == 0 || sg == 0 || l.sg == sg)) r.add(l);
        }
        Collections.sort(r, (x, y) -> {
            int c = x.t.compareTo(y.t);
            return c != 0 ? c : Integer.compare(x.sg, y.sg);
        });
        return r;
    }

    static List<Slot> slots(Calendar day, int sg, boolean swap) {
        List<Slot> out = new ArrayList<>();
        int wk = weekNo(day, swap);
        for (Les l : items(day.get(Calendar.DAY_OF_WEEK) - 1, wk, sg)) {
            Slot s = null;
            for (Slot x : out) if (x.t.equals(l.t)) s = x;
            if (s == null) {
                s = new Slot();
                s.t = l.t;
                Calendar c = day0(day);
                c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(l.t.substring(0, 2)));
                c.set(Calendar.MINUTE, Integer.parseInt(l.t.substring(3, 5)));
                s.s = c.getTimeInMillis();
                s.e = s.s + LESSON_MIN * 60000L;
                out.add(s);
            }
            s.it.add(l);
        }
        return out;
    }

    static List<Les> flat(List<Slot> slots) {
        List<Les> r = new ArrayList<>();
        for (Slot s : slots) r.addAll(s.it);
        return r;
    }

    static NextDay nextDay(Calendar now, int sg, boolean swap) {
        for (int i = 1; i <= 7; i++) {
            Calendar d = day0(now);
            d.add(Calendar.DAY_OF_MONTH, i);
            List<Slot> sl = slots(d, sg, swap);
            if (!sl.isEmpty()) {
                NextDay n = new NextDay();
                n.off = i; n.d = d; n.sl = sl;
                return n;
            }
        }
        return null;
    }

    static St state(long nowMs, int sg, boolean swap) {
        Calendar now = Calendar.getInstance();
        now.setTimeInMillis(nowMs);
        List<Slot> td = slots(now, sg, swap);
        St st = new St();
        st.nd = nextDay(now, sg, swap);
        for (int i = 0; i < td.size(); i++) {
            Slot s = td.get(i);
            if (nowMs >= s.s && nowMs < s.e) {
                st.m = 'l'; st.sl = s; st.rest = flat(td.subList(i + 1, td.size())); st.rf = s.e;
                return st;
            }
        }
        for (int i = 0; i < td.size(); i++) {
            Slot s = td.get(i);
            if (s.s > nowMs) {
                Slot p = i > 0 ? td.get(i - 1) : null;
                st.m = 'b'; st.sl = s; st.rest = flat(td.subList(i + 1, td.size()));
                st.rf = s.s; st.until = s.s; st.from = p != null ? p.e : 0;
                st.lb = p == null ? "ДО ПАР" : (s.s - p.e > 45 * 60000L ? "ОКНО" : "ПЕРЕМЕНА");
                return st;
            }
        }
        st.m = 'd';
        st.msg = td.isEmpty() ? "СЕГОДНЯ ПАР НЕТ" : "ПАРЫ ЗАКОНЧИЛИСЬ";
        Calendar t = day0(now);
        t.add(Calendar.DAY_OF_MONTH, 1);
        t.add(Calendar.MINUTE, 1);
        st.rf = t.getTimeInMillis();
        return st;
    }

    // ───── текст ─────
    static String hm(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    static int pairNo(String t) {
        for (int i = 0; i < STARTS.length; i++) if (STARTS[i].equals(t)) return i + 1;
        return 0;
    }

    static String mk(Les l) {
        String s = "";
        if (l.sg == 1) s += "🟦"; else if (l.sg == 2) s += "🟥";
        if (l.wk == 1) s += "🟪"; else if (l.wk == 2) s += "🟫";
        return s;
    }

    static String mkSp(Les l) {
        String m = mk(l);
        return m.isEmpty() ? "" : m + " ";
    }

    static String tag(Les l) {
        if ("Лекция".equals(l.ty)) return "🟧 Лекция";
        return "🟩 " + (l.ty.isEmpty() ? "Занятие" : l.ty);
    }

    static String placeLong(String r) {
        int i = r.indexOf('-');
        if (i > 0 && r.substring(0, i).matches("\\d+[а-яa-z]?")) {
            return "Корпус " + r.substring(0, i) + " · ауд. " + r.substring(i + 1);
        }
        return r;
    }

    static String plural(int n) {
        return n == 1 ? "пара" : (n < 5 ? "пары" : "пар");
    }

    static String dayTitle(NextDay nd) {
        int dw = nd.d.get(Calendar.DAY_OF_WEEK) - 1;
        return nd.off == 1 ? "ЗАВТРА · " + DS[dw] : DF[dw].toUpperCase();
    }

    // ───── виджет ─────
    static void setBtn(Context c, RemoteViews rv, int id, String text, String action, int req) {
        rv.setTextViewText(id, text);
        rv.setViewVisibility(id, View.VISIBLE);
        Intent i = new Intent(c, ScheduleWidget.class).setAction(action);
        rv.setOnClickPendingIntent(id, PendingIntent.getBroadcast(c, req, i, FLAGS));
    }

    static void fillRows(RemoteViews rv, List<String> txt, List<Integer> col) {
        int[] ids = {R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5, R.id.r6};
        for (int i = 0; i < ids.length; i++) {
            if (i < txt.size()) {
                rv.setTextViewText(ids[i], txt.get(i));
                rv.setTextColor(ids[i], col.get(i));
                rv.setViewVisibility(ids[i], View.VISIBLE);
            } else {
                rv.setViewVisibility(ids[i], View.GONE);
            }
        }
    }

    static void addRows(List<String> txt, List<Integer> col, List<Les> rows, int color) {
        for (Les l : rows) {
            txt.add(l.t + "  " + mkSp(l) + SH.get(l.k) + " · " + l.ro);
            col.add(color);
        }
    }

    static String joinSlot(Slot s, int what) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.it.size(); i++) {
            Les l = s.it.get(i);
            if (i > 0) sb.append(" / ");
            if (what == 0) sb.append(mkSp(l)).append(SH.get(l.k));
            else if (what == 1) sb.append(l.ro);
            else sb.append(l.te);
        }
        return sb.toString();
    }

    static void fillWeek(RemoteViews rv, int eff, int cw, int today, int sg) {
        int[] ids = {R.id.w0, R.id.w1, R.id.w2, R.id.w3, R.id.w4, R.id.w5};
        for (int d = 1; d <= 6; d++) {
            StringBuilder sb = new StringBuilder(DS[d]).append(":  ");
            List<Les> it = items(d, eff, sg);
            String last = null;
            for (Les l : it) {
                if (!l.t.equals(last)) {
                    if (last != null) sb.append(" · ");
                    sb.append(pairNo(l.t)).append(' ');
                    last = l.t;
                } else {
                    sb.append(" / ");
                }
                sb.append(mkSp(l)).append(SH.get(l.k)).append(' ').append(l.ro);
            }
            if (it.isEmpty()) sb.append("пар нет");
            rv.setTextViewText(ids[d - 1], sb.toString());
            rv.setTextColor(ids[d - 1], (d == today && eff == cw) ? CYAN : WHITE);
        }
        rv.setTextViewText(R.id.w_note, "Номера пар: 1 — 08:00 · 2 — 09:50 · 3 — 11:40 · 4 — 13:45 · 5 — 15:35 · 6 — 17:25");
    }

    static RemoteViews build(Context c) {
        SharedPreferences p = c.getSharedPreferences("sched", Context.MODE_PRIVATE);
        int sg = p.getInt("sg", 0);
        boolean sw = p.getBoolean("sw", false);
        boolean wm = p.getBoolean("wm", false);
        int vw = p.getInt("vw", 0);
        long nowMs = System.currentTimeMillis();
        Calendar now = Calendar.getInstance();
        int cw = weekNo(now, sw);
        St st = state(nowMs, sg, sw);

        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget);
        rv.setOnClickPendingIntent(R.id.root,
                PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), FLAGS));
        setBtn(c, rv, R.id.b3, "👥 " + (sg == 0 ? "Обе" : String.valueOf(sg)), A_SUB, 3);

        if (wm) {
            int eff = vw == 0 ? cw : vw;
            rv.setTextViewText(R.id.title, "Неделя " + eff + (eff == cw ? " · сейчас" : ""));
            setBtn(c, rv, R.id.b1, "← Сегодня", A_WEEK_OFF, 1);
            setBtn(c, rv, R.id.b2, "1 ⇄ 2", A_VIEW, 2);
            rv.setViewVisibility(R.id.today_group, View.GONE);
            rv.setViewVisibility(R.id.week_group, View.VISIBLE);
            fillWeek(rv, eff, cw, now.get(Calendar.DAY_OF_WEEK) - 1, sg);
        } else {
            rv.setTextViewText(R.id.title, "25КП4 · " + DS[now.get(Calendar.DAY_OF_WEEK) - 1] + ", "
                    + now.get(Calendar.DAY_OF_MONTH) + " " + MO[now.get(Calendar.MONTH)]);
            setBtn(c, rv, R.id.b1, "📅 Неделя", A_WEEK_ON, 1);
            setBtn(c, rv, R.id.b2, "Нед. " + cw + " ⇄", A_SWAP, 2);
            rv.setViewVisibility(R.id.today_group, View.VISIBLE);
            rv.setViewVisibility(R.id.week_group, View.GONE);
            buildToday(rv, st, nowMs);
        }
        schedule(c, st.rf + 1000);
        return rv;
    }

    static void buildToday(RemoteViews rv, St st, long nowMs) {
        List<String> txt = new ArrayList<>();
        List<Integer> col = new ArrayList<>();

        if (st.m == 'd') {
            rv.setTextViewText(R.id.cap, st.msg);
            rv.setViewVisibility(R.id.timer_row, View.GONE);
            rv.setViewVisibility(R.id.bar, View.GONE);
            NextDay nd = st.nd;
            if (nd != null) {
                int dw = nd.d.get(Calendar.DAY_OF_WEEK) - 1;
                Slot first = nd.sl.get(0), last = nd.sl.get(nd.sl.size() - 1);
                rv.setTextViewText(R.id.name, nd.off == 1 ? "Завтра" : DF[dw]);
                rv.setTextColor(R.id.name, CYAN);
                rv.setTextViewText(R.id.room, (nd.off == 1 ? DF[dw] + ", " : "")
                        + nd.d.get(Calendar.DAY_OF_MONTH) + " " + MO[nd.d.get(Calendar.MONTH)]);
                rv.setTextViewText(R.id.teach, nd.sl.size() + " " + plural(nd.sl.size()) + " · "
                        + hm(first.s) + "–" + hm(last.e));
                txt.add(dayTitle(nd));
                col.add(CYAN);
                addRows(txt, col, flat(nd.sl), WHITE);
            } else {
                rv.setTextViewText(R.id.name, "Пар нет");
                rv.setTextViewText(R.id.room, "");
                rv.setTextViewText(R.id.teach, "");
            }
            fillRows(rv, txt, col);
            return;
        }

        Slot sl = st.sl;
        Les l0 = sl.it.get(0);
        boolean multi = sl.it.size() > 1;
        rv.setTextColor(R.id.name, WHITE);
        rv.setViewVisibility(R.id.timer_row, View.VISIBLE);

        String cap = st.m == 'l'
                ? pairNo(sl.t) + " ПАРА · " + hm(sl.s) + "–" + hm(sl.e)
                : st.lb + " · ДАЛЬШЕ " + pairNo(sl.t) + " ПАРА " + hm(sl.s);
        rv.setTextViewText(R.id.cap, cap);
        if (multi) {
            rv.setTextViewText(R.id.name, joinSlot(sl, 0));
            rv.setTextViewText(R.id.room, "🟨 " + joinSlot(sl, 1));
            rv.setTextViewText(R.id.teach, joinSlot(sl, 2));
        } else {
            rv.setTextViewText(R.id.name, NAME.get(l0.k));
            rv.setTextViewText(R.id.room, "🟨 " + placeLong(l0.ro));
            rv.setTextViewText(R.id.teach, tag(l0) + " · " + l0.te);
        }

        long target = st.m == 'l' ? sl.e : st.until;
        rv.setChronometerCountDown(R.id.timer, true);
        rv.setChronometer(R.id.timer, SystemClock.elapsedRealtime() + (target - nowMs), null, true);
        rv.setTextViewText(R.id.timer_lbl, st.m == 'l' ? "до звонка" : "до пары");

        long from = st.m == 'l' ? sl.s : st.from;
        if (from > 0) {
            rv.setViewVisibility(R.id.bar, View.VISIBLE);
            double pct = (double) (nowMs - from) / (double) (target - from);
            rv.setProgressBar(R.id.bar, 1000, (int) Math.max(0, Math.min(1000, pct * 1000)), false);
        } else {
            rv.setViewVisibility(R.id.bar, View.GONE);
        }

        txt.add("ДАЛЬШЕ СЕГОДНЯ");
        col.add(DIM);
        if (st.rest.isEmpty()) {
            txt.add("Больше пар нет");
            col.add(WHITE);
        } else {
            addRows(txt, col, st.rest, WHITE);
        }
        if (st.nd != null) {
            txt.add(dayTitle(st.nd));
            col.add(DIM);
            addRows(txt, col, flat(st.nd.sl), FADED);
        }
        fillRows(rv, txt, col);
    }

    static void schedule(Context c, long at) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, ScheduleWidget.class).setAction(A_TICK);
        PendingIntent pi = PendingIntent.getBroadcast(c, 99, i, FLAGS);
        if (am != null) am.setAndAllowWhileIdle(AlarmManager.RTC, at, pi);
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, ScheduleWidget.class));
        if (ids.length == 0) return;
        m.updateAppWidget(ids, build(c));
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        updateAll(c);
    }

    @Override
    public void onDisabled(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, ScheduleWidget.class).setAction(A_TICK);
        if (am != null) am.cancel(PendingIntent.getBroadcast(c, 99, i, FLAGS));
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        String a = i.getAction();
        if (a == null) return;
        SharedPreferences p = c.getSharedPreferences("sched", Context.MODE_PRIVATE);
        SharedPreferences.Editor e = p.edit();
        switch (a) {
            case A_WEEK_ON:
                e.putBoolean("wm", true).putInt("vw", 0);
                break;
            case A_WEEK_OFF:
                e.putBoolean("wm", false).putInt("vw", 0);
                break;
            case A_SUB:
                e.putInt("sg", (p.getInt("sg", 0) + 1) % 3);
                break;
            case A_SWAP:
                e.putBoolean("sw", !p.getBoolean("sw", false));
                break;
            case A_VIEW: {
                int cw = weekNo(Calendar.getInstance(), p.getBoolean("sw", false));
                int eff = p.getInt("vw", 0) == 0 ? cw : p.getInt("vw", 0);
                e.putInt("vw", 3 - eff);
                break;
            }
            case A_TICK:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case Intent.ACTION_DATE_CHANGED:
                break;
            default:
                return;
        }
        e.apply();
        updateAll(c);
    }
}
