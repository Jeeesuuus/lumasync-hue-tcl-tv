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

/** Écran unique, piloté à la télécommande : une barre de réglages en bas, chaque réglage ouvre un petit menu au-dessus de lui. */
public class MainActivity extends Activity {
    static volatile boolean visible;                 // l'app est à l'écran : les lampes prennent les couleurs du paysage
    private static final String[] MODES = {"Film", "Jeu"}, NIVEAUX = {"Subtile", "Modérée", "Élevée", "Extrême"};
    private static final int ENCRE = 0xFF0B0A12, CLAIR = 0xFFF5F4F9, LILAS = 0xFFC6BCCF;
    private static final boolean SHADERS = Build.VERSION.SDK_INT >= 33;      // avant Android 13 : simple fondu
    private static final int[] FOCUS = {android.R.attr.state_focused}, REPOS = {};

    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Bitmap flou;                             // paysage réduit : étiré, il fait le verre dépoli
    private Fond fond;
    private View barre, halo, marche, espace, options;
    private TextView valMode, valIntensite, valLuminosite, valEspace, note, etat;
    private Jauge jauge;
    private PopupWindow menu;
    private List<String[]> aires;                    // {id, nom} des zones créées dans l'app Hue ; null = pont injoignable
    private boolean recherche;
    private LinearLayout pont;                       // panneau d'association, tant qu'il est ouvert
    private final Map<String, String> ponts = new TreeMap<>();   // ponts trouvés sur le réseau : adresse -> nom
    private volatile NsdManager.DiscoveryListener ecoute;
    private volatile String attente;                 // adresse du pont dont on attend le bouton
    private String souci;                            // pourquoi la dernière association a échoué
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
        root.addView(fond.lueurs, new FrameLayout.LayoutParams(e.widthPixels / 4, e.heightPixels / 4));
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
            if (!pret()) espace.performClick();
            else if (actif() == running()) basculer(!running());
        });
        valMode = reglage(barre, "Mode", v -> {
            int n = prefs.getBoolean("jeu", false) ? 1 : 0;
            liste(v, MODES, n, i -> prefs.edit().putBoolean("jeu", i == 1).apply());
        });
        valIntensite = reglage(barre, "Intensité", v -> liste(v, NIVEAUX, prefs.getInt("niveau", 2), i -> prefs.edit().putInt("niveau", i).apply()));
        valLuminosite = reglage(barre, "Luminosité", v -> {
            LinearLayout l = panneau();
            jauge = new Jauge();
            jauge.setOnClickListener(x -> menu.dismiss());
            l.addView(jauge, new LinearLayout.LayoutParams(-1, dp(170)));
            refresh();
            ouvrir(v, l, 84);
        });
        valEspace = reglage(barre, "Espace", v -> { espace.requestFocus(); if (!associe()) ouvrirPont(); else if (aires == null) chercher(true); else choisirEspace(); });
        espace = (View) valEspace.getParent();
        options = rond(barre, R.drawable.ic_options, "Options");
        options.setOnClickListener(v -> {
            LinearLayout l = panneau();
            boolean auto = prefs.getBoolean("auto", true);
            ligne(l, "Démarrage automatique", auto, () -> { menu.dismiss(); prefs.edit().putBoolean("auto", !auto).apply(); });
            ligne(l, associe() ? "Changer de pont Hue" : "Relier un pont Hue", false, () -> { menu.dismiss(); ouvrirPont(); });
            etat = info(l, "");
            refresh();
            ouvrir(v, l, 270);
        });
        root.addView(barre, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) barre.getLayoutParams()).bottomMargin = dp(32);
        setContentView(root);

        fond.allumer(running());
        if (!running() && pret() && prefs.getBoolean("auto", true)) basculer(true); else refresh();
        marche.requestFocus();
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

    private void liste(View ancre, String[] noms, int choisi, Choix c) {
        LinearLayout l = panneau();
        for (int i = 0; i < noms.length; i++) { final int n = i; ligne(l, noms[i], i == choisi, () -> { menu.dismiss(); c.fait(n); refresh(); }); }
        ouvrir(ancre, l, 166);
        if (choisi >= 0) l.getChildAt(choisi).requestFocus();
    }
    private void choisirEspace() {
        if (aires == null || aires.isEmpty()) {
            LinearLayout l = panneau();
            info(l, aires == null ? "Pont Hue injoignable. Vérifie qu'il est allumé et sur le même réseau que la TV."
                    : "Aucune zone de divertissement. Crée-la dans l'app Hue du téléphone.");
            ouvrir(espace, l, 230);
            return;
        }
        final List<String[]> l = aires;              // une recherche peut remplacer aires pendant que le menu est ouvert
        String[] noms = new String[l.size()];
        for (int i = 0; i < noms.length; i++) noms[i] = l.get(i)[1];
        liste(espace, noms, indexAire(), i -> choisir(l.get(i)[0]));
    }
    private void choisir(String id) {
        boolean premier = !prefs.contains("ent");
        prefs.edit().putString("ent", id).apply();
        if (premier) basculer(true);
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
        int l = dp(largeur), x = barre.getLeft() + Math.min(ancre.getLeft() + (ancre.getWidth() - l) / 2, barre.getWidth() - dp(6) - l);
        montrer(contenu, l, Gravity.BOTTOM | Gravity.LEFT, x, dp(32 + 68 + 12));
    }
    /** Le menu est une fenêtre à part : Android y enferme le focus et la touche Retour la ferme. */
    private void montrer(LinearLayout contenu, int largeur, int ou, int x, int y) {
        PopupWindow m = menu = new PopupWindow(contenu, largeur, -2, true);
        m.setEnterTransition(new Fade().setDuration(140)); m.setExitTransition(new Fade().setDuration(100));
        m.setOnDismissListener(() -> { if (menu == m) { menu = null; jauge = null; etat = null; pont = null; attente = null; finEcoute(); } });
        m.showAtLocation(barre, ou, x, y);
    }

    // --- association du pont --------------------------------------------------------------
    private boolean associe() { return prefs.contains("key"); }
    private boolean pret() { return associe() && prefs.contains("ent"); }

    private void ouvrirPont() {
        souci = null;
        pont = panneau();
        remplirPont();
        ecouter();
        montrer(pont, dp(360), Gravity.CENTER, 0, -dp(50));
    }
    private void remplirPont() {
        if (pont == null) return;
        pont.removeAllViews();
        TextView t = texte("Relie ton pont Hue", 20, Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD); t.setPadding(dp(12), dp(10), dp(12), 0);
        pont.addView(t);
        if (attente != null) {
            String nom = ponts.get(attente);
            info(pont, "Appuie sur le bouton rond du pont « " + (nom != null ? nom : attente) + " ».");
            ligne(pont, "Annuler", false, () -> { attente = null; remplirPont(); });
        } else {
            info(pont, souci != null ? souci : ponts.isEmpty() ? "Recherche sur ton réseau…" : "Choisis le pont à relier.");
            for (Map.Entry<String, String> p : ponts.entrySet()) ligne(pont, p.getValue(), false, () -> associer(p.getKey()));
            ligne(pont, "Saisir son adresse IP", false, this::saisir);
        }
        pont.getChildAt(2).requestFocus();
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
                    if (a instanceof Inet4Address) ui.post(() -> { if (ponts.put(a.getHostAddress(), i.getServiceName()) == null && attente == null) remplirPont(); });
            }
        });
    }
    private void finEcoute() {
        if (ecoute != null) getSystemService(NsdManager.class).stopServiceDiscovery(ecoute);
        ecoute = null;
    }
    private void saisir() {
        menu.dismiss();
        EditText champ = new EditText(this);
        champ.setSingleLine(); champ.setInputType(android.text.InputType.TYPE_CLASS_PHONE); champ.setHint("10.0.0.20");
        FrameLayout cadre = new FrameLayout(this); cadre.setPadding(dp(20), 0, dp(20), 0); cadre.addView(champ);
        new android.app.AlertDialog.Builder(this).setTitle("Adresse IP du pont Hue").setView(cadre)
                .setNegativeButton("Annuler", (d, w) -> ouvrirPont())
                .setPositiveButton("Relier", (d, w) -> {
                    String a = champ.getText().toString().trim();
                    ouvrirPont();
                    if (android.util.Patterns.IP_ADDRESS.matcher(a).matches()) associer(a);
                    else { souci = "Cette adresse n'est pas valide."; remplirPont(); }
                }).show();
    }
    /** Interroge le pont chaque seconde jusqu'à l'appui sur son bouton, puis garde les clés sur la TV. */
    private void associer(String adresse) {
        attente = adresse; souci = null; remplirPont();
        new Thread(() -> {
            String[] cles = null; String echec = "Le bouton du pont n'a pas été pressé à temps.";
            for (int i = 0; i < 60 && cles == null && adresse.equals(attente); i++) {
                try { cles = HueNet.associe(adresse); } catch (Exception e) { android.util.Log.w(SyncService.TAG, "association", e); echec = "Ce pont Hue ne répond pas."; break; }
                if (cles == null) SyncService.sleep(1000);
            }
            final String[] c = cles; final String e = echec;
            runOnUiThread(() -> {
                if (!adresse.equals(attente)) return;                       // annulé entre-temps
                if (c == null) { attente = null; souci = e; remplirPont(); return; }
                menu.dismiss();
                if (running()) basculer(false);
                prefs.edit().putString("bridge", adresse).putString("key", c[0]).putString("psk", c[1]).remove("ent").apply();
                aires = null; espace.requestFocus();
                chercher(true);
            });
        }).start();
    }

    // --- zones du pont --------------------------------------------------------------------
    /** Demande les zones au pont ; ouvrir = afficher ensuite le menu Espace, si on est toujours dessus. */
    private void chercher(boolean ouvrir) {
        if (recherche || !associe()) return;
        recherche = true; refresh();
        new Thread(() -> {
            List<String[]> l = null;
            try { l = HueNet.de(prefs).areas(); } catch (Exception e) {}
            final List<String[]> recues = l;
            runOnUiThread(() -> {
                recherche = false; aires = recues; refresh();
                if (aires != null && aires.size() == 1 && !prefs.contains("ent")) choisir(aires.get(0)[0]);
                else if (ouvrir && visible && menu == null && espace.isFocused()) choisirEspace();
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
        valEspace.setText(!associe() ? "Aucun pont" : recherche ? "Recherche…" : aires == null ? "Injoignable" : aire < 0 ? "À choisir" : aires.get(aire)[1]);
        if (jauge != null) jauge.niveau(lum);
        marche.setContentDescription(on ? "Arrêter la synchronisation" : "Démarrer la synchronisation");
        float lueur = on ? lum / 100f : 0;
        fond.allumer(on);
        if (lueur != lueurHalo) halo.animate().alpha(lueurHalo = lueur).setDuration(500).setStartDelay(on ? fond.attente() : 0);
        String st = SyncService.status;
        String n = !associe() ? "Relie ton pont Hue pour commencer" : !pret() ? "Choisis un espace pour commencer"
                : !on ? "Synchronisation en pause"
                : SyncService.rootError ? "Accès root refusé : autorise « LumaSync TV » dans ton gestionnaire de root"
                : st.startsWith("synchro") ? "" : "Connexion au pont Hue…";
        note.setText(n); note.setVisibility(n.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        if (etat != null) etat.setText("État : " + (on ? st : "en pause") + "\nPont Hue : " + prefs.getString("bridge", "aucun") + "\nLumaSync TV, application non officielle");
    }
    @Override protected void onResume() {
        super.onResume(); visible = true;
        chercher(false);
        if (!associe()) barre.post(() -> { if (visible && menu == null) ouvrirPont(); });
        ui.post(new Runnable() { public void run() { refresh(); ui.postDelayed(this, 500); } });
    }
    @Override protected void onPause() {
        super.onPause(); visible = false; ui.removeCallbacksAndMessages(null);
        if (menu != null) menu.dismiss();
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
            + "float ecart(float2 xy) { return (length(xy - centre) - front * length(taille) * 1.1) * 1080.0 / taille.y; }"                         // distance au front de l'onde
            + "float crete(float e) { return exp(-e * e / 16000.0) * (1.0 - front * front); }"
            + "half visible(float e) { return half(1.0 - smoothstep(-110.0, 60.0, e)); }";
        private static final String ONDE = "uniform shader fond;" + COMMUN
            + "half4 main(float2 xy) {"
            + "  float e = ecart(xy);"
            + "  half3 c = fond.eval(xy - normalize(xy - centre) * crete(e) * sin(e / 32.0) * 26.0 * taille.y / 1080.0).rgb;"
            + "  return half4(mix(half3(dot(c, half3(0.213, 0.715, 0.072)) * 0.8), c, visible(e)), 1.0); }";
        private static final String LUEUR = "uniform float lueur; uniform float temps;" + COMMUN
            + "half3 irise(float x) { half a = half(fract(x) * 4.0); half3 bleu = half3(0.30, 0.55, 1.0);"
            + "  half3 c = mix(bleu, half3(0.68, 0.35, 1.0), smoothstep(0.0, 1.0, a)); c = mix(c, half3(1.0, 0.30, 0.58), smoothstep(1.0, 2.0, a));"
            + "  c = mix(c, half3(1.0, 0.62, 0.25), smoothstep(2.0, 3.0, a)); return mix(c, bleu, smoothstep(3.0, 4.0, a)); }"
            + "half4 main(float2 petit) {"
            + "  float2 xy = petit * 4.0; float e = ecart(xy);"
            + "  float b = min(min(xy.x, taille.x - xy.x), min(xy.y, taille.y - xy.y)) * 1080.0 / taille.y, a = atan(xy.y - taille.y * 0.5, xy.x - taille.x * 0.5) / 6.28319;"
            + "  float large = 34.0 + 14.0 * sin(a * 12.56637 + temps * 3.0) + 9.0 * sin(a * 25.13274 - temps * 4.3);"
            + "  half3 bord = irise(a * 2.0 - temps * 0.35) * visible(e) * half(exp(-b / large) * lueur);"
            + "  half3 anneau = irise(length(xy - centre) / taille.x - temps * 0.3) * half(crete(e) * 0.75);"
            + "  return half4(1.0 - (1.0 - bord) * (1.0 - anneau), 1.0); }";
        private final Bitmap image = BitmapFactory.decodeResource(getResources(), R.drawable.paysage);
        private final BitmapShader motif = new BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final RuntimeShader onde = SHADERS ? new RuntimeShader(ONDE) : null, lumiere = SHADERS ? new RuntimeShader(LUEUR) : null;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Matrix place = new Matrix();
        private float couleur, lueur; private Boolean on; private ValueAnimator anim;
        /** Lueurs calculées au quart de la taille puis agrandies : elles sont floues, et la TV tient ainsi 60 images/s. */
        final View lueurs = new View(MainActivity.this) {
            private final Paint q = new Paint();
            @Override protected void onDraw(Canvas c) {
                if (!SHADERS || lueur == 0) return;
                regler(lumiere); lumiere.setFloatUniform("lueur", lueur); lumiere.setFloatUniform("temps", anim.getCurrentPlayTime() / 1000f);
                q.setShader(lumiere); c.drawPaint(q);
            }
        };
        Fond() {
            super(MainActivity.this);
            Paint ecran = new Paint(Paint.FILTER_BITMAP_FLAG); ecran.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            lueurs.setLayerType(LAYER_TYPE_HARDWARE, ecran);
            lueurs.setPivotX(0); lueurs.setPivotY(0); lueurs.setScaleX(4); lueurs.setScaleY(4);
        }
        private void regler(RuntimeShader s) {
            s.setFloatUniform("taille", getWidth(), getHeight()); s.setFloatUniform("front", couleur);
            s.setFloatUniform("centre", barre.getLeft() + marche.getLeft() + marche.getWidth() / 2f, barre.getTop() + marche.getTop() + marche.getHeight() / 2f);
        }
        /** Temps avant que le halo prenne le relais de la lueur (ms). */
        long attente() { return anim != null && anim.isStarted() ? 1500 + anim.getStartDelay() : 0; }
        void allumer(boolean v) {
            if (on != null && on == v) return;
            boolean premier = on == null; on = v;
            if (premier) { couleur = v ? 1 : 0; return; }
            if (anim != null) anim.cancel();
            float depart = couleur; TimeInterpolator doux = new DecelerateInterpolator(1.4f), lisse = new AccelerateDecelerateInterpolator();
            anim = ValueAnimator.ofFloat(0, 1).setDuration(v ? 2600 : 700);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(x -> {
                float f = x.getAnimatedFraction();
                couleur = v ? depart + (1 - depart) * doux.getInterpolation(Math.min(1, f / 0.6f)) : depart * (1 - lisse.getInterpolation(f));
                lueur = v ? Math.min(1, f / 0.15f) * (1 - lisse.getInterpolation(Math.max(0, (f - 0.6f) / 0.4f))) : 0;
                invalidate(); lueurs.invalidate(); barre.invalidate(); note.invalidate();
            });
            anim.setStartDelay(v && !hasWindowFocus() ? 500 : 0);        // ouverture de l'app : après le fondu d'Android
            anim.start();
        }
        @Override protected void onDraw(Canvas c) {
            place.setScale(getWidth() / (float) image.getWidth(), getHeight() / (float) image.getHeight());
            motif.setLocalMatrix(place);
            if (!SHADERS || couleur == 0 || couleur == 1) { p.setShader(motif); p.setColorFilter(teinte(couleur)); }
            else { onde.setInputShader("fond", motif); regler(onde); p.setShader(onde); p.setColorFilter(null); }
            c.drawPaint(p);
        }
    }

    /** Verre fumé : le paysage flouté, vu à l'endroit exact du panneau, sous un voile sombre. */
    private class Verre extends Drawable {
        private final View vue; private final float rayon; private final int[] ou = new int[2];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), voile = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BitmapShader image = new BitmapShader(flou, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        private final Matrix place = new Matrix();
        Verre(View vue, int rayon) { this.vue = vue; this.rayon = dp(rayon); voile.setColor(0xC7140C1C); }
        @Override public void draw(Canvas c) {
            android.util.DisplayMetrics e = getResources().getDisplayMetrics(); Rect r = getBounds();
            vue.getLocationOnScreen(ou);
            place.setScale(e.widthPixels / (float) flou.getWidth(), e.heightPixels / (float) flou.getHeight());
            place.postTranslate(-ou[0], -ou[1]);
            image.setLocalMatrix(place); p.setShader(image); p.setColorFilter(teinte(fond.couleur));
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, rayon, rayon, p);
            c.drawRoundRect(r.left, r.top, r.right, r.bottom, rayon, rayon, voile);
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
