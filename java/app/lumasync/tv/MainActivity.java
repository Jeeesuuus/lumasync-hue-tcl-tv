package app.lumasync.tv;

import android.animation.*;
import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.nsd.*;
import android.os.*;
import android.transition.Fade;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.net.*;
import java.util.*;

/** Écran unique, piloté à la télécommande : une barre de réglages en bas, chaque réglage ouvre un petit menu au-dessus de lui.
 *  Au premier lancement, l'accueil relie d'abord le pont Hue. */
public class MainActivity extends Activity {
    static volatile boolean visible;                 // l'app est à l'écran : les lampes prennent les couleurs du paysage
    private static final String[] MODES = {"Film", "Jeu"}, NIVEAUX = {"Subtile", "Modérée", "Élevée", "Extrême"};
    private static final int ENCRE = 0xFF0B0A12, CLAIR = 0xFFF5F4F9, LILAS = 0xFFC6BCCF, NUIT = 0xFF0A0714;
    private static final boolean SHADERS = Build.VERSION.SDK_INT >= 33;      // avant Android 13 : simple fondu
    private static final int GRAIN = 6;               // les lueurs sont calculées 6 fois plus petites que l'écran
    private static final int[] FOCUS = {android.R.attr.state_focused}, REPOS = {};

    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Bitmap flou;                             // paysage réduit : étiré, il fait le verre dépoli
    private Fond fond;
    private View barre, halo, marche, espace, options;
    private TextView valMode, valIntensite, valLuminosite, valEspace, note, etat;
    private Jauge jauge;
    private PopupWindow menu;
    private List<String[]> aires;                    // {id, nom, nombre de lampes} des zones créées dans l'app Hue ; null = pont injoignable
    private boolean recherche;
    private Runnable apres;                          // à faire quand le pont aura donné ses zones
    private final Map<String, String> ponts = new TreeMap<>();   // ponts trouvés sur le réseau : adresse -> nom
    private volatile NsdManager.DiscoveryListener ecoute;
    private volatile String attente;                 // adresse du pont dont on attend le bouton
    private static final int FERME = 0, DEBUT = 1, RECHERCHE = 2, ATTENTE = 3, PRET = 4, PANNE = 5;
    private static final int DUREE = 60_000;         // temps laissé pour appuyer sur le bouton du pont (ms)
    private int etape = FERME;                       // où en est l'accueil
    private volatile long fin;                                // heure limite de l'attente
    private FrameLayout accueil;
    private View boitier;
    private LinearLayout colonne, barreAccueil;
    private TextView petit, titre, sous, compteur, valLampes;
    private float lueurHalo;
    private Boolean voulu;                           // demandé au bouton, pas encore fait par Android

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("hue", MODE_PRIVATE);
        BitmapFactory.Options reduit = new BitmapFactory.Options(); reduit.inSampleSize = 32;
        flou = Bitmap.createScaledBitmap(BitmapFactory.decodeResource(getResources(), R.drawable.paysage, reduit), 20, 11, true);

        FrameLayout root = new FrameLayout(this);
        fond = new Fond();
        root.addView(fond);
        android.util.DisplayMetrics e = getResources().getDisplayMetrics();
        root.addView(fond.lueurs, new FrameLayout.LayoutParams(e.widthPixels / GRAIN, e.heightPixels / GRAIN));
        halo = new View(this);                       // bord lumineux : éteint en pause, sinon aussi fort que les lampes
        halo.setBackgroundResource(R.drawable.halo);
        halo.setAlpha(0);
        root.addView(halo);

