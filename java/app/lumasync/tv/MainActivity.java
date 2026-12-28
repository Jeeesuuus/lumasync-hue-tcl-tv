package app.lumasync.tv;

import android.animation.*;
import android.app.Activity;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.nsd.*;
import android.os.*;
import android.transition.Fade;
import android.view.*;
import android.view.animation.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.net.*;
import java.util.*;

/** Single screen, driven with the remote: a bar of settings at the bottom, each setting opens a small menu above it.
 * On first start, the welcome screen pairs the Hue Bridge first. */
public class MainActivity extends Activity {
    static volatile boolean visible;                 // the app is on screen: the lights take the colors of the landscape
    private static final String[] LANGUAGES = {"", "fr", "en"};      // "": that of the TV
    private static final float WIDTH = 222.67f;     // of one setting: with three of them, the bar is as wide as the one of the welcome screen
    private static final int INK = 0xFF0B0A12, LIGHT = 0xFFF5F4F9, LILAC = 0xFFC6BCCF, PALE = 0xFFE6E1EC, NIGHT = 0xFF0A0714;
    private static final boolean SHADERS = Build.VERSION.SDK_INT >= 33;      // before Android 13: a plain fade
    private static final int GRAIN = 6;               // the glows are computed 6 times smaller than the screen
    private static final int[] FOCUS = {android.R.attr.state_focused}, IDLE = {};

    private String[] styles, hints;                 // names of the styles, and what each one does
    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Bitmap blurred;                             // reduced landscape: stretched, it makes the frosted glass
    private Backdrop backdrop;
    private View bar, halo, powerButton, areaButton, settingsButton;
    private TextView styleValue, brightnessValue, areaValue;
    private TextView[] infoValues;                        // sync, bridge and DRM, in the open settings
    private LinearLayout top;                       // at the top of the screen: the banners
    private View noRootBanner, noAccessBanner, incompatibleBanner, offBanner, reachingBanner, unreachableBanner, inUseBanner, removedBanner, deletedBanner;
    private Gauge gauge;
    private PopupWindow menu;
    private List<String[]> areas;                    // {id, name, number of lights} of the areas created in the Hue app; null = bridge unreachable
    private boolean searching; private long missingSince;    // missingSince: time of the last search without an answer, or without our area; 0 otherwise
    private Runnable thenDo;                          // to do once the bridge has given its areas
    private final Map<String, String> bridges = new TreeMap<>();   // bridges found on the network: address -> name
    private volatile NsdManager.DiscoveryListener listener;
    private volatile String pending;                 // address of the bridge whose button we are waiting for
    private static final int CLOSED = 0, START = 1, SEARCHING = 2, WAITING = 3, READY = 4, FAILED = 5, TYPING = 6;
    private static final int DURATION = 60_000;         // time allowed to press the button of the bridge (ms)
    private int stage = CLOSED;                       // where the welcome screen stands
    private volatile long deadline;                                // deadline of the wait
    private FrameLayout welcome;
    private View bridgeBox;
    private LinearLayout column, welcomeBar;
    private TextView small, title, subtitle, countdown, lightsValue;
    private EditText field;                          // address of the bridge, typed by hand
    private float haloGlow;
    private Boolean wanted;                           // asked with the button, not done yet by Android

    /** In the language chosen in the settings; otherwise, that of the TV. */
    static Context localized(Context c) {
        String l = c.getSharedPreferences("hue", MODE_PRIVATE).getString("language", ""); if (l.isEmpty()) return c;
        Configuration f = new Configuration(); f.setLocale(new Locale(l)); return c.createConfigurationContext(f);
    }
    @Override protected void attachBaseContext(Context c) { super.attachBaseContext(localized(c)); }
    @Override public Object onRetainNonConfigurationInstance() { return true; }      // tells the next screen that it is the same one, redrawn in another language

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("hue", MODE_PRIVATE);
        if (!prefs.contains("brightness")) for (Map.Entry<String, ?> old : prefs.getAll().entrySet()) if (old.getValue() instanceof Integer && (Integer) old.getValue() >= 10 && !old.getKey().equals("lightLead")) prefs.edit().putInt("brightness", (Integer) old.getValue()).apply();      // version 0.1 saved it under another name: the only number from 10 up
        styles = getResources().getStringArray(R.array.styles); hints = getResources().getStringArray(R.array.style_hints);
        BitmapFactory.Options reduced = new BitmapFactory.Options(); reduced.inSampleSize = 32;
        blurred = Bitmap.createScaledBitmap(BitmapFactory.decodeResource(getResources(), R.drawable.landscape, reduced), 20, 11, true);

        FrameLayout root = new FrameLayout(this);
        backdrop = new Backdrop();
        root.addView(backdrop);
        android.util.DisplayMetrics e = getResources().getDisplayMetrics();
        root.addView(backdrop.glows, new FrameLayout.LayoutParams(e.widthPixels / GRAIN, e.heightPixels / GRAIN));
        halo = new View(this);                       // luminous border: off when paused, otherwise as strong as the lights
        halo.setBackgroundResource(R.drawable.halo);
        halo.setAlpha(0);
        root.addView(halo);

