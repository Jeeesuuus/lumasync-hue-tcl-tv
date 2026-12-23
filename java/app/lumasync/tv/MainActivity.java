package app.lumasync.tv;

import android.animation.*;
import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.util.*;

/** Ecran principal et reglages, pilotes a la telecommande. */
public class MainActivity extends Activity {
    static volatile boolean visible;                 // l'app est a l'ecran : les lampes suivent l'aurore
    private static final String[] NIVEAUX = {"Subtile", "Modérée", "Élevée", "Intense"};
    private static final String[] MENU = {"Zone de divertissement", "Synchronisation automatique", "À propos de l'app"};
    private static final int SOMBRE = 0xFF2B3436;

    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout ecran;
    private LinearLayout reglages, menu, contenu;    // reglages = menu a gauche + contenu de la section a droite
    private View chargeur, curseur;
    private int section;
    private TextView chipReglages, modeVideo, modeJeu, valIntensite, valLuminosite, note;
    private TextView vEtat;
    private LevelPill intensite, luminosite;
    private SyncButton sync;
    private List<String[]> aires;                    // {id, nom} des zones creees dans l'app Hue

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("hue", MODE_PRIVATE);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundResource(R.drawable.aurora);
        ecran = new FrameLayout(this);
        ecran.setClipChildren(false);
        root.addView(ecran);

        chipReglages = chip("Réglages", R.drawable.ic_gear);
        fondReglages(false);
        View.OnFocusChangeListener anneau = chipReglages.getOnFocusChangeListener();
        chipReglages.setOnFocusChangeListener((v, f) -> { anneau.onFocusChange(v, f); fondReglages(f); });
        chipReglages.setOnClickListener(v -> ouvrirReglages());
        ecran.addView(chipReglages, pos(-2, 40, Gravity.TOP | Gravity.END, 31, 43));

        FrameLayout cadre = new FrameLayout(this);
        cadre.setBackground(rond(20, 0x4DFFFFFF, 0x66B8CCC4));
        cadre.setClipChildren(false);
        cadre.setElevation(dp(6));
        curseur = new View(this);                         // pastille blanche qui glisse d'un mode a l'autre
        curseur.setBackground(rond(20, 0xFFFFFFFF, 0xFFF1F3F3));
        cadre.addView(curseur, new FrameLayout.LayoutParams(0, dp(40)));
        LinearLayout modes = new LinearLayout(this);
        modes.setClipChildren(false);
        modeVideo = chip("Mode vidéo", R.drawable.ic_tv);
        modeJeu = chip("Mode jeu", R.drawable.ic_game);
        modeVideo.setOnClickListener(v -> mode(false));
        modeJeu.setOnClickListener(v -> mode(true));
        modes.addView(modeVideo, new LinearLayout.LayoutParams(-2, dp(40)));
        modes.addView(modeJeu, new LinearLayout.LayoutParams(-2, dp(40)));
        modes.addOnLayoutChangeListener((v, a, b1, c, d, e, f, g, h) -> { if (c - a != g - e) v.post(() -> glisser(0)); });
        cadre.addView(modes);
        ecran.addView(cadre, pos(-2, 40, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 197, 0));

        LinearLayout panneau = new LinearLayout(this);
        panneau.setGravity(Gravity.CENTER_VERTICAL);
        panneau.setClipChildren(false);
        panneau.setBackground(verre());
        panneau.setElevation(dp(10));
        valIntensite = valeur(); valLuminosite = valeur();
        intensite = new LevelPill(false); luminosite = new LevelPill(true);
        intensite.setContentDescription("Intensité"); luminosite.setContentDescription("Luminosité");
        sync = new SyncButton();
        sync.setOnClickListener(v -> { if (running()) stop(); else start(); refresh(); });
        panneau.addView(bloc("INTENSITÉ", valIntensite, Gravity.END), new LinearLayout.LayoutParams(0, -2, 1));
        panneau.addView(intensite, marge(100, 42, 12, 31));
        panneau.addView(sync, marge(100, 100, 0, 0));
        panneau.addView(luminosite, marge(100, 42, 31, 12));
        panneau.addView(bloc("LUMINOSITÉ", valLuminosite, Gravity.START), new LinearLayout.LayoutParams(0, -2, 1));
        ecran.addView(panneau, pos(656, 141, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 306, 0));