        note = texte("", 15, Color.WHITE);
        note.setPadding(dp(20), dp(10), dp(20), dp(10));
        note.setBackground(new Verre(note, 20));
        root.addView(note, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) note.getLayoutParams()).topMargin = dp(36);

        LinearLayout barre = new LinearLayout(this); this.barre = barre;
        barre.setPadding(dp(6), dp(6), dp(6), dp(6));
        barre.setBackground(new Verre(barre, 34));
        marche = rond(barre, R.drawable.ic_power, "");
        marche.setOnClickListener(v -> {
            if (actif() == running()) basculer(!running());
        });
        valMode = reglage(barre, "Mode", v -> {
            int n = prefs.getBoolean("jeu", false) ? 1 : 0;
            liste(v, 166, MODES, n, i -> prefs.edit().putBoolean("jeu", i == 1).apply());
        });
        valIntensite = reglage(barre, "Intensité", v -> liste(v, 166, NIVEAUX, prefs.getInt("niveau", 2), i -> prefs.edit().putInt("niveau", i).apply()));
        valLuminosite = reglage(barre, "Luminosité", v -> {
            LinearLayout l = panneau();
            jauge = new Jauge();
            jauge.setOnClickListener(x -> menu.dismiss());
            l.addView(jauge, new LinearLayout.LayoutParams(-1, dp(170)));
            refresh();
            ouvrir(v, l, 84);
        });
        valEspace = reglage(barre, "Espace", v -> {
            if (aires != null) choisirEspace(v);
            else chercher(() -> { if (visible && menu == null && v.isFocused()) choisirEspace(v); });
        });
        espace = (View) valEspace.getParent();
        options = rond(barre, R.drawable.ic_options, "Options");
        options.setOnClickListener(v -> {
            LinearLayout l = panneau();
            boolean auto = prefs.getBoolean("auto", true);
            ligne(l, "Démarrage automatique", auto, () -> { menu.dismiss(); prefs.edit().putBoolean("auto", !auto).apply(); });
            ligne(l, "Changer de pont Hue", false, () -> { menu.dismiss(); debut(); });
            etat = info(l, "");
            refresh();
            ouvrir(v, l, 270);
        });
        root.addView(barre, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) barre.getLayoutParams()).bottomMargin = dp(32);
        construireAccueil(root);
        setContentView(root);

        fond.allumer(running());
        if (!pret()) { debut(); if (associe()) chercher(this::finir); }
        else { marche.requestFocus(); if (!running() && prefs.getBoolean("auto", true)) basculer(true); else refresh(); }
    }

    // --- barre ----------------------------------------------------------------------------
    /** Réglage de la barre : nom et valeur ; pastille blanche avec le focus, qu'il garde tant que son menu est ouvert. */
    private TextView reglage(LinearLayout barre, String nom, View.OnClickListener action) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(18), 0, dp(14), 0);
        TextView t = texte(nom, 13, 0), v = texte("", 18, 0);
        t.setTextColor(etats(0xFF4A4654, LILAS)); v.setTextColor(etats(ENCRE, Color.WHITE));
        v.setTypeface(Typeface.DEFAULT_BOLD); v.setLetterSpacing(-0.01f);
        for (TextView x : new TextView[]{t, v}) { x.setDuplicateParentStateEnabled(true); x.setIncludeFontPadding(false); uneLigne(x); l.addView(x); }
        ((LinearLayout.LayoutParams) v.getLayoutParams()).topMargin = dp(3);
        bouton(l, 28, CLAIR, 0, action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(166), dp(56)); p.setMarginStart(dp(4));
        barre.addView(l, p);
        return v;
    }
    private View rond(LinearLayout barre, int icone, String nom) {
        ImageView i = new ImageView(this);
        i.setImageResource(icone); i.setImageTintList(etats(ENCRE, Color.WHITE)); i.setScaleType(ImageView.ScaleType.CENTER);
        i.setContentDescription(nom);
        bouton(i, 28, CLAIR, 0x26FFFFFF, null);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(56), dp(56));
        if (barre.getChildCount() > 0) p.setMarginStart(dp(4));
        barre.addView(i, p);
        return i;
    }
    private void bouton(View v, int rayon, int focus, int repos, View.OnClickListener action) {
        StateListDrawable fond = new StateListDrawable();
        fond.addState(FOCUS, plein(rayon, focus)); fond.addState(REPOS, plein(rayon, repos));
        fond.setEnterFadeDuration(120); fond.setExitFadeDuration(120);
        v.setBackground(fond);
        v.setFocusable(true); v.setDefaultFocusHighlightEnabled(false);
        v.setOnClickListener(action);
    }

    // --- menus ----------------------------------------------------------------------------
    private interface Choix { void fait(int i); }

    private void liste(View ancre, int largeur, String[] noms, int choisi, Choix c) {
        LinearLayout l = panneau();
        for (int i = 0; i < noms.length; i++) { final int n = i; ligne(l, noms[i], i == choisi, () -> { menu.dismiss(); c.fait(n); refresh(); }); }
        ouvrir(ancre, l, largeur);
        if (choisi >= 0) l.getChildAt(choisi).requestFocus();
    }
    private void choisirEspace(View ancre) {
        if (aires == null || aires.isEmpty()) {
            LinearLayout l = panneau();
            info(l, aires == null ? "Pont Hue injoignable. Vérifiez qu’il est allumé et relié à la même box que cette télé."
                    : "Aucun espace. Créez un espace de divertissement dans l’app Hue du téléphone.");
            ouvrir(ancre, l, 230);
            return;
        }
        final List<String[]> l = aires;              // une recherche peut remplacer aires pendant que le menu est ouvert
        String[] noms = new String[l.size()];
        for (int i = 0; i < noms.length; i++) noms[i] = l.get(i)[1];
        liste(ancre, 166, noms, indexAire(), i -> prefs.edit().putString("ent", l.get(i)[0]).apply());
    }
    private LinearLayout panneau() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(6), dp(6), dp(6), dp(6));
        l.setBackground(new Verre(l, 17));
        return l;
    }
    private void ligne(LinearLayout parent, String nom, boolean choisie, Runnable action) {
        TextView t = texte(nom, 16, 0);
        t.setTextColor(choisie ? ColorStateList.valueOf(Color.WHITE) : etats(Color.WHITE, LILAS));
        if (choisie) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL); uneLigne(t);
        t.setPadding(dp(12), 0, dp(10), 0);
        if (choisie) {
            Drawable coche = getDrawable(R.drawable.ic_check); coche.setBounds(0, 0, dp(17), dp(17));
            t.setCompoundDrawablesRelative(null, null, coche, null);
            t.setContentDescription(nom + ", activé");
        }
        bouton(t, 10, 0x38FFFFFF, 0, v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(36));
        if (parent.getChildCount() > 0) p.topMargin = dp(2);
        parent.addView(t, p);
    }
    private TextView info(LinearLayout parent, String s) {
        TextView t = texte(s, 13, LILAS);
        t.setPadding(dp(12), dp(8), dp(12), dp(8)); t.setLineSpacing(dp(3), 1);
        parent.addView(t);
        return t;
    }
    private void ouvrir(View ancre, LinearLayout contenu, int largeur) {
        int[] ou = new int[2]; ancre.getLocationOnScreen(ou);
        int l = dp(largeur), x = Math.min(ou[0] + (ancre.getWidth() - l) / 2, barre.getRight() - dp(6) - l);
        PopupWindow m = menu = new PopupWindow(contenu, l, -2, true);        // fenêtre à part : Android y enferme le focus et la touche Retour la ferme
        m.setEnterTransition(new Fade().setDuration(140)); m.setExitTransition(new Fade().setDuration(100));
        m.setOnDismissListener(() -> { if (menu == m) { menu = null; jauge = null; etat = null; } });
        m.showAtLocation(barre, Gravity.BOTTOM | Gravity.LEFT, x, dp(32 + 68 + 12));
    }

    // --- accueil : relier le pont ----------------------------------------------------------
    private boolean associe() { return prefs.contains("key"); }
    private boolean pret() { return associe() && prefs.contains("ent"); }

    private void construireAccueil(FrameLayout root) {
        accueil = new FrameLayout(this);
        accueil.setVisibility(View.GONE);
        petit = texte("LumaSync TV", 17, Color.WHITE); petit.setTypeface(Typeface.DEFAULT_BOLD); petit.setLetterSpacing(-0.02f);
        accueil.addView(petit, place(-2, -2, Gravity.TOP | Gravity.LEFT, 36));
        colonne = new LinearLayout(this); colonne.setOrientation(LinearLayout.VERTICAL);
        titre = texte("", 0, Color.WHITE); titre.setTypeface(Typeface.DEFAULT_BOLD); titre.setLetterSpacing(-0.045f); titre.setIncludeFontPadding(false);
        sous = texte("", 20, Color.WHITE); sous.setLineSpacing(dp(4), 1); sous.setPadding(0, dp(12), 0, 0);
        colonne.addView(titre); colonne.addView(sous);
        accueil.addView(colonne, place(dp(570), -2, Gravity.TOP | Gravity.LEFT, 96));
        boitier = new Boitier();
        boitier.setAlpha(0);
        accueil.addView(boitier, place(dp(209), dp(209), Gravity.TOP | Gravity.RIGHT, 130));
        barreAccueil = new LinearLayout(this);
        barreAccueil.setGravity(Gravity.CENTER_VERTICAL);
        barreAccueil.setPadding(dp(6), dp(6), dp(6), dp(6));
        barreAccueil.setBackground(new Verre(barreAccueil, 34));
        FrameLayout.LayoutParams p = place(-1, dp(68), Gravity.BOTTOM, 0); p.bottomMargin = dp(32);
        accueil.addView(barreAccueil, p);
        for (View v : new View[]{accueil, colonne, boitier}) v.forceHasOverlappingRendering(false);      // fondus sans calque temporaire
        root.addView(accueil);
    }
    /** Tout l'accueil est calé sur les bords de la barre de réglages (76 dp de chaque côté). */
    private FrameLayout.LayoutParams place(int w, int h, int ou, int haut) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, ou); p.setMargins(dp(76), dp(haut), dp(76), 0); return p;
    }

    /** Affiche une étape : grand titre à gauche, état du pont et bouton dans la barre. */
    private void etape(int e, String t, String s, String etatPont, boolean adresse, String action, Runnable faire) {
        boolean grand = e == DEBUT || e == RECHERCHE, meme = etape != FERME && t.contentEquals(titre.getText());
        if (etape == FERME) { barre.setVisibility(View.INVISIBLE); accueil.animate().cancel(); accueil.setAlpha(1); accueil.setVisibility(View.VISIBLE); }
        etape = e;
        petit.setVisibility(grand ? View.INVISIBLE : View.VISIBLE);
        titre.setTextSize(grand ? 80 : 46); titre.setText(t); sous.setText(s);
        if (!meme) {
            colonne.setAlpha(0); colonne.setTranslationY(dp(14));
            colonne.animate().alpha(1).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator());
        }
        fond.assombrir(1, e == ATTENTE || e == PANNE ? 0.5f : 0);
        fond.setLayerType(e == ATTENTE ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);      // immobile pendant l'attente : dessiné une fois, pour tenir 60 images/s
        float v = e == ATTENTE ? 1 : 0;
        boitier.animate().alpha(v).scaleX(0.9f + 0.1f * v).scaleY(0.9f + 0.1f * v).setDuration(350);

        barreAccueil.removeAllViews(); valLampes = null; compteur = null;
        Drawable ondes = getDrawable(R.drawable.ic_ondes).mutate(); ondes.setAlpha(associe() ? 255 : 110);
        ImageView i = new ImageView(this);
        i.setImageDrawable(new LayerDrawable(new Drawable[]{ondes, getDrawable(R.drawable.ic_pont)}));
        i.setScaleType(ImageView.ScaleType.CENTER); i.setBackground(plein(28, 0x26FFFFFF));
        barreAccueil.addView(i, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView pont = reglage(barreAccueil, "Pont Hue", null); pont.setText(etatPont);
        View bloc = (View) pont.getParent(); bloc.setFocusable(false); bloc.setClickable(false); bloc.getLayoutParams().width = -2;
        if (e == PRET) { valLampes = reglage(barreAccueil, "Espace", this::choisirEspace); ((View) valLampes.getParent()).getLayoutParams().width = dp(230); }
        barreAccueil.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        if (e == ATTENTE) {
            compteur = texte("", 18, Color.WHITE); compteur.setTypeface(Typeface.DEFAULT_BOLD); compteur.setPadding(0, 0, dp(18), 0);
            barreAccueil.addView(compteur);
        }
        if (adresse) pastille("Saisir l’adresse", this::saisir);
        pastille(action, faire).requestFocus();
        fond.lueurs.invalidate();
        refresh();
    }
    private View pastille(String nom, Runnable action) {
        TextView t = texte(nom, 18, 0);
        t.setTextColor(etats(ENCRE, Color.WHITE)); t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(-0.01f);
        t.setGravity(Gravity.CENTER); t.setPadding(dp(26), 0, dp(26), 0); t.setMinWidth(dp(150));
        bouton(t, 28, CLAIR, 0, v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(56)); p.setMarginStart(dp(4));
        barreAccueil.addView(t, p);
        return t;
    }

    private void debut() {
        ecouter();
        etape(DEBUT, "LumaSync TV", "Votre image, prolongée dans vos lampes.", associe() ? "Connecté" : "Pas encore connecté", false, associe() ? "Changer" : "Connecter", this::connecter);
    }
    /** Un pont : on y va. Plusieurs : au choix. Aucun : on cherche encore un peu. */
    private void connecter() {
        String[] adresses = ponts.keySet().toArray(new String[0]);
        if (adresses.length == 1) { associer(adresses[0]); return; }
        if (adresses.length > 1) {
            if (etape != DEBUT) debut();
            liste(barreAccueil.getChildAt(barreAccueil.getChildCount() - 1), 230, ponts.values().toArray(new String[0]), -1, i -> associer(adresses[i]));
            return;
        }
        finEcoute(); ecouter();
        etape(RECHERCHE, "LumaSync TV", "Votre image, prolongée dans vos lampes.", "Recherche en cours…", false, "Annuler", this::debut);
        suite(8000);
    }
    private final Runnable finRecherche = () -> {
        if (etape != RECHERCHE) return;
        if (!ponts.isEmpty()) connecter();
        else panne("Aucun pont trouvé", "Vérifiez qu’il est allumé et relié à la même box que cette télé, puis réessayez.", "Introuvable", true, this::connecter);
    };
    private void suite(int ms) { ui.removeCallbacks(finRecherche); ui.postDelayed(finRecherche, ms); }
    private void panne(String t, String s, String etatPont, boolean adresse, Runnable reessayer) { etape(PANNE, t, s, etatPont, adresse, "Réessayer", reessayer); }

    /** Le pont est relié et ses zones sont connues : les lampes s'allument, l'onde part du bouton dessiné à l'écran. */
    private void finir() {
        if (aires == null) { panne("Le pont ne répond pas", "Vérifiez qu’il est allumé et relié à la même box que cette télé, puis réessayez.", "Injoignable", false, () -> chercher(this::finir)); return; }
        if (aires.isEmpty()) { panne("Aucun espace", "Dans l’app Hue du téléphone, créez un espace de divertissement avec vos lampes, puis réessayez.", "Connecté", false, () -> chercher(this::finir)); return; }
        if (indexAire() < 0) prefs.edit().putString("ent", aires.get(0)[0]).apply();
        voulu = true; start();
        etape(PRET, "Vos lampes sont prêtes", "Lancez un film, un jeu ou de la musique :\nelles suivront l’image.", "Connecté", false, "Commencer", this::fermer);
    }
    private void fermer() {
        etape = FERME; attente = null; finEcoute();
        barre.setVisibility(View.VISIBLE); marche.requestFocus();
        accueil.animate().alpha(0).setDuration(250).withEndAction(() -> { if (etape == FERME) accueil.setVisibility(View.GONE); });
        fond.assombrir(0, 0);
        refresh();
    }
    @Override public void onBackPressed() {
        if (etape == PRET || etape == DEBUT && pret()) fermer();
        else if (etape == FERME || etape == DEBUT) super.onBackPressed();
        else { attente = null; debut(); }
    }

    /** Cherche les ponts sur le réseau local (mDNS) ; la liste se remplit au fur et à mesure. */
    private void ecouter() {
        if (ecoute != null) return;
        getSystemService(NsdManager.class).discoverServices("_hue._tcp", NsdManager.PROTOCOL_DNS_SD, ecoute = new NsdManager.DiscoveryListener() {
            public void onServiceFound(NsdServiceInfo s) { ui.post(() -> resoudre(s)); }
            public void onServiceLost(NsdServiceInfo s) {}
            public void onDiscoveryStarted(String t) {}
            public void onDiscoveryStopped(String t) {}
            public void onStartDiscoveryFailed(String t, int e) { ecoute = null; }
            public void onStopDiscoveryFailed(String t, int e) {}
        });
    }
    private void resoudre(NsdServiceInfo s) {
        if (ecoute == null) return;
        getSystemService(NsdManager.class).resolveService(s, new NsdManager.ResolveListener() {
            public void onResolveFailed(NsdServiceInfo i, int e) { if (e == NsdManager.FAILURE_ALREADY_ACTIVE) ui.postDelayed(() -> resoudre(s), 500); }   // une résolution à la fois
            public void onServiceResolved(NsdServiceInfo i) {
                for (InetAddress a : Build.VERSION.SDK_INT >= 34 ? i.getHostAddresses() : Collections.singletonList(i.getHost()))
                    if (a instanceof Inet4Address) ui.post(() -> { ponts.put(a.getHostAddress(), i.getServiceName()); if (etape == RECHERCHE) suite(1000); });      // 1 s de plus pour en voir d'autres
            }
        });
    }
    private void finEcoute() {
        if (ecoute != null) getSystemService(NsdManager.class).stopServiceDiscovery(ecoute);
        ecoute = null;
    }
    private void saisir() {
        EditText champ = new EditText(this);
        champ.setSingleLine(); champ.setInputType(android.text.InputType.TYPE_CLASS_PHONE); champ.setHint("10.0.0.20");
        FrameLayout cadre = new FrameLayout(this); cadre.setPadding(dp(20), 0, dp(20), 0); cadre.addView(champ);
        new android.app.AlertDialog.Builder(this).setTitle("Adresse IP du pont Hue").setView(cadre).setNegativeButton("Annuler", null)
                .setPositiveButton("Connecter", (d, w) -> {
                    String a = champ.getText().toString().trim();
                    if (android.util.Patterns.IP_ADDRESS.matcher(a).matches()) associer(a);
                    else panne("Adresse incorrecte", "Elle ressemble à 10.0.0.20. Vous la trouverez dans l’app Hue, dans les réglages du pont.", "Pas encore connecté", true, this::connecter);
                }).show();
    }
    /** Interroge le pont chaque seconde jusqu'à l'appui sur son bouton, puis garde les clés sur la TV. */
    private void associer(String adresse) {
        attente = adresse; fin = SystemClock.uptimeMillis() + DUREE;
        etape(ATTENTE, "Appuyez sur le\nbouton du pont", "C’est le gros bouton rond, au centre du boîtier.", "Trouvé, en attente du bouton", false, "Annuler", this::onBackPressed);
        final long limite = fin;
        new Thread(() -> {
            String[] cles = null; boolean muet = false;
            while (cles == null && !muet && adresse.equals(attente) && limite == fin && SystemClock.uptimeMillis() < limite) {
                try { cles = HueNet.associe(adresse); } catch (Exception e) { android.util.Log.w(SyncService.TAG, "association", e); muet = true; }
                if (cles == null && !muet) SyncService.sleep(1000);
            }
            final String[] c = cles; final boolean m = muet;
            runOnUiThread(() -> {
                if (!adresse.equals(attente) || limite != fin) return;      // annulé entre-temps
                attente = null;
                if (m) panne("Le pont ne répond pas", "Vérifiez qu’il est allumé et relié à la même box que cette télé, puis réessayez.", "Injoignable", true, () -> associer(adresse));
                else if (c == null) panne("Le temps est écoulé", "Réessayez, puis appuyez sur le gros bouton rond du pont dans la minute.", "Pas encore connecté", true, () -> associer(adresse));
                else {
                    finEcoute();
                    if (running()) basculer(false);
                    prefs.edit().putString("bridge", adresse).putString("key", c[0]).putString("psk", c[1]).remove("ent").apply();
                    aires = null;
                    chercher(this::finir);
                }
            });
        }).start();
    }

    // --- zones du pont --------------------------------------------------------------------
    /** Demande les zones au pont, puis fait la suite. */
    private void chercher(Runnable suite) {
        if (suite != null) apres = suite;
        if (recherche || !associe()) return;
        recherche = true; refresh();
        new Thread(() -> {
            List<String[]> l = null;
            try { l = HueNet.de(prefs).areas(); } catch (Exception e) {}
            final List<String[]> recues = l;
            runOnUiThread(() -> {
                recherche = false; aires = recues; refresh();
                Runnable r = apres; apres = null;
                if (r != null && !isDestroyed()) r.run();
            });
        }).start();
    }
    private int indexAire() {
        String id = prefs.getString("ent", "");
        for (int i = 0; i < aires.size(); i++) if (aires.get(i)[0].equals(id)) return i;
        return -1;
    }

    // --- état -----------------------------------------------------------------------------
    private boolean running() { return SyncService.INSTANCE != null; }
    private void start() { startForegroundService(new Intent(this, SyncService.class)); }
    private void stop()  { stopService(new Intent(this, SyncService.class)); }

    /** L'écran réagit dès l'appui, sans attendre qu'Android ait lancé ou arrêté le service. */
    private void basculer(boolean on) { voulu = on; if (on) start(); else stop(); refresh(); }
    private boolean actif() {
        if (voulu != null && voulu == running()) voulu = null;
        return voulu != null ? voulu : running();
    }

    private void refresh() {
        boolean on = actif();
        int lum = prefs.getInt("luminosite", 100), aire = aires == null ? -1 : indexAire();
        valMode.setText(MODES[prefs.getBoolean("jeu", false) ? 1 : 0]);
        valIntensite.setText(NIVEAUX[prefs.getInt("niveau", 2)]);
        valLuminosite.setText(lum + " %");
        valEspace.setText(recherche ? "Recherche…" : aires == null ? "Injoignable" : aire < 0 ? "À choisir" : aires.get(aire)[1]);
        if (jauge != null) jauge.niveau(lum);
        marche.setContentDescription(on ? "Arrêter la synchronisation" : "Démarrer la synchronisation");
        float lueur = on ? lum / 100f : 0;
        fond.allumer(on);
        if (lueur != lueurHalo) halo.animate().alpha(lueurHalo = lueur).setDuration(500).setStartDelay(on ? fond.attente() : 0);
        String st = SyncService.status;
        if (compteur != null) compteur.setText(Math.max(0, (fin - SystemClock.uptimeMillis() + 999) / 1000) + " s");
        if (valLampes != null && aire >= 0) { String[] z = aires.get(aire); valLampes.setText(z[1] + (z[2].equals("0") ? "" : ", " + z[2] + (z[2].equals("1") ? " lampe" : " lampes"))); }
        String n = etape != FERME ? "" : !on ? "Synchronisation en pause"
                : SyncService.rootError ? "Accès root refusé : autorisez « LumaSync TV » dans le gestionnaire de root"
                : st.startsWith("synchro") ? "" : "Connexion au pont Hue…";
        note.setText(n); note.setVisibility(n.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        if (etat != null) etat.setText("État : " + (on ? st : "en pause") + "\nPont Hue : " + prefs.getString("bridge", "aucun") + "\nLumaSync TV, application non officielle");
    }
    @Override protected void onResume() {
        super.onResume(); visible = true;
        if (etape == FERME) chercher(null);
        else if (etape == RECHERCHE) connecter();
        else if (etape != PRET) ecouter();
        ui.post(new Runnable() { public void run() { refresh(); ui.postDelayed(this, etape == ATTENTE ? 200 : 500); } });
    }
    @Override protected void onPause() {
        super.onPause(); visible = false; ui.removeCallbacksAndMessages(null);
        if (menu != null) menu.dismiss();
        finEcoute();
    }

    // --- briques visuelles ----------------------------------------------------------------
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private static ColorStateList etats(int focus, int repos) { return new ColorStateList(new int[][]{FOCUS, REPOS}, new int[]{focus, repos}); }
    private GradientDrawable plein(int rayon, int couleur) {
        GradientDrawable d = new GradientDrawable(); d.setColor(couleur); d.setCornerRadius(dp(rayon)); return d;
    }
    private static void uneLigne(TextView t) { t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END); }
    private TextView texte(String s, int sp, int couleur) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(couleur); return t;
    }

    /** 1 = couleurs ; vers 0, noir et blanc un peu assombri. */
    private static ColorFilter teinte(float couleur) {
        if (couleur == 1) return null;
        ColorMatrix m = new ColorMatrix(), sombre = new ColorMatrix(); float k = 0.8f + 0.2f * couleur;
        m.setSaturation(couleur); sombre.setScale(k, k, k, 1); m.postConcat(sombre);
        return new ColorMatrixColorFilter(m);
    }

    /** Paysage : noir et blanc en pause. À l'activation, une onde part du bouton, ramène les couleurs et laisse courir une lueur irisée sur les bords. */
    private class Fond extends View {
        private static final String COMMUN =
              "uniform float2 taille; uniform float2 centre; uniform float front;"
            + "float ecart(float r) { return (r - front * length(taille) * 1.1) * 1080.0 / taille.y; }"                         // distance au front de l'onde
            + "float crete(float e) { return exp(-e * e / 16000.0) * (1.0 - front * front); }"
            + "half visible(float e) { return half(1.0 - smoothstep(-110.0, 60.0, e)); }";
        private static final String ONDE = "uniform shader fond; uniform float cote; uniform float nuit;" + COMMUN
            + "half4 main(float2 xy) {"
            + "  float2 d = xy - centre; float r = length(d) + 0.01; float e = ecart(r);"
            + "  float2 uv = xy; if (abs(e) < 330.0) { uv -= d * (crete(e) * sin(e / 32.0) * 26.0 * taille.y / 1080.0 / r); }"      // plus loin, la déformation est nulle
            + "  half3 c = fond.eval(uv).rgb;"
            + "  c = mix(half3(dot(c, half3(0.213, 0.715, 0.072)) * 0.8), c, visible(e));"
            + "  if (cote + nuit > 0.0) { half x = half(xy.x / taille.x) * 2.0; half ombre = 1.0 - (1.0 - half(nuit)) * (1.0 - half(cote) * (x < 1.0 ? 0.75 - 0.35 * x : 0.8 - 0.4 * x));"      // mêmes voiles que voiler()
            + "    c = mix(c, half3(0.039, 0.027, 0.078), ombre); }"
            + "  return half4(c, 1.0); }";
        private static final String LUEUR = "uniform float lueur; uniform float temps; uniform float tenue; uniform float compte; uniform float reste; uniform float3 boite;" + COMMUN
            + "half3 irise(float x) { half a = half(fract(x) * 4.0); half3 bleu = half3(0.30, 0.55, 1.0);"
            + "  half3 c = mix(bleu, half3(0.68, 0.35, 1.0), smoothstep(0.0, 1.0, a)); c = mix(c, half3(1.0, 0.30, 0.58), smoothstep(1.0, 2.0, a));"
            + "  c = mix(c, half3(1.0, 0.62, 0.25), smoothstep(2.0, 3.0, a)); return mix(c, bleu, smoothstep(3.0, 4.0, a)); }"
            + "half4 main(float2 petit) {"
            + "  float2 xy = petit * " + GRAIN + ".0; float loin = length(xy - centre); float e = ecart(loin); float allume = 0.0; half3 aura = half3(0.0);"
            + "  float b = min(min(xy.x, taille.x - xy.x), min(xy.y, taille.y - xy.y)) * 1080.0 / taille.y, a = atan(xy.y - taille.y * 0.5, xy.x - taille.x * 0.5) / 6.28319;"
            + "  float large = 34.0 + 14.0 * sin(a * 12.56637 + temps * 3.0) + 9.0 * sin(a * 25.13274 - temps * 4.3);"
            // compte à rebours : place sur le tour de l'écran, dans le sens horaire depuis le milieu du haut ; la lumière s'efface dans ce sens
            + "  if (compte > 0.0) {"
            + "    float2 m = taille * 0.5; float2 q = min(xy, taille - xy);"
            + "    float s = q.y < q.x ? (xy.y < m.y ? xy.x - m.x : m.x + taille.y + taille.x - xy.x) : (xy.x > m.x ? m.x + xy.y : m.x + taille.y * 2.0 + taille.x - xy.y);"
            + "    s = fract(s / (2.0 * (taille.x + taille.y)));"
            + "    float parti = 1.0 - reste; allume = smoothstep(-0.03, 0.0, s - parti) * max(smoothstep(0.0, 0.03, 1.0 - s), 1.0 - min(1.0, parti * 30.0));"
            // aura du boîtier dessiné : distance à son carré arrondi
            + "    float2 d = xy - boite.xy; float coin = boite.z * 0.45; float dehors = max(0.0, length(max(abs(d) - (boite.z - coin), 0.0)) - coin) * 1080.0 / taille.y;"
            + "    aura = irise(atan(d.y, d.x) / 6.28319 + temps * 0.08) * half(exp(-dehors / 70.0) * compte * 0.85);"
            + "  }"
            + "  float fort = max(float(visible(e)) * max(lueur, tenue), allume * compte);"
            + "  half3 bord = irise(a * 2.0 - temps * 0.35) * half(exp(-b / large) * fort);"
            + "  half3 anneau = irise(loin / taille.x - temps * 0.3) * half(crete(e) * 0.75 * step(0.001, front));"
            + "  return half4(1.0 - (1.0 - bord) * (1.0 - anneau) * (1.0 - aura), 1.0); }";
        private final Bitmap image = BitmapFactory.decodeResource(getResources(), R.drawable.paysage);
        private final BitmapShader motif = new BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final RuntimeShader onde = SHADERS ? new RuntimeShader(ONDE) : null, lumiere = SHADERS ? new RuntimeShader(LUEUR) : null;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG), v = new Paint();
        private final Matrix place = new Matrix();
        private float couleur, lueur, tenue, compte; private Boolean on; private ValueAnimator anim;
        private float cote, nuit, coteVise, nuitVisee;              // voiles sombres de l'accueil : côté du texte, écran entier
        private final int[] centre = new int[2]; private final long t0 = SystemClock.uptimeMillis();
        /** Lueurs calculées en petit puis agrandies : elles sont floues, et la TV tient ainsi 60 images/s. */
        final View lueurs = new View(MainActivity.this) {
            private final Paint q = new Paint();
            @Override protected void onDraw(Canvas c) {
                tenue = vers(tenue, etape == PRET ? 0.9f : 0); compte = vers(compte, etape == ATTENTE ? 1 : 0);
                if (!SHADERS || lueur == 0 && tenue == 0 && compte == 0) return;
                long t = SystemClock.uptimeMillis();
                regler(lumiere); lumiere.setFloatUniform("lueur", lueur); lumiere.setFloatUniform("temps", (t - t0) / 1000f);
                lumiere.setFloatUniform("tenue", tenue); lumiere.setFloatUniform("compte", compte);
                lumiere.setFloatUniform("reste", Math.max(0, Math.min(1, (fin - t) / (float) DUREE)));
                float r = boitier.getWidth() / 2f; lumiere.setFloatUniform("boite", boitier.getLeft() + r, boitier.getTop() + r, r * boitier.getScaleX());
                q.setShader(lumiere); c.drawPaint(q);
                if (tenue + compte > 0) postInvalidateOnAnimation();
            }
        };
        Fond() {
            super(MainActivity.this);
            Paint ecran = new Paint(Paint.FILTER_BITMAP_FLAG); ecran.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            lueurs.setLayerType(LAYER_TYPE_HARDWARE, ecran);
            lueurs.setPivotX(0); lueurs.setPivotY(0); lueurs.setScaleX(GRAIN); lueurs.setScaleY(GRAIN);
        }
        void assombrir(float c, float n) { coteVise = c; nuitVisee = n; invalidate(); }
        private void voiler(Canvas c) {
            if (cote > 0) {
                v.setShader(new LinearGradient(0, 0, getWidth(), 0, new int[]{0xBF0A0714, 0x660A0714, 0x000A0714}, null, Shader.TileMode.CLAMP));
                v.setAlpha(Math.round(255 * cote)); c.drawPaint(v);
            }
            if (nuit > 0) { v.setShader(null); v.setColor(NUIT); v.setAlpha(Math.round(255 * nuit)); c.drawPaint(v); }
        }
        private void regler(RuntimeShader s) {
            s.setFloatUniform("taille", getWidth(), getHeight()); s.setFloatUniform("front", couleur);
            s.setFloatUniform("centre", centre[0], centre[1]);
        }
        /** Temps avant que le halo prenne le relais de la lueur (ms). */
        long attente() { return anim != null && anim.isStarted() ? 1500 + anim.getStartDelay() : 0; }
        void allumer(boolean v) {
            if (on != null && on == v) return;
            boolean premier = on == null; on = v;
            View source = etape == FERME ? marche : boitier;         // l'onde part du bouton pressé
            source.getLocationOnScreen(centre); centre[0] += source.getWidth() / 2; centre[1] += source.getHeight() / 2;
            if (premier) { couleur = v ? 1 : 0; return; }
            if (anim != null) anim.cancel();
            float depart = couleur; TimeInterpolator doux = new DecelerateInterpolator(1.4f), lisse = new AccelerateDecelerateInterpolator();
            anim = ValueAnimator.ofFloat(0, 1).setDuration(v ? 2600 : 700);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(x -> {
                float f = x.getAnimatedFraction();
                couleur = v ? depart + (1 - depart) * doux.getInterpolation(Math.min(1, f / 0.6f)) : depart * (1 - lisse.getInterpolation(f));
                lueur = v ? Math.min(1, f / 0.15f) * (1 - lisse.getInterpolation(Math.max(0, (f - 0.6f) / 0.4f))) : 0;
                invalidate(); lueurs.invalidate(); barre.invalidate(); barreAccueil.invalidate(); note.invalidate();
            });
            anim.setStartDelay(v && !hasWindowFocus() ? 500 : 0);        // ouverture de l'app : après le fondu d'Android
            anim.start();
        }
        @Override protected void onDraw(Canvas c) {
            cote = vers(cote, coteVise); nuit = vers(nuit, nuitVisee);
            if (cote != coteVise || nuit != nuitVisee) { postInvalidateOnAnimation(); barreAccueil.postInvalidateOnAnimation(); }
            place.setScale(getWidth() / (float) image.getWidth(), getHeight() / (float) image.getHeight());
            motif.setLocalMatrix(place);
            if (!SHADERS || couleur == 0 || couleur == 1) { p.setShader(motif); p.setColorFilter(teinte(couleur)); c.drawPaint(p); voiler(c); }
            else {
                onde.setInputShader("fond", motif); regler(onde);
                onde.setFloatUniform("cote", cote); onde.setFloatUniform("nuit", nuit);
                p.setShader(onde); p.setColorFilter(null); c.drawPaint(p);
            }
        }
    }

    private static float vers(float v, float cible) { return Math.abs(cible - v) < 0.01f ? cible : v + (cible - v) * 0.1f; }

    /** Dessin du pont : boîtier sombre et gros bouton rond ; un anneau s'en échappe pour montrer où appuyer. */
    private class Boitier extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Boitier() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), m = w / 2, t = SystemClock.uptimeMillis() % 1800 / 1800f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0C0B12); c.drawRoundRect(0, 0, w, w, dp(47), dp(47), p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1)); p.setColor(0x33FFFFFF); c.drawRoundRect(dp(0.5f), dp(0.5f), w - dp(0.5f), w - dp(0.5f), dp(47), dp(47), p);
            p.setStrokeWidth(dp(1.5f)); p.setColor(0x55FFFFFF); c.drawCircle(m, m, dp(56), p);
            p.setAlpha(Math.round(0x66 * (1 - t))); c.drawCircle(m, m, dp(56) + dp(34) * t, p);
            p.setStyle(Paint.Style.FILL); p.setColor(CLAIR); c.drawCircle(m, m, dp(43), p);
            if (etape == ATTENTE) postInvalidateOnAnimation();
        }
    }

    /** Verre fumé : le paysage flouté, vu à l'endroit exact du panneau, sous un voile sombre. */
    private class Verre extends Drawable {
        private final View vue; private final float rayon; private final int[] ou = new int[2];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), fume = new Paint(Paint.ANTI_ALIAS_FLAG), sombre = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BitmapShader image = new BitmapShader(flou, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final Matrix place = new Matrix();
        Verre(View vue, int rayon) { this.vue = vue; this.rayon = dp(rayon); fume.setColor(0xC7140C1C); sombre.setColor(NUIT); }
        @Override public void draw(Canvas c) {
            android.util.DisplayMetrics e = getResources().getDisplayMetrics(); Rect r = getBounds();
            vue.getLocationOnScreen(ou);
            place.setScale(e.widthPixels / (float) flou.getWidth(), e.heightPixels / (float) flou.getHeight());
            place.postTranslate(-ou[0], -ou[1]);
            image.setLocalMatrix(place); p.setShader(image); p.setColorFilter(teinte(fond.couleur));
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, rayon, rayon, p);
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, rayon, rayon, fume);
            if (fond.nuit > 0) { sombre.setAlpha(Math.round(255 * fond.nuit)); c.drawRoundRect(r.left, r.top, r.right, r.bottom, rayon, rayon, sombre); }
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Luminosité : se remplit par le bas ; haut/bas = 10 % de plus ou de moins, tout de suite sur les lampes. */
    private class Jauge extends View {
        private float niveau = -1; private int cible = -1; private ValueAnimator remplissage;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path forme = new Path();
        Jauge() { super(MainActivity.this); setFocusable(true); setDefaultFocusHighlightEnabled(false); }
        void niveau(int n) {
            if (n == cible) return;
            if (remplissage != null) remplissage.cancel();
            remplissage = ValueAnimator.ofFloat(cible < 0 ? n : niveau, n).setDuration(200);
            cible = n; setContentDescription("Luminosité " + n + " %");
            remplissage.addUpdateListener(a -> { niveau = (Float) a.getAnimatedValue(); invalidate(); });
            remplissage.start();
        }
        @Override public boolean onKeyDown(int code, KeyEvent ev) {
            int sens = code == KeyEvent.KEYCODE_DPAD_UP ? 1 : code == KeyEvent.KEYCODE_DPAD_DOWN ? -1 : 0;
            if (sens == 0) return super.onKeyDown(code, ev);
            prefs.edit().putInt("luminosite", Math.max(10, Math.min(100, prefs.getInt("luminosite", 100) + 10 * sens))).apply();
            refresh();
            return true;
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2, cy = h - dp(24);
            forme.reset(); forme.addRoundRect(0, 0, w, h, dp(11), dp(11), Path.Direction.CW);
            c.clipPath(forme);
            c.drawColor(0x26FFFFFF);
            p.setColor(CLAIR); c.drawRect(0, h * (1 - niveau / 100), w, h, p);
            p.setColor(niveau * h / 100 > dp(24) ? ENCRE : Color.WHITE);
            p.setStrokeWidth(dp(2)); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(cx, cy, dp(4.5f), p);
            for (int i = 0; i < 8; i++) {
                float x = (float) Math.cos(Math.PI * i / 4), y = (float) Math.sin(Math.PI * i / 4);
                c.drawLine(cx + x * dp(8), cy + y * dp(8), cx + x * dp(10.5f), cy + y * dp(10.5f), p);
            }
        }
    }
}