        top = new LinearLayout(this); top.setOrientation(LinearLayout.VERTICAL); top.setGravity(Gravity.CENTER_HORIZONTAL); top.setClipChildren(false); root.setClipChildren(false);      // a banner comes from slightly higher
        GradientDrawable divider = new GradientDrawable(); divider.setSize(0, dp(10)); top.setDividerDrawable(divider); top.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        noRootBanner = banner(getDrawable(R.drawable.ic_lock), R.string.no_root, R.string.no_root_detail);
        noAccessBanner = banner(getDrawable(R.drawable.ic_lock), R.string.no_access, R.string.no_access_detail);
        incompatibleBanner = banner(getDrawable(R.drawable.ic_lock), R.string.incompatible, R.string.incompatible_detail);
        offBanner = banner(getDrawable(R.drawable.ic_power), R.string.sync_off, R.string.sync_off_detail);
        reachingBanner = banner(bridge(255), R.string.reaching, R.string.reaching_detail);
        unreachableBanner = banner(bridge(255), R.string.bridge_unreachable, R.string.bridge_unreachable_detail);
        inUseBanner = banner(bridge(255), R.string.lights_in_use, R.string.lights_in_use_detail);
        removedBanner = banner(bridge(255), R.string.access_removed, R.string.access_removed_detail);
        deletedBanner = banner(bridge(255), R.string.area_deleted, R.string.area_deleted_detail);
        root.addView(top, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) top.getLayoutParams()).setMargins(dp(76), dp(36), dp(76), 0);

        LinearLayout bar = new SlidingRow(LIGHT, 28); this.bar = bar;
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        bar.setBackground(new Glass(bar, 34));
        powerButton = roundButton(bar, R.drawable.ic_power, R.string.start_sync);
        powerButton.setOnClickListener(v -> {
            if (active() == running()) toggle(!running());
        });
        styleValue = setting(bar, R.string.style, v -> list(v, WIDTH, styles, hints, prefs.getInt("style", SyncService.STYLE), i -> prefs.edit().putInt("style", i).apply()));
        brightnessValue = setting(bar, R.string.brightness, v -> {
            LinearLayout l = panel();
            gauge = new Gauge();
            gauge.setOnClickListener(x -> menu.dismiss());
            l.addView(gauge, new LinearLayout.LayoutParams(-1, dp(170)));
            refresh();
            openMenu(v, l, 84);
        });
        areaValue = setting(bar, R.string.area, v -> {
            if (areas != null) chooseArea(v);
            else loadAreas(() -> { if (visible && menu == null && v.isFocused()) chooseArea(v); });
        });
        areaButton = (View) areaValue.getParent();
        settingsButton = roundButton(bar, R.drawable.ic_options, R.string.settings);
        settingsButton.setOnClickListener(v -> {
            LinearLayout l = panel(); TextView[] auto = new TextView[1];
            auto[0] = valueRow(l, R.string.auto_start, () -> { boolean yes = !prefs.getBoolean("auto", true); prefs.edit().putBoolean("auto", yes).apply(); crossfade(auto[0], getString(yes ? R.string.yes : R.string.no)); });
            crossfade(auto[0], getString(prefs.getBoolean("auto", true) ? R.string.yes : R.string.no));
            String[] names = {getString(R.string.tv_language), "Français", "English"}; int language = Math.max(0, Arrays.asList(LANGUAGES).indexOf(prefs.getString("language", "")));
            valueRow(l, R.string.language, () -> { menu.dismiss(); list(v, WIDTH, names, null, language, i -> { prefs.edit().putString("language", LANGUAGES[i]).apply(); recreate(); }); }).setText(names[language]);
            row(l, getString(R.string.change_hue_bridge), false, () -> { menu.dismiss(); showStart(); });
            stroke(l);
            infoValues = new TextView[]{valueRow(l, R.string.sync, null), valueRow(l, R.string.hue_bridge, null), valueRow(l, R.string.drm_content, null)};
            l.setPadding(dp(8), dp(8), dp(8), dp(12)); refresh();
            openMenu(v, l, 290);
        });
        root.addView(bar, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) bar.getLayoutParams()).bottomMargin = dp(32);
        buildWelcome(root);
        setContentView(root);

        backdrop.turnOn(running());
        if (!isReady()) { showStart(); if (isPaired()) loadAreas(this::finishPairing); }
        else { boolean redrawn = getLastNonConfigurationInstance() != null; (redrawn ? settingsButton : powerButton).requestFocus(); if (!running() && !redrawn && prefs.getBoolean("auto", true)) toggle(true); else refresh(); }      // redrawn: do not restart a sync that was turned off
    }

    /** Banner at the top: a round icon, a title and a sentence. */
    private View banner(Drawable icon, int name, int phrase) {
        LinearLayout b = new LinearLayout(this); b.setGravity(Gravity.CENTER_VERTICAL); b.setPadding(dp(9), dp(9), dp(26), dp(9)); b.setBackground(new Glass(b, 29)); b.setVisibility(View.GONE);
        ImageView i = new ImageView(this); i.setImageDrawable(icon); i.setScaleType(ImageView.ScaleType.CENTER); i.setBackground(solid(20, 0x26FFFFFF));
        b.addView(i, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL); words.setPadding(dp(14), 0, 0, 0);
        TextView t = label(getString(name), 17, Color.WHITE), d = label(getString(phrase), 14, LILAC); t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(-0.01f); d.setPadding(0, dp(3), 0, 0);
        for (TextView x : new TextView[]{t, d}) { x.setIncludeFontPadding(false); words.addView(x); }
        b.addView(words); top.addView(b, new LinearLayout.LayoutParams(-2, -2));      // otherwise it would take the width of a shorter neighbor
        return b;
    }
    /** The Hue Bridge and its waves, more or less vivid. */
    private Drawable bridge(int strength) { Drawable waves = getDrawable(R.drawable.ic_waves).mutate(); waves.setAlpha(strength); return new LayerDrawable(new Drawable[]{waves, getDrawable(R.drawable.ic_bridge)}); }
    /** The banner fades in from above, or leaves. Nothing if already done: refresh() says it again twice per second. */
    private void show(View v, boolean yes) {
        if (yes == (v.getTag() != null)) return;
        v.setTag(yes ? "shown" : null);
        if (yes) { if (v.getVisibility() != View.VISIBLE) { v.setVisibility(View.VISIBLE); v.setAlpha(0); v.setTranslationY(-dp(12)); } v.animate().withLayer().alpha(1).translationY(0).setDuration(260).setInterpolator(new DecelerateInterpolator(1.6f)).withEndAction(null); }
        else v.animate().withLayer().alpha(0).translationY(-dp(12)).setDuration(180).withEndAction(() -> v.setVisibility(View.GONE));
    }
    /** Changes a text with a crossfade; nothing if it is already the one. */
    private static void crossfade(TextView t, String s) {
        if (s.equals(t.getTag())) return;
        boolean first = t.getTag() == null; t.setTag(s);
        if (first || !t.isShown()) { t.animate().cancel(); t.setAlpha(1); t.setText(s); return; }
        t.animate().alpha(0).setDuration(90).withEndAction(() -> { t.setText(s); t.animate().alpha(1).setDuration(180); });
    }

    // --- bar ------------------------------------------------------------------------------
    /** A setting of the bar: name and value; white pill when focused, which it keeps as long as its menu is open. */
    private TextView setting(LinearLayout bar, int name, View.OnClickListener action) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(18), 0, dp(14), 0);
        TextView t = label(getString(name), 13, 0), v = label("", 18, 0);
        t.setTextColor(states(0xFF4A4654, LILAC)); v.setTextColor(states(INK, Color.WHITE));
        v.setTypeface(Typeface.DEFAULT_BOLD); v.setLetterSpacing(-0.01f);
        for (TextView x : new TextView[]{t, v}) { x.setDuplicateParentStateEnabled(true); x.setIncludeFontPadding(false); singleLine(x); l.addView(x); }
        ((LinearLayout.LayoutParams) v.getLayoutParams()).topMargin = dp(3);
        button(l, 28, 0, 0, action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(WIDTH), dp(56)); p.setMarginStart(dp(4));
        bar.addView(l, p);
        return v;
    }
    private View roundButton(LinearLayout bar, int icon, int name) {
        ImageView i = new ImageView(this);
        i.setImageResource(icon); i.setImageTintList(states(INK, Color.WHITE)); i.setScaleType(ImageView.ScaleType.CENTER);
        i.setContentDescription(getString(name));
        button(i, 28, 0x26FFFFFF, 0x26FFFFFF, null);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(56), dp(56));
        if (bar.getChildCount() > 0) p.setMarginStart(dp(4));
        bar.addView(i, p);
        return i;
    }
    private void button(View v, int radius, int focus, int idle, View.OnClickListener action) {
        StateListDrawable backdrop = new StateListDrawable();
        backdrop.addState(FOCUS, solid(radius, focus)); backdrop.addState(IDLE, solid(radius, idle));
        backdrop.setEnterFadeDuration(120); backdrop.setExitFadeDuration(120);
        v.setBackground(backdrop);
        v.setFocusable(true); v.setDefaultFocusHighlightEnabled(false);
        v.setOnClickListener(action);
    }

    // --- menus ----------------------------------------------------------------------------
    private interface Choice { void picked(int i); }

    /** details: what each row does, shown below the list for the focused one; null if the names are enough. */
    private void list(View anchor, float width, String[] names, String[] details, int chosen, Choice c) {
        LinearLayout l = panel();
        for (int i = 0; i < names.length; i++) { final int n = i; row(l, names[i], i == chosen, () -> { menu.dismiss(); c.picked(n); refresh(); }); }
        if (details != null) explain(l, details == hints ? 2 : 1, Math.max(0, chosen), details);
        openMenu(anchor, l, width);
        if (chosen >= 0) l.getChildAt(chosen).requestFocus();
    }
    /** Thin line between the choices of a menu and its information. */
    private void stroke(LinearLayout l) {
        View t = new View(this); t.setBackgroundColor(0x33FFFFFF);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(1)); p.setMargins(dp(12), dp(8), dp(12), dp(8)); l.addView(t, p);
    }
    /** Below the rows of a menu: what the focused one does. */
    private void explain(LinearLayout l, int lines, int initial, String... phrases) {
        stroke(l); TextView d = info(l, phrases[initial]); d.setPadding(dp(12), 0, dp(12), dp(6)); d.setLines(lines); d.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);      // fixed height: the menu does not move from one row to the next
        for (int i = 0; i < phrases.length; i++) { final int n = i; l.getChildAt(i).setOnFocusChangeListener((v, yes) -> { if (yes) crossfade(d, phrases[n]); }); }
    }
    private void chooseArea(View anchor) {
        if (areas == null || areas.isEmpty()) {
            LinearLayout l = panel(); boolean removed = SyncService.status.startsWith("access");
            heading(info(l, getString(areas != null ? R.string.no_area : removed ? R.string.access_removed : R.string.bridge_unreachable)));
            info(l, getString(areas != null ? R.string.create_area : removed ? R.string.access_removed_detail : R.string.bridge_unreachable_detail)).setPadding(dp(12), dp(3), dp(12), dp(10));
            openMenu(anchor, l, WIDTH);
            return;
        }
        final List<String[]> l = areas;              // a search can replace areas while the menu is open
        String[] names = new String[l.size()], lights = new String[l.size()];
        for (int i = 0; i < names.length; i++) { names[i] = l.get(i)[1]; lights[i] = lightCount(l.get(i)[2]); }
        list(anchor, WIDTH, names, lights, areaIndex(), i -> prefs.edit().putString("ent", l.get(i)[0]).apply());
    }
    private LinearLayout panel() {
        LinearLayout l = new SlidingRow(0x38FFFFFF, 10);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(6), dp(6), dp(6), dp(6));
        l.setBackground(new Glass(l, 17));
        return l;
    }
    private void row(LinearLayout parent, String name, boolean chosen, Runnable action) {
        TextView t = label(name, 16, 0);
        t.setTextColor(chosen ? ColorStateList.valueOf(Color.WHITE) : states(Color.WHITE, LILAC));
        if (chosen) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL); singleLine(t);
        t.setPadding(dp(12), 0, dp(10), 0);
        if (chosen) {
            Drawable check = getDrawable(R.drawable.ic_check); check.setBounds(0, 0, dp(17), dp(17));
            t.setCompoundDrawablesRelative(null, null, check, null);
            t.setContentDescription(getString(R.string.selected, name));
        }
        button(t, 10, 0, 0, v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(36));
        if (parent.getChildCount() > 0) p.topMargin = dp(2);
        parent.addView(t, p);
    }
    /** Row with its value on the right; without an action, a piece of information, more discreet. Returns the value. */
    private TextView valueRow(LinearLayout parent, int name, Runnable action) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(dp(12), 0, dp(12), 0);
        TextView t = label(getString(name), action != null ? 16 : 15, PALE), v = label("", 16, Color.WHITE); v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (action != null) { button(r, 10, 0, 0, x -> action.run()); for (TextView x : new TextView[]{t, v}) { x.setTextColor(states(Color.WHITE, LILAC)); x.setDuplicateParentStateEnabled(true); } }
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1)); r.addView(v);
        parent.addView(r, new LinearLayout.LayoutParams(-1, dp(action != null ? 38 : 33)));
        return v;
    }
    private TextView info(LinearLayout parent, String s) {
        TextView t = label(s, 15, PALE);                                                 // readable from the couch: 13 and lilac was not
        t.setPadding(dp(12), dp(8), dp(12), dp(8)); t.setLineSpacing(dp(3), 1);
        parent.addView(t);
        return t;
    }
    /** Title of a menu text. */
    private TextView heading(TextView t) { t.setTextSize(16); t.setTextColor(Color.WHITE); t.setTypeface(Typeface.DEFAULT_BOLD); t.setPadding(dp(12), dp(10), dp(12), 0); return t; }
    /** The menu widens with the text size chosen on the TV: the sentences keep their lines. */
    private void openMenu(View anchor, LinearLayout content, float width) {
        int[] where = new int[2]; anchor.getLocationOnScreen(where);
        int l = dp(width * Math.max(1, getResources().getConfiguration().fontScale)), x = Math.min(where[0] + (anchor.getWidth() - l) / 2, bar.getRight() - dp(6) - l);
        content.measure(View.MeasureSpec.makeMeasureSpec(l, View.MeasureSpec.EXACTLY), 0); int place = getResources().getDisplayMetrics().heightPixels - dp(32 + 68 + 12 + 20);
        ScrollView s = null; if (content.getMeasuredHeight() > place) { s = new ScrollView(this); s.setVerticalScrollBarEnabled(false); s.setOverScrollMode(View.OVER_SCROLL_NEVER); s.addView(content); }      // too many areas for the screen: it scrolls
        PopupWindow m = menu = new PopupWindow(s == null ? content : s, l, s == null ? -2 : place, true);        // separate window: Android keeps the focus inside and the Back key closes it
        m.setExitTransition(new Fade().setDuration(120));
        content.setAlpha(0); content.setScaleX(0.94f); content.setScaleY(0.94f); content.setPivotX(l / 2f); content.addOnLayoutChangeListener((v, a, b, c, bottom, e, f, g, h) -> v.setPivotY(bottom));      // it grows out of the bar
        content.animate().withLayer().alpha(1).scaleX(1).scaleY(1).setDuration(200).setInterpolator(new DecelerateInterpolator(1.6f));
        m.setOnDismissListener(() -> { if (menu == m) { menu = null; gauge = null; infoValues = null; } });
        m.showAtLocation(bar, Gravity.BOTTOM | Gravity.LEFT, x, dp(32 + 68 + 12));
    }

    // --- welcome: pair the bridge ----------------------------------------------------------
    private boolean isPaired() { return prefs.contains("key"); }
    private boolean isReady() { return isPaired() && prefs.contains("ent"); }

    private void buildWelcome(FrameLayout root) {
        welcome = new FrameLayout(this);
        welcome.setVisibility(View.GONE);
        small = label(getString(R.string.app), 17, Color.WHITE); small.setTypeface(Typeface.DEFAULT_BOLD); small.setLetterSpacing(-0.02f);
        welcome.addView(small, place(-2, -2, Gravity.TOP | Gravity.LEFT, 36));
        column = new LinearLayout(this); column.setOrientation(LinearLayout.VERTICAL);
        title = label("", 0, Color.WHITE); title.setTypeface(Typeface.DEFAULT_BOLD); title.setLetterSpacing(-0.045f); title.setIncludeFontPadding(false);
        subtitle = label("", 20, Color.WHITE); subtitle.setLineSpacing(dp(4), 1); subtitle.setPadding(0, dp(12), 0, 0);
        column.addView(title); column.addView(subtitle);
        field = new EditText(this); field.setSingleLine(); field.setInputType(android.text.InputType.TYPE_CLASS_PHONE); field.setHint("10.0.0.20"); field.setVisibility(View.GONE);
        field.setTextSize(18); field.setTypeface(Typeface.DEFAULT_BOLD); field.setTextColor(states(INK, Color.WHITE)); field.setHintTextColor(0xFF8A8694); field.setPadding(dp(24), 0, dp(24), 0);
        if (Build.VERSION.SDK_INT >= 29) { GradientDrawable stroke = solid(1, INK); stroke.setSize(dp(2), 0); field.setTextCursorDrawable(stroke); }      // the one of Android is white on white
        button(field, 28, LIGHT, 0x26FFFFFF, null);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setOnEditorActionListener((v, a, key) -> { submit(); return false; });
        LinearLayout.LayoutParams c = new LinearLayout.LayoutParams(dp(320), dp(56)); c.topMargin = dp(20); column.addView(field, c);
        welcome.addView(column, place(dp(570), -2, Gravity.TOP | Gravity.LEFT, 96));
        bridgeBox = new BridgeBox();
        bridgeBox.setAlpha(0);
        welcome.addView(bridgeBox, place(dp(209), dp(209), Gravity.TOP | Gravity.RIGHT, 130));
        welcomeBar = new SlidingRow(LIGHT, 28);
        welcomeBar.setGravity(Gravity.CENTER_VERTICAL);
        welcomeBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        welcomeBar.setBackground(new Glass(welcomeBar, 34));
        FrameLayout.LayoutParams p = place(-1, dp(68), Gravity.BOTTOM, 0); p.bottomMargin = dp(32);
        welcome.addView(welcomeBar, p);
        for (View v : new View[]{welcome, column, bridgeBox}) v.forceHasOverlappingRendering(false);      // fades without a temporary layer
        root.addView(welcome);
    }
    /** The whole welcome screen keeps the same margin (76 dp on each side). */
    private FrameLayout.LayoutParams place(int w, int h, int where, int top) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, where); p.setMargins(dp(76), dp(top), dp(76), 0); return p;
    }

    /** Shows a stage: big title on the left, state of the bridge and button in the bar. */
    private void stage(int e, int t, int s, int bridgeState, boolean address, int action, Runnable onPress) {
        boolean big = e == START && !isPaired(), same = stage != CLOSED && getString(t).contentEquals(title.getText());
        if (stage == CLOSED) { bar.setVisibility(View.INVISIBLE); welcome.animate().cancel(); welcome.setAlpha(1); welcome.setVisibility(View.VISIBLE); }
        stage = e;
        small.setVisibility(big ? View.INVISIBLE : View.VISIBLE);
        title.setTextSize(big ? 80 : 46); title.setText(t); subtitle.setText(s);
        if (!same) {
            column.setAlpha(0); column.setTranslationY(dp(14));
            column.animate().alpha(1).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator());
        }
        field.setVisibility(e == TYPING ? View.VISIBLE : View.GONE);
        backdrop.darken(1, e == WAITING || e == FAILED || e == TYPING ? 0.5f : 0);
        backdrop.setLayerType(e == WAITING ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);      // still while waiting: drawn once, to keep up 60 images/s
        float v = e == WAITING ? 1 : 0;
        bridgeBox.animate().alpha(v).scaleX(0.9f + 0.1f * v).scaleY(0.9f + 0.1f * v).setDuration(350);

        welcomeBar.removeAllViews(); lightsValue = null; countdown = null;
        ImageView i = new ImageView(this);
        i.setImageDrawable(bridge(isPaired() ? 255 : 110));
        i.setScaleType(ImageView.ScaleType.CENTER); i.setBackground(solid(28, 0x26FFFFFF));
        welcomeBar.addView(i, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView bridge = setting(welcomeBar, R.string.hue_bridge, null); bridge.setText(bridgeState);
        View block = (View) bridge.getParent(); block.setFocusable(false); block.setClickable(false); block.getLayoutParams().width = -2;
        if (e == READY) lightsValue = setting(welcomeBar, R.string.area, this::chooseArea);
        welcomeBar.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        if (e == WAITING) {
            countdown = label("", 18, Color.WHITE); countdown.setTypeface(Typeface.DEFAULT_BOLD); countdown.setPadding(0, 0, dp(18), 0);
            welcomeBar.addView(countdown);
        }
        if (address) pill(R.string.enter_address, this::typeAddress);
        pill(action, onPress).requestFocus();
        backdrop.glows.invalidate();
        refresh();
    }
    private View pill(int name, Runnable action) {
        TextView t = label(getString(name), 18, 0);
        t.setTextColor(states(INK, Color.WHITE)); t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(-0.01f);
        t.setGravity(Gravity.CENTER); t.setPadding(dp(26), 0, dp(26), 0); t.setMinWidth(dp(150));
        button(t, 28, 0, 0, v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(56)); p.setMarginStart(dp(4));
        welcomeBar.addView(t, p);
        return t;
    }

    private void showStart() {
        discover();
        if (isPaired()) stage(START, R.string.change_bridge, R.string.change_bridge_detail, areas == null && missingSince > 0 ? R.string.unreachable : R.string.connected, false, R.string.search, this::connect);
        else stage(START, R.string.app, R.string.welcome_detail, R.string.not_connected, false, R.string.connect, this::connect);
    }
    /** One bridge: go. Several: let them choose. None: search a little longer. */
    private void connect() {
        String[] addresses = bridges.keySet().toArray(new String[0]);
        if (addresses.length == 1) { startPairing(addresses[0]); return; }
        if (addresses.length > 1) {
            if (stage != START) showStart();
            list(welcomeBar.getChildAt(welcomeBar.getChildCount() - 1), 230, bridges.values().toArray(new String[0]), null, -1, i -> startPairing(addresses[i]));
            return;
        }
        stopDiscovery(); discover();
        stage(SEARCHING, R.string.searching_bridge, R.string.searching_bridge_detail, R.string.search_in_progress, false, R.string.cancel, this::showStart);
       searchFor(8000);
    }
    private final Runnable searchTimeout = () -> {
        if (stage != SEARCHING) return;
        if (!bridges.isEmpty()) connect();
        else fail(R.string.no_bridge, R.string.check_bridge, R.string.not_found, true, this::connect);
    };
    private void searchFor(int ms) { ui.removeCallbacks(searchTimeout); ui.postDelayed(searchTimeout, ms); }
    private void fail(int t, int s, int bridgeState, boolean address, Runnable retry) { stage(FAILED, t, s, bridgeState, address, R.string.try_again, retry); }

    /** The bridge is paired and its areas are known: the lights turn on, the wave leaves from the button drawn on screen. */
    private void finishPairing() {
        if (areas == null) { fail(R.string.bridge_silent, R.string.check_bridge, R.string.unreachable, false, () -> loadAreas(this::finishPairing)); return; }
        if (areas.isEmpty()) { fail(R.string.area_missing, R.string.area_missing_detail, R.string.connected, false, () -> loadAreas(this::finishPairing)); return; }
        if (areaIndex() < 0) prefs.edit().putString("ent", areas.get(0)[0]).apply();
        wanted = true; start();
        stage(READY, R.string.lights_ready, R.string.lights_ready_detail, R.string.connected, false, R.string.get_started, this::closeWelcome);
    }
    private void closeWelcome() {
        stage = CLOSED; pending = null; stopDiscovery();
        bar.setVisibility(View.VISIBLE); powerButton.requestFocus();
        welcome.animate().alpha(0).setDuration(250).withEndAction(() -> { if (stage == CLOSED) welcome.setVisibility(View.GONE); });
        backdrop.darken(0, 0);
        refresh();
    }
    @Override public void onBackPressed() {
        if (stage == READY || stage == START && isReady()) closeWelcome();
        else if (stage == CLOSED || stage == START) super.onBackPressed();
        else { pending = null; showStart(); }
    }

    /** Looks for bridges on the local network (mDNS); the list fills up along the way. */
    private void discover() {
        if (listener != null) return;
        getSystemService(NsdManager.class).discoverServices("_hue._tcp", NsdManager.PROTOCOL_DNS_SD, listener = new NsdManager.DiscoveryListener() {
            public void onServiceFound(NsdServiceInfo s) { ui.post(() -> resolve(s)); }
            public void onServiceLost(NsdServiceInfo s) {}
            public void onDiscoveryStarted(String t) {}
            public void onDiscoveryStopped(String t) {}
            public void onStartDiscoveryFailed(String t, int e) { listener = null; }
            public void onStopDiscoveryFailed(String t, int e) {}
        });
    }
    private void resolve(NsdServiceInfo s) {
        if (listener == null) return;
        getSystemService(NsdManager.class).resolveService(s, new NsdManager.ResolveListener() {
            public void onResolveFailed(NsdServiceInfo i, int e) { if (e == NsdManager.FAILURE_ALREADY_ACTIVE) ui.postDelayed(() -> resolve(s), 500); }   // one resolution at a time
            public void onServiceResolved(NsdServiceInfo i) {
                for (InetAddress a : Build.VERSION.SDK_INT >= 34 ? i.getHostAddresses() : Collections.singletonList(i.getHost()))
                    if (a instanceof Inet4Address) ui.post(() -> { bridges.put(a.getHostAddress(), i.getServiceName()); if (stage == SEARCHING)searchFor(1000); });      // 1 s more to see others
            }
        });
    }
    private void stopDiscovery() {
        if (listener != null) getSystemService(NsdManager.class).stopServiceDiscovery(listener);
        listener = null;
    }
    /** The network does not show the bridge: its address, typed by hand. */
    private void typeAddress() {
        stage(TYPING, R.string.bridge_address, R.string.bridge_address_detail, R.string.not_found, false, R.string.connect, this::submit);
        field.requestFocus(); field.post(() -> getSystemService(InputMethodManager.class).showSoftInput(field, 0));
    }
    private void submit() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(field.getWindowToken(), 0);      // here: once the field is left, Android ignores the request
        String a = field.getText().toString().trim();
        if (android.util.Patterns.IP_ADDRESS.matcher(a).matches()) startPairing(a);
        else { subtitle.setText(R.string.incomplete_address); field.requestFocus(); }
    }
    /** Asks the bridge every second until its button is pressed, then keeps the keys on the TV. */
    private void startPairing(String address) {
        pending = address; deadline = SystemClock.uptimeMillis() + DURATION;
        stage(WAITING, R.string.press_button, R.string.press_button_detail, R.string.waiting_button, false, R.string.cancel, this::onBackPressed);
        final long limit = deadline;
        new Thread(() -> {
            String[] keys = null; boolean silent = false;
            while (keys == null && !silent && address.equals(pending) && limit == deadline && SystemClock.uptimeMillis() < limit) {
                try { keys = HueNet.pair(address); } catch (Exception e) { android.util.Log.w(SyncService.TAG, "pairing", e); silent = true; }
                if (keys == null && !silent) SyncService.sleep(1000);
            }
            final String[] c = keys; final boolean m = silent;
            runOnUiThread(() -> {
                if (!address.equals(pending) || limit != deadline) return;      // cancelled in the meantime
                pending = null;
                if (m) fail(R.string.bridge_silent, R.string.check_bridge, R.string.unreachable, true, () -> startPairing(address));
                else if (c == null) fail(R.string.time_up, R.string.time_up_detail, R.string.not_connected, true, () -> startPairing(address));
                else {
                    stopDiscovery();
                    if (running()) toggle(false);
                    prefs.edit().putString("bridge", address).putString("key", c[0]).putString("psk", c[1]).remove("ent").apply();
                    areas = null;
                    loadAreas(this::finishPairing);
                }
            });
        }).start();
    }

    // --- areas of the bridge ----------------------------------------------------------------
    /** Asks the bridge for its areas, then does what comes next. */
    private void loadAreas(Runnable next) {
        if (next != null) thenDo = next;
        if (searching || !isPaired()) return;
        searching = true; refresh(); final HueNet bridge = HueNet.from(prefs);
        new Thread(() -> {
            List<String[]> l = null;
            try { l = bridge.areas(); } catch (Exception e) {}
            final List<String[]> received = l;
            runOnUiThread(() -> {
                searching = false; if (!bridge.key.equals(prefs.getString("key", ""))) { loadAreas(null); return; }      // paired again in the meantime
                areas = received; missingSince = received == null || areaIndex() < 0 ? SystemClock.uptimeMillis() : 0; refresh();
                Runnable r = thenDo; thenDo = null;
                if (r != null && !isDestroyed()) r.run();
            });
        }).start();
    }
    private String lightCount(String n) { int i = Integer.parseInt(n); return i == 0 ? getString(R.string.no_light) : getResources().getQuantityString(R.plurals.lights, i, i); }
    private int areaIndex() {
        String id = prefs.getString("ent", "");
        for (int i = 0; i < areas.size(); i++) if (areas.get(i)[0].equals(id)) return i;
        return -1;
    }

    // --- state ----------------------------------------------------------------------------
    private boolean running() { return SyncService.INSTANCE != null; }
    private void start() { startForegroundService(new Intent(this, SyncService.class)); }
    private void stop()  { stopService(new Intent(this, SyncService.class)); }

    /** The screen reacts as soon as the button is pressed, without waiting for Android to start or stop the service. */
    private void toggle(boolean on) { wanted = on; if (on) start(); else stop(); refresh(); }
    private boolean active() {
        if (wanted != null && wanted == running()) wanted = null;
        return wanted != null ? wanted : running();
    }

    private void refresh() {
        boolean on = active();
        int level = prefs.getInt("brightness", 100), area = areas == null ? -1 : areaIndex(); boolean searchShown = searching && (missingSince == 0 || thenDo != null);      // repeated searches are not shown
        crossfade(styleValue, styles[prefs.getInt("style", SyncService.STYLE)]);
        brightnessValue.setText(getString(R.string.percent, level));
        crossfade(areaValue, searchShown ? getString(R.string.searching) : areas == null ? getString(R.string.unreachable) : area < 0 ? getString(R.string.choose_one) : areas.get(area)[1]);
        if (gauge != null) gauge.value(level);
        powerButton.setContentDescription(getString(on ? R.string.stop_sync : R.string.start_sync));
        float glow = on ? level / 100f : 0;
        backdrop.turnOn(on);
        if (glow != haloGlow) halo.animate().alpha(haloGlow = glow).setDuration(500).setStartDelay(on ? backdrop.pending() : 0);
        String st = SyncService.status;
        if (countdown != null) countdown.setText(Math.max(0, (deadline - SystemClock.uptimeMillis() + 999) / 1000) + " s");
        if (lightsValue != null && area >= 0) { String[] z = areas.get(area); lightsValue.setText(z[1] + (z[2].equals("0") ? "" : ", " + lightCount(z[2]))); }
        boolean rootless = SyncService.noRoot || on && SyncService.rootError, blind = on && (SyncService.rootError || Adb.asked), following = st.startsWith("sync");      // rootless: said on every screen, as long as it is true
        show(incompatibleBanner, on && SyncService.unreadable); show(noRootBanner, rootless && !blind && !(on && SyncService.unreadable)); show(noAccessBanner, rootless && blind); show(offBanner, stage == CLOSED && !on);
        boolean waiting = stage == CLOSED && on && !following, taken = st.startsWith("waiting"), removed = st.startsWith("access"), deleted = st.startsWith("area"), explained = taken || removed || deleted, lost = areas == null && !searchShown;      // explained: the bridge has answered, we know what is missing
        if (deleted && area >= 0 || removed && areas != null || stage == CLOSED && missingSince > 0 && SystemClock.uptimeMillis() - missingSince > 3000) loadAreas(null);      // the list of areas is outdated, or ours is not in it
        show(inUseBanner, waiting && taken); show(removedBanner, waiting && removed); show(deletedBanner, waiting && deleted); show(unreachableBanner, stage == CLOSED && on && !explained && lost); show(reachingBanner, waiting && !explained && !lost);
        if (infoValues != null) {
            crossfade(infoValues[0], getString(!on ? R.string.off : following ? R.string.running : taken ? R.string.waiting : R.string.connecting));
            crossfade(infoValues[1], getString(searchShown ? R.string.searching : removed ? R.string.access_removed : areas == null ? R.string.unreachable : R.string.connected));
            crossfade(infoValues[2], getString(SyncService.noRoot ? R.string.root_required : SyncService.noMonitor ? R.string.not_supported : R.string.supported));
        }
        FrameLayout.LayoutParams where = (FrameLayout.LayoutParams) top.getLayoutParams(); int side = Gravity.TOP | (stage == CLOSED ? Gravity.CENTER_HORIZONTAL : Gravity.RIGHT);      // on the welcome screen, the name of the app is on the left
        if (where.gravity != side) { where.gravity = side; top.setLayoutParams(where); }
    }
    @Override protected void onStart() { super.onStart(); Adb.asked = false; }      // back in LumaSync: a refused permission can be asked again. The request itself, shown on top, does not go through here
    @Override protected void onResume() {
        super.onResume(); visible = true; new Thread(SyncService::hasRoot).start();
        if (stage == CLOSED) loadAreas(null);
        else if (stage == SEARCHING) connect();
        else if (stage != READY) discover();
        ui.post(new Runnable() { public void run() { refresh(); ui.postDelayed(this, stage == WAITING ? 200 : 500); } });
    }
    @Override protected void onPause() {
        super.onPause(); visible = false; ui.removeCallbacksAndMessages(null);
        if (menu != null) menu.dismiss();
        stopDiscovery();
    }

    // --- visual building blocks ------------------------------------------------------------
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private static ColorStateList states(int focus, int idle) { return new ColorStateList(new int[][]{FOCUS, IDLE}, new int[]{focus, idle}); }
    private GradientDrawable solid(int radius, int color) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private static void singleLine(TextView t) { t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END); }
    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color); return t;
    }

    /** 1 = colors; towards 0, black and white, slightly darker. */
    private static ColorFilter tint(float color) {
        if (color == 1) return null;
        ColorMatrix m = new ColorMatrix(), dark = new ColorMatrix(); float k = 0.8f + 0.2f * color;
        m.setSaturation(color); dark.setScale(k, k, k, 1); m.postConcat(dark);
        return new ColorMatrixColorFilter(m);
    }

    /** Landscape: black and white when paused. When turned on, a wave leaves from the button, brings the colors back and lets an iridescent glow run along the edges. */
    private class Backdrop extends View {
        private static final String COMMON =
              "uniform float2 size; uniform float2 center; uniform float front;"
            + "float gap(float r) { return (r - front * length(size) * 1.1) * 1080.0 / size.y; }"                         // distance to the front of the wave
            + "float crest(float e) { return exp(-e * e / 16000.0) * (1.0 - front * front); }"
            + "half visible(float e) { return half(1.0 - smoothstep(-110.0, 60.0, e)); }";
        private static final String WAVE = "uniform shader backdrop; uniform float side; uniform float night;" + COMMON
            + "half4 main(float2 xy) {"
            + "  float2 d = xy - center; float r = length(d) + 0.01; float e = gap(r);"
            + "  float2 uv = xy; if (abs(e) < 330.0) { uv -= d * (crest(e) * sin(e / 32.0) * 26.0 * size.y / 1080.0 / r); }"      // further away, the distortion is zero
            + "  half3 c = backdrop.eval(uv).rgb;"
            + "  c = mix(half3(dot(c, half3(0.213, 0.715, 0.072)) * 0.8), c, visible(e));"
            + "  if (side + night > 0.0) { half x = half(xy.x / size.x) * 2.0; half shade = 1.0 - (1.0 - half(night)) * (1.0 - half(side) * (x < 1.0 ? 0.75 - 0.35 * x : 0.8 - 0.4 * x));"      // same veils as veil()
            + "    c = mix(c, half3(0.039, 0.027, 0.078), shade); }"
            + "  return half4(c, 1.0); }";
        private static final String GLOW = "uniform float glow; uniform float time; uniform float hold; uniform float counting; uniform float left; uniform float3 box;" + COMMON
            + "half3 iridescent(float x) { half a = half(fract(x) * 4.0); half3 blue = half3(0.30, 0.55, 1.0);"
            + "  half3 c = mix(blue, half3(0.68, 0.35, 1.0), smoothstep(0.0, 1.0, a)); c = mix(c, half3(1.0, 0.30, 0.58), smoothstep(1.0, 2.0, a));"
            + "  c = mix(c, half3(1.0, 0.62, 0.25), smoothstep(2.0, 3.0, a)); return mix(c, blue, smoothstep(3.0, 4.0, a)); }"
            + "half4 main(float2 small) {"
            + "  float2 xy = small * " + GRAIN + ".0; float dist = length(xy - center); float e = gap(dist); float lit = 0.0; half3 aura = half3(0.0);"
            + "  float b = min(min(xy.x, size.x - xy.x), min(xy.y, size.y - xy.y)) * 1080.0 / size.y, a = atan(xy.y - size.y * 0.5, xy.x - size.x * 0.5) / 6.28319;"
            + "  float wide = 34.0 + 14.0 * sin(a * 12.56637 + time * 3.0) + 9.0 * sin(a * 25.13274 - time * 4.3);"
            // countdown: place along the border of the screen, clockwise from the middle of the top; the light fades away in that direction
            + "  if (counting > 0.0) {"
            + "    float2 m = size * 0.5; float2 q = min(xy, size - xy);"
            + "    float s = q.y < q.x ? (xy.y < m.y ? xy.x - m.x : m.x + size.y + size.x - xy.x) : (xy.x > m.x ? m.x + xy.y : m.x + size.y * 2.0 + size.x - xy.y);"
            + "    s = fract(s / (2.0 * (size.x + size.y)));"
            + "    float gone = 1.0 - left; lit = smoothstep(-0.03, 0.0, s - gone) * max(smoothstep(0.0, 0.03, 1.0 - s), 1.0 - min(1.0, gone * 30.0));"
            // aura of the drawn bridge: distance to its rounded square
            + "    float2 d = xy - box.xy; float corner = box.z * 0.45; float outside = max(0.0, length(max(abs(d) - (box.z - corner), 0.0)) - corner) * 1080.0 / size.y;"
            + "    aura = iridescent(atan(d.y, d.x) / 6.28319 + time * 0.08) * half(exp(-outside / 70.0) * counting * 0.85);"
            + "  }"
            + "  float strong = max(float(visible(e)) * max(glow, hold), lit * counting);"
            + "  half3 border = iridescent(a * 2.0 - time * 0.35) * half(exp(-b / wide) * strong);"
            + "  half3 ring = iridescent(dist / size.x - time * 0.3) * half(crest(e) * 0.75 * step(0.001, front));"
            + "  return half4(1.0 - (1.0 - border) * (1.0 - ring) * (1.0 - aura), 1.0); }";
        private final Bitmap image = BitmapFactory.decodeResource(getResources(), R.drawable.landscape);
        private final BitmapShader pattern = new BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final RuntimeShader wave = SHADERS ? new RuntimeShader(WAVE) : null, light = SHADERS ? new RuntimeShader(GLOW) : null;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG), v = new Paint();
        private final Matrix place = new Matrix();
        private float color, glow, hold, counting; private Boolean on; private ValueAnimator anim;
        private float side, night, targetSide, targetNight;              // dark veils of the welcome screen: side of the text, whole screen
        private final int[] center = new int[2]; private final long t0 = SystemClock.uptimeMillis();
        /** Glows computed small then enlarged: they are blurry, and this way the TV keeps up 60 images/s. */
        final View glows = new View(MainActivity.this) {
            private final Paint q = new Paint();
            @Override protected void onDraw(Canvas c) {
                hold = toward(hold, stage == READY ? 0.9f : 0); counting = toward(counting, stage == WAITING ? 1 : 0);
                if (!SHADERS || glow == 0 && hold == 0 && counting == 0) return;
                long t = SystemClock.uptimeMillis();
                setUp(light); light.setFloatUniform("glow", glow); light.setFloatUniform("time", (t - t0) / 1000f);
                light.setFloatUniform("hold", hold); light.setFloatUniform("counting", counting);
                light.setFloatUniform("left", Math.max(0, Math.min(1, (deadline - t) / (float) DURATION)));
                float r = bridgeBox.getWidth() / 2f; light.setFloatUniform("box", bridgeBox.getLeft() + r, bridgeBox.getTop() + r, r * bridgeBox.getScaleX());
                q.setShader(light); c.drawPaint(q);
                if (hold + counting > 0) postInvalidateOnAnimation();
            }
        };
        Backdrop() {
            super(MainActivity.this);
            Paint screen = new Paint(Paint.FILTER_BITMAP_FLAG); screen.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            glows.setLayerType(LAYER_TYPE_HARDWARE, screen);
            glows.setPivotX(0); glows.setPivotY(0); glows.setScaleX(GRAIN); glows.setScaleY(GRAIN);
        }
        void darken(float c, float n) { targetSide = c; targetNight = n; invalidate(); }
        private void veil(Canvas c) {
            if (side > 0) {
                v.setShader(new LinearGradient(0, 0, getWidth(), 0, new int[]{0xBF0A0714, 0x660A0714, 0x000A0714}, null, Shader.TileMode.CLAMP));
                v.setAlpha(Math.round(255 * side)); c.drawPaint(v);
            }
            if (night > 0) { v.setShader(null); v.setColor(NIGHT); v.setAlpha(Math.round(255 * night)); c.drawPaint(v); }
        }
        private void setUp(RuntimeShader s) {
            s.setFloatUniform("size", getWidth(), getHeight()); s.setFloatUniform("front", color);
            s.setFloatUniform("center", center[0], center[1]);
        }
        /** Time before the halo takes over from the glow (ms). */
        long pending() { return anim != null && anim.isStarted() ? 1500 + anim.getStartDelay() : 0; }
        void turnOn(boolean v) {
            if (on != null && on == v) return;
            boolean first = on == null; on = v;
            View source = stage == CLOSED ? powerButton : bridgeBox;         // the wave leaves from the pressed button
            source.getLocationOnScreen(center); center[0] += source.getWidth() / 2; center[1] += source.getHeight() / 2;
            if (first) { color = v ? 1 : 0; return; }
            if (anim != null) anim.cancel();
            float initial = color; TimeInterpolator soft = new DecelerateInterpolator(1.4f), smooth = new AccelerateDecelerateInterpolator();
            anim = ValueAnimator.ofFloat(0, 1).setDuration(v ? 2600 : 700);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(x -> {
                float f = x.getAnimatedFraction();
                color = v ? initial + (1 - initial) * soft.getInterpolation(Math.min(1, f / 0.6f)) : initial * (1 - smooth.getInterpolation(f));
                glow = v ? Math.min(1, f / 0.15f) * (1 - smooth.getInterpolation(Math.max(0, (f - 0.6f) / 0.4f))) : 0;
                invalidate(); glows.invalidate(); bar.invalidate(); welcomeBar.invalidate(); for (int i = 0; i < top.getChildCount(); i++) top.getChildAt(i).invalidate();
            });
            anim.setStartDelay(v && !hasWindowFocus() ? 500 : 0);        // app opening: after Android's own fade
            anim.start();
        }
        @Override protected void onDraw(Canvas c) {
            side = toward(side, targetSide); night = toward(night, targetNight);
            if (side != targetSide || night != targetNight) { postInvalidateOnAnimation(); welcomeBar.postInvalidateOnAnimation(); }
            place.setScale(getWidth() / (float) image.getWidth(), getHeight() / (float) image.getHeight());
            pattern.setLocalMatrix(place);
            if (!SHADERS || color == 0 || color == 1) { p.setShader(pattern); p.setColorFilter(tint(color)); c.drawPaint(p); veil(c); }
            else {
                wave.setInputShader("backdrop", pattern); setUp(wave);
                wave.setFloatUniform("side", side); wave.setFloatUniform("night", night);
                p.setShader(wave); p.setColorFilter(null); c.drawPaint(p);
            }
        }
    }

    private static float toward(float v, float target) { return Math.abs(target - v) < 0.01f ? target : v + (target - v) * 0.1f; }

    /** Drawing of the bridge: dark box and big round button; a ring leaves it to show where to press. */
    private class BridgeBox extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        BridgeBox() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), m = w / 2, t = SystemClock.uptimeMillis() % 1800 / 1800f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0C0B12); c.drawRoundRect(0, 0, w, w, dp(47), dp(47), p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1)); p.setColor(0x33FFFFFF); c.drawRoundRect(dp(0.5f), dp(0.5f), w - dp(0.5f), w - dp(0.5f), dp(47), dp(47), p);
            p.setStrokeWidth(dp(1.5f)); p.setColor(0x55FFFFFF); c.drawCircle(m, m, dp(56), p);
            p.setAlpha(Math.round(0x66 * (1 - t))); c.drawCircle(m, m, dp(56) + dp(34) * t, p);
            p.setStyle(Paint.Style.FILL); p.setColor(LIGHT); c.drawCircle(m, m, dp(43), p);
            if (stage == WAITING) postInvalidateOnAnimation();
        }
    }

    /** Smoked glass: the blurred landscape, seen exactly where the panel is, under a dark veil. */
    private class Glass extends Drawable {
        private final View view; private final float radius; private final int[] where = new int[2];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), smoke = new Paint(Paint.ANTI_ALIAS_FLAG), dark = new Paint(Paint.ANTI_ALIAS_FLAG), shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BitmapShader image = new BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final Matrix place = new Matrix();
        Glass(View view, int radius) { this.view = view; this.radius = dp(radius); smoke.setColor(0xC7140C1C); dark.setColor(NIGHT); shine.setStyle(Paint.Style.STROKE); shine.setStrokeWidth(dp(1)); }
        @Override protected void onBoundsChange(Rect r) { shine.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0x47FFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP)); }      // the light comes from above
        @Override public void draw(Canvas c) {
            android.util.DisplayMetrics e = getResources().getDisplayMetrics(); Rect r = getBounds();
            view.getLocationOnScreen(where);
            place.setScale(e.widthPixels / (float) blurred.getWidth(), e.heightPixels / (float) blurred.getHeight());
            place.postTranslate(-where[0], -where[1]);
            image.setLocalMatrix(place); p.setShader(image); p.setColorFilter(tint(backdrop.color));
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, radius, radius, p);
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, radius, radius, smoke);
            if (backdrop.night > 0) { dark.setAlpha(Math.round(255 * backdrop.night)); c.drawRoundRect(r.left, r.top, r.right, r.bottom, radius, radius, dark); }
            float d = dp(1) / 2f; c.drawRoundRect(r.left + d, r.top + d, r.right - d, r.bottom - d, radius - d, radius - d, shine);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Row or menu whose highlight slides from one item to the next: the leading edge goes first, the other one catches up. */
    private class SlidingRow extends LinearLayout {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final float radius; private final RectF from = new RectF(), current = new RectF(); private View focused; private ValueAnimator anim;
        SlidingRow(int color, int radius) { super(MainActivity.this); p.setColor(color); this.radius = dp(radius); }
        @Override public void requestChildFocus(View c, View f) {
            super.requestChildFocus(c, f); focused = c instanceof Gauge ? null : c; if (anim != null) anim.cancel(); anim = null;
            if (!current.isEmpty()) { from.set(current); anim = ValueAnimator.ofFloat(0, 1).setDuration(260); anim.setInterpolator(new LinearInterpolator()); anim.addUpdateListener(x -> invalidate()); anim.start(); }
            invalidate();
        }
        @Override public void clearChildFocus(View c) { super.clearChildFocus(c); invalidate(); }
        private float slide(float a, float b, boolean leading, float f) { float g = 1 - (leading ? Math.min(1, f * 2) : f); return b + (a - b) * g * g * g; }
        @Override protected void dispatchDraw(Canvas c) {
            if (focused != null && getFocusedChild() == focused) {
                float f = anim == null ? 1 : anim.getAnimatedFraction(), g = focused.getLeft(), h = focused.getTop(), d = focused.getRight(), b = focused.getBottom();
                current.set(slide(from.left, g, g < from.left, f), slide(from.top, h, h < from.top, f), slide(from.right, d, d > from.right, f), slide(from.bottom, b, b > from.bottom, f));
                c.drawRoundRect(current, radius, radius, p);
            }
            super.dispatchDraw(c);
        }
    }

    /** Brightness: fills from the bottom; up/down = 10% more or less, right away on the lights. */
    private class Gauge extends View {
        private float value = -1; private int target = -1; private ValueAnimator filling;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path shape = new Path();
        Gauge() { super(MainActivity.this); setFocusable(true); setDefaultFocusHighlightEnabled(false); }
        void value(int n) {
            if (n == target) return;
            if (filling != null) filling.cancel();
            filling = ValueAnimator.ofFloat(target < 0 ? n : value, n).setDuration(200);
            target = n; setContentDescription(getString(R.string.brightness) + " " + getString(R.string.percent, n));
            filling.addUpdateListener(a -> { value = (Float) a.getAnimatedValue(); invalidate(); });
            filling.start();
        }
        @Override public boolean onKeyDown(int code, KeyEvent ev) {
            int direction = code == KeyEvent.KEYCODE_DPAD_UP ? 1 : code == KeyEvent.KEYCODE_DPAD_DOWN ? -1 : 0;
            if (direction == 0) return super.onKeyDown(code, ev);
            prefs.edit().putInt("brightness", Math.max(10, Math.min(100, prefs.getInt("brightness", 100) + 10 * direction))).apply();
            refresh();
            return true;
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2, cy = h - dp(24);
            shape.reset(); shape.addRoundRect(0, 0, w, h, dp(11), dp(11), Path.Direction.CW);
            c.clipPath(shape);
            c.drawColor(0x26FFFFFF);
            p.setColor(LIGHT); c.drawRect(0, h * (1 - value / 100), w, h, p);
            p.setColor(value * h / 100 > dp(24) ? INK : Color.WHITE);
            p.setStrokeWidth(dp(2)); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(cx, cy, dp(4.5f), p);
            for (int i = 0; i < 8; i++) {
                float x = (float) Math.cos(Math.PI * i / 4), y = (float) Math.sin(Math.PI * i / 4);
                c.drawLine(cx + x * dp(8), cy + y * dp(8), cx + x * dp(10.5f), cy + y * dp(10.5f), p);
            }
        }
    }
}