        note = texte("", 14, 0xE6FFFFFF);
        note.setGravity(Gravity.CENTER);
        ecran.addView(note, pos(-1, -2, Gravity.TOP, 466, 0));

        construireReglages();
        root.addView(reglages, pos(-1, -1, 0, 0, 0));
        chargeur = new Chargeur();
        chargeur.setVisibility(View.GONE);
        root.addView(chargeur, pos(-1, -1, 0, 0, 0));
        setContentView(root);

        if (!running() && prefs.getBoolean("auto", true)) start();
        refresh();
        sync.requestFocus();
    }

    // --- reglages -------------------------------------------------------------------------
    private void construireReglages() {
        reglages = new LinearLayout(this);
        reglages.setVisibility(View.GONE);
        menu = colonne();
        menu.setPadding(dp(21), dp(58), dp(21), 0);
        menu.setBackgroundColor(0xFF050B3C);
        TextView titre = texte("Réglages", 24, Color.WHITE);
        titre.setTypeface(Typeface.DEFAULT_BOLD);
        titre.setPadding(dp(12), 0, 0, dp(18));
        menu.addView(titre);
        for (int i = 0; i < MENU.length; i++) {
            final int n = i;
            LinearLayout l = ligne(menu, MENU[i], 14, "", 38, v -> { if (contenu.findFocus() == null && contenu.getChildCount() > 2) contenu.getChildAt(2).requestFocus(); });
            l.setOnFocusChangeListener((v, f) -> { if (f && section != n) afficher(n); });
        }
        FrameLayout droite = new FrameLayout(this);
        droite.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1450F0, 0xFF0720B0, 0xFF030A5C}));
        contenu = colonne();
        droite.addView(contenu, pos(450, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 72, 0));
        reglages.addView(menu, new LinearLayout.LayoutParams(dp(270), -1));
        reglages.addView(droite, new LinearLayout.LayoutParams(0, -1, 1));
    }
    private LinearLayout colonne() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }

    /** Ligne de menu ou de choix : blanche avec le focus, bleue si choisie. */
    private LinearLayout ligne(LinearLayout parent, String nom, int sp, String valeur, int hauteur, View.OnClickListener action) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(12), 0, dp(14), 0);
        StateListDrawable fond = new StateListDrawable();
        fond.addState(new int[]{android.R.attr.state_focused}, rond(6, 0xFFFFFFFF, 0xFFF4F4FA));
        fond.addState(new int[]{android.R.attr.state_selected}, rond(6, 0xFF3F6FDC, 0xFF3560C8));
        fond.addState(new int[0], new ColorDrawable(0));
        l.setBackground(fond);
        ColorStateList encre = new ColorStateList(new int[][]{{android.R.attr.state_focused}, {}}, new int[]{0xFF2A2F6B, Color.WHITE});
        for (String t : new String[]{nom, valeur}) {
            TextView v = texte(t, sp, 0);
            v.setTextColor(encre); v.setDuplicateParentStateEnabled(true); v.setSingleLine();
            v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            l.addView(v, t == nom ? new LinearLayout.LayoutParams(0, -2, 1) : new LinearLayout.LayoutParams(-2, -2));
        }
        l.setId(View.generateViewId());
        l.setFocusable(true); l.setClickable(true); l.setDefaultFocusHighlightEnabled(false);
        l.setOnClickListener(action);
        parent.addView(l, new LinearLayout.LayoutParams(-1, dp(hauteur)));
        return l;
    }

    /** Remplit la partie droite ; garde le focus sur la meme ligne si on vient d'y faire un choix. */
    private void afficher(int n) {
        View f = contenu.findFocus();
        int ligne = f == null ? -1 : contenu.indexOfChild(f);
        section = n; vEtat = null;
        for (int i = 0; i < MENU.length; i++) menu.getChildAt(i + 1).setSelected(i == n);
        if (f != null) menu.getChildAt(n + 1).requestFocus();        // le focus ne doit pas tomber au hasard pendant la reconstruction
        contenu.removeAllViews();
        TextView titre = texte(MENU[n], 24, Color.WHITE), aide = texte("", 15, 0xE6FFFFFF);
        titre.setTypeface(Typeface.DEFAULT_BOLD);
        titre.setGravity(Gravity.CENTER); aide.setGravity(Gravity.CENTER);
        aide.setPadding(0, dp(14), 0, dp(34));
        contenu.addView(titre, new LinearLayout.LayoutParams(-1, -2)); contenu.addView(aide, new LinearLayout.LayoutParams(-1, -2));
        if (n == 0) {
            aide.setText(aires == null || aires.isEmpty() ? "Pont Hue injoignable : vérifie qu'il est allumé et sur le même réseau."
                    : "Choisis la zone de divertissement à utiliser. Elles se créent dans l'app Hue du téléphone.");
            if (aires != null) for (int i = 0; i < aires.size(); i++) {
                String[] a = aires.get(i);
                choix(a[1], i == indexAire(), v -> prefs.edit().putString("ent", a[0]).apply());
            }
        } else if (n == 1) {
            boolean auto = prefs.getBoolean("auto", true);
            aide.setText("Démarrer la synchronisation automatiquement à l'ouverture de l'application.");
            ligne(contenu, MENU[1], 15, auto ? "Activé" : "Désactivé", 44, v -> { prefs.edit().putBoolean("auto", !auto).apply(); afficher(1); });
        } else {
            aide.setText("LumaSync TV, application personnelle non officielle.");
            vEtat = texte("", 15, Color.WHITE); vEtat.setGravity(Gravity.CENTER); vEtat.setLineSpacing(dp(8), 1);
            contenu.addView(vEtat, new LinearLayout.LayoutParams(-1, -2));
            refresh();
        }
        for (int i = 2, fin = contenu.getChildCount() - 1; i <= fin && n < 2; i++) {
            View l = contenu.getChildAt(i);
            l.setNextFocusLeftId(menu.getChildAt(n + 1).getId());    // gauche = retour a la section ouverte
            if (i == 2) l.setNextFocusUpId(l.getId());
            if (i == fin) l.setNextFocusDownId(l.getId());
        }
        if (ligne >= 2 && ligne < contenu.getChildCount()) contenu.getChildAt(ligne).requestFocus();
    }
    private void choix(String nom, boolean choisi, View.OnClickListener action) {
        ligne(contenu, nom, 15, choisi ? "✓" : "", 44, v -> { action.onClick(v); afficher(section); }).setSelected(choisi);
    }

    /** Comme l'original : ecran noir et anneau bleu le temps d'interroger le pont, puis les reglages. */
    private void ouvrirReglages() {
        chargeur.setVisibility(View.VISIBLE);
        ecran.setVisibility(View.GONE);
        new Thread(() -> {
            List<String[]> l = new ArrayList<>();
            try { l = new HueNet(HueConfig.BRIDGE, HueConfig.KEY, HueConfig.PSK, HueConfig.ENT).areas(); } catch (Exception e) {}
            final List<String[]> recues = l;
            runOnUiThread(() -> {
                aires = recues;
                if (chargeur.getVisibility() != View.VISIBLE) return;       // retour appuye entre-temps
                chargeur.setVisibility(View.GONE);
                reglages.setVisibility(View.VISIBLE);
                afficher(0);
                menu.getChildAt(1).requestFocus();
            });
        }).start();
    }
    @Override public void onBackPressed() {
        if (ecran.getVisibility() == View.VISIBLE) { super.onBackPressed(); return; }
        if (contenu.findFocus() != null) { menu.getChildAt(section + 1).requestFocus(); return; }
        chargeur.setVisibility(View.GONE);
        reglages.setVisibility(View.GONE);
        ecran.setVisibility(View.VISIBLE);
        chipReglages.requestFocus();
    }
    private int indexAire() {
        String id = prefs.getString("ent", HueConfig.ENT);
        for (int i = 0; i < aires.size(); i++) if (aires.get(i)[0].equals(id)) return i;
        return -1;
    }

    // --- etat -----------------------------------------------------------------------------
    private void mode(boolean jeu) { prefs.edit().putBoolean("jeu", jeu).apply(); refresh(); }
    private boolean running() { return SyncService.INSTANCE != null; }
    private void start() { startForegroundService(new Intent(this, SyncService.class)); }
    private void stop()  { stopService(new Intent(this, SyncService.class)); }

    private void refresh() {
        boolean on = running(), jeu = prefs.getBoolean("jeu", false);
        if (modeJeu.isSelected() != jeu || !modeVideo.isSelected() && !jeu) {
            modeVideo.setSelected(!jeu); modeJeu.setSelected(jeu); glisser(300);
        }
        int n = prefs.getInt("niveau", 2), lum = prefs.getInt("luminosite", 100);
        valIntensite.setText(NIVEAUX[n]); valLuminosite.setText(lum + " %");
        intensite.niveau((n + 1) / 4f); luminosite.niveau(lum / 100f);
        sync.actif(on);
        String st = SyncService.status;
        note.setText(!on ? "Synchronisation en pause"
                : SyncService.rootError ? "Accès root refusé : autorise « LumaSync TV » dans ton gestionnaire de root"
                : st.startsWith("synchro") ? "" : "Connexion au pont Hue…");
        if (vEtat != null) vEtat.setText("État : " + (on ? st : "en pause") + "\nPont Hue : " + HueConfig.BRIDGE);
    }
    @Override protected void onResume() {
        super.onResume(); visible = true;
        ui.post(new Runnable() { public void run() { refresh(); ui.postDelayed(this, 500); } });
    }
    @Override protected void onPause() { super.onPause(); visible = false; ui.removeCallbacksAndMessages(null); }

    // --- briques visuelles ----------------------------------------------------------------
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private int taille(int v) { return v < 0 ? v : dp(v); }      // -1 / -2 = MATCH_PARENT / WRAP_CONTENT
    private FrameLayout.LayoutParams pos(int w, int h, int gravity, int top, int end) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(taille(w), taille(h), gravity);
        p.topMargin = dp(top); p.setMarginEnd(dp(end)); return p;
    }
    private LinearLayout.LayoutParams marge(int w, int h, int avant, int apres) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(w), dp(h));
        p.setMarginStart(dp(avant)); p.setMarginEnd(dp(apres)); return p;
    }
    private GradientDrawable rond(int rayon, int haut, int bas) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{haut, bas});
        d.setCornerRadius(dp(rayon)); return d;
    }
    private GradientDrawable verre() { GradientDrawable d = rond(25, 0xD9506163, 0xD9263335); d.setStroke(dp(1), 0x33FFFFFF); return d; }
    private TextView texte(String s, int sp, int couleur) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(couleur); return t;
    }
    private TextView valeur() { TextView t = texte("", 18, Color.WHITE); t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    private View bloc(String titre, TextView val, int cote) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        TextView t = texte(titre, 10, 0xD9FFFFFF); t.setLetterSpacing(0.18f); t.setSingleLine(); t.setGravity(cote); val.setGravity(cote);
        l.addView(t); l.addView(val); return l;
    }
    private TextView chip(String s, int icone) {
        TextView t = texte(s, 14, Color.WHITE);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER); t.setPadding(dp(16), 0, dp(20), 0);
        android.graphics.drawable.Drawable d = getDrawable(icone); d.setBounds(0, 0, dp(20), dp(20));
        t.setCompoundDrawablesRelative(d, null, null, null); t.setCompoundDrawablePadding(dp(10));
        focusable(t, 20); return t;
    }
    private void encre(TextView t, int c) { t.setTextColor(c); t.setCompoundDrawableTintList(ColorStateList.valueOf(c)); }
    private void fondReglages(boolean focus) {
        chipReglages.setBackground(focus ? rond(20, 0xFFFFFFFF, 0xFFF1F3F3) : rond(20, 0x99318A93, 0x99216C78));
        encre(chipReglages, focus ? SOMBRE : Color.WHITE);
    }
    /** La pastille blanche glisse vers le mode choisi, les textes changent de couleur en meme temps. */
    private void glisser(int ms) {
        TextView cible = modeJeu.isSelected() ? modeJeu : modeVideo, autre = cible == modeJeu ? modeVideo : modeJeu;
        float x0 = curseur.getTranslationX(); int w0 = curseur.getWidth();
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(ms);
        a.setInterpolator(new DecelerateInterpolator());
        ArgbEvaluator teinte = new ArgbEvaluator();
        a.addUpdateListener(v -> {
            float f = v.getAnimatedFraction();
            curseur.setTranslationX(x0 + (cible.getLeft() - x0) * f);
            curseur.getLayoutParams().width = Math.round(w0 + (cible.getWidth() - w0) * f); curseur.requestLayout();
            encre(cible, (Integer) teinte.evaluate(f, 0xD9FFFFFF, SOMBRE)); encre(autre, (Integer) teinte.evaluate(f, SOMBRE, 0xD9FFFFFF));
        });
        a.start();
    }
    /** Focus telecommande de l'app officielle : anneau blanc detache du bouton. */
    private void focusable(View v, int rayon) {
        v.setFocusable(true); v.setClickable(true); v.setDefaultFocusHighlightEnabled(false);
        GradientDrawable anneau = new GradientDrawable();
        anneau.setCornerRadius(dp(rayon + 5)); anneau.setStroke(dp(2.5f), Color.WHITE);
        Drawable dehors = new InsetDrawable(anneau, -dp(5));
        v.setOnFocusChangeListener((x, f) -> x.setForeground(f ? dehors : null));
    }

    /** Pastille qui se remplit par le bas. Avec le focus : haut/bas = changer ; en butee, le chevron disparait et le focus sort. */
    private class LevelPill extends View {
        private final boolean soleil; private float niveau = -1, cible = -1; private ValueAnimator remplissage;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path forme = new Path(), onde = new Path();
        LevelPill(boolean soleil) {
            super(MainActivity.this); this.soleil = soleil;
            focusable(this, 21);
        }
        void niveau(float n) {
            if (n == cible) return;
            if (remplissage != null) remplissage.cancel();
            remplissage = ValueAnimator.ofFloat(cible < 0 ? n : niveau, n).setDuration(250);
            cible = n;
            remplissage.addUpdateListener(a -> { niveau = (Float) a.getAnimatedValue(); invalidate(); });
            remplissage.start();
        }
        private boolean possible(int sens) {
            return sens > 0 ? cible < 1 : soleil ? prefs.getInt("luminosite", 100) > 10 : prefs.getInt("niveau", 2) > 0;
        }
        private void changer(int sens) {
            if (soleil) prefs.edit().putInt("luminosite", borne(prefs.getInt("luminosite", 100) + 10 * sens, 10, 100)).apply();
            else prefs.edit().putInt("niveau", borne(prefs.getInt("niveau", 2) + sens, 0, NIVEAUX.length - 1)).apply();
            refresh();
        }
        @Override public boolean onKeyDown(int code, KeyEvent ev) {
            int sens = code == KeyEvent.KEYCODE_DPAD_UP ? 1 : code == KeyEvent.KEYCODE_DPAD_DOWN ? -1 : 0;
            if (sens != 0 && possible(sens)) { changer(sens); return true; }
            return super.onKeyDown(code, ev);
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2, haut = h * (1 - niveau);
            forme.reset(); forme.addRoundRect(0, 0, w, h, h / 2, h / 2, Path.Direction.CW);
            c.save(); c.clipPath(forme);
            c.drawColor(0xB3A3B0B2);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, haut, 0, h, 0xFFF2F5F5, 0xFFC3CBCD, Shader.TileMode.CLAMP));
            c.drawRect(0, haut, w, h, p); p.setShader(null);
            c.restore();
            p.setColor(niveau >= 0.5f ? SOMBRE : Color.WHITE);
            p.setStrokeWidth(dp(2.2f)); p.setStrokeCap(Paint.Cap.ROUND);
            if (soleil) {
                c.drawCircle(cx, cy, dp(4.5f), p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4; float x = (float) Math.cos(a), y = (float) Math.sin(a);
                    c.drawLine(cx + x * dp(8), cy + y * dp(8), cx + x * dp(10.5f), cy + y * dp(10.5f), p);
                }
            } else {                                     // sinusoide : amplitude = intensite
                onde.reset(); float amp = dp(2.5f + 8 * niveau), demi = dp(12);
                for (int i = 0; i <= 24; i++) {
                    float x = cx - demi + demi * i / 12, y = cy - amp * (float) Math.sin(Math.PI * i / 12);
                    if (i == 0) onde.moveTo(x, y); else onde.lineTo(x, y);
                }
                p.setStyle(Paint.Style.STROKE); c.drawPath(onde, p);
            }
            if (isFocused()) {                           // chevrons au-dessus et au-dessous
                p.setStyle(Paint.Style.STROKE); p.setColor(Color.WHITE); float d = dp(5), y = dp(13);
                if (possible(1))  { c.drawLine(cx - d, -y, cx, -y - d, p); c.drawLine(cx, -y - d, cx + d, -y, p); }
                if (possible(-1)) { c.drawLine(cx - d, h + y, cx, h + y + d, p); c.drawLine(cx, h + y + d, cx + d, h + y, p); }
            }
        }
    }
    private static int borne(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }

    /** Gros bouton rond : disque bleu = en pause ; au demarrage un arc en fait le tour, puis anneau degrade et symbole tournent en sens inverse. */
    private class SyncButton extends View {
        private Boolean on; private float actif, arc = 1;          // actif 0..1 = fondu pause -> synchro
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ValueAnimator tour = ValueAnimator.ofFloat(0, 360).setDuration(8000);
        SyncButton() {
            super(MainActivity.this);
            setFocusable(true); setClickable(true); setDefaultFocusHighlightEnabled(false);
            tour.setInterpolator(new LinearInterpolator()); tour.setRepeatCount(ValueAnimator.INFINITE);
            tour.addUpdateListener(a -> invalidate());
        }
        void actif(boolean v) {
            if (on != null && on == v) return;
            on = v; setContentDescription(v ? "Arrêter la synchronisation" : "Démarrer la synchronisation");
            ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(v ? 600 : 200);
            float depart = actif;
            a.addUpdateListener(x -> {
                float f = x.getAnimatedFraction();
                arc = v ? Math.min(1, f / 0.7f) : 1;
                actif = v ? Math.max(depart, (f - 0.7f) / 0.3f) : depart * (1 - f);
                invalidate();
            });
            a.setInterpolator(new LinearInterpolator()); a.start();
            if (v) tour.start(); else tour.pause();
        }
        @Override public void onVisibilityAggregated(boolean vu) {
            super.onVisibilityAggregated(vu);
            if (vu && on != null && on) tour.start(); else tour.pause();       // rien ne tourne hors ecran
        }
        @Override protected void onFocusChanged(boolean f, int d, Rect r) { super.onFocusChanged(f, d, r); invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float m = getWidth() / 2f, angle = actif > 0 ? (Float) tour.getAnimatedValue() : 0;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF2462DA); c.drawCircle(m, m, m - dp(6), p);
            p.setColor(0xFF123A78); c.drawCircle(m, m, m - dp(13), p);
            if (actif > 0) {
                int alpha = Math.round(255 * actif);
                p.setColor(Color.BLACK); p.setAlpha(alpha);
                p.setShader(new LinearGradient(0, dp(6), 0, 2 * m - dp(6), new int[]{0xFF1238F0, 0xFF2F8CF5, 0xFFC4EAFF}, null, Shader.TileMode.CLAMP));
                c.save(); c.rotate(-angle, m, m); c.drawCircle(m, m, m - dp(6), p); c.restore(); p.setShader(null);
                p.setColor(0xFF242626); p.setAlpha(alpha); c.drawCircle(m, m, m - dp(13), p);
            }
            p.setColor(Color.WHITE); c.drawCircle(m, m, dp(8), p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(7)); p.setStrokeCap(Paint.Cap.ROUND);
            float r = dp(21.5f);
            c.save(); c.rotate(angle, m, m);
            c.drawArc(m - r, m - r, m + r, m + r, 232, 138, false, p);
            c.drawArc(m - r, m - r, m + r, m + r, 52, 138, false, p);
            c.restore();
            p.setStrokeWidth(dp(2.5f));
            if (isFocused()) c.drawCircle(m, m, m - dp(2), p);
            if (arc < 1) {
                float q = m + dp(5), queue = 180 * arc * arc, tete = 180 * (1 - (1 - arc) * (1 - arc));
                c.drawArc(m - q, m - q, m + q, m + q, 90 + queue, tete - queue, false, p);
            }
        }
    }

    /** Ecran de chargement : fond noir, fin anneau bleu qui tourne. */
    private class Chargeur extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Chargeur() { super(MainActivity.this); setBackgroundColor(Color.BLACK); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(4)); }
        @Override protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f;
            c.rotate(SystemClock.uptimeMillis() % 1000 * 0.36f, x, y);
            p.setShader(new SweepGradient(x, y, new int[]{0xFF0A2A80, 0xFF2F8CF5, 0xFF0A2A80}, null));
            c.drawCircle(x, y, dp(36), p);
            postInvalidateOnAnimation();
        }
    }
}
