package com.flacplay.player;

import android.R;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.content.ClipData;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.widget.HorizontalScrollView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import com.flacplay.player.Library;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: /data/data/com.termux/files/home/gd-mod/player2/recovery/extracted/classes.dex */
public class MainActivity extends Activity {
    static final int GREY = -4936532;
    static final int PANEL = -870705642;
    static final int WHITE = -1;
    static MainActivity inst;
    LinearLayout actionRow;
    RowAdapter adapter;
    AudioManager am;
    Button backPill;
    ValueAnimator bgAnim;
    FrameLayout content;
    TextView dacChip;
    boolean dragging;
    boolean focusPaused;
    AudioFocusRequest focusReq;
    volatile int gen;
    boolean grid;
    GridView gv;
    ImageView headCover;
    TextView libStatus;
    View libView;
    TextView listSub;
    TextView listTitle;
    View listView;
    ListView lv;
    View miniBar;
    ImageView miniCover;
    ImageView miniPlay;
    ProgressBar miniProg;
    TextView miniSub;
    TextView miniTitle;
    boolean noSearchEvt;
    BroadcastReceiver noisyRx;
    ImageView nowCover;
    SeekBar nowSeek;
    TextView nowSub;
    Track nowT;
    TextView nowTimeL;
    TextView nowTimeR;
    TextView nowTitle;
    View nowView;
    volatile boolean paused;
    ImageView playBtn;
    volatile long pos;
    Thread pt;
    Button repBtn;
    View rootV;
    EditText searchEt;
    Button shufBtn;
    Button timerBtn;
    volatile long total;
    Handler ui;
    static int ACC = -2567984;
    static int ACC2 = -2567984;
    static final int[] COLS = {-9536584, -10780737, -9801793, -8755536, -9475426, -7705952, -10511698, -10511750, -6262641};
    static final String[] GL = {"music_note", "folder", "album", "person", "people", "label", "date", "edit", "playlist"};
    static final String[] FL = {"31", "62", "125", "250", "500", "1000", "2000", "4000", "8000", "16000"};
    int bgTop = -14805998;
    int themeSeq = 0;
    List<Track> all = new ArrayList();
    // CopyOnWriteArrayList: поток воспроизведения читает, UI меняет — без гонок
    volatile List<Track> queue = new CopyOnWriteArrayList<Track>();
    List<Track> curTracks = new ArrayList();
    volatile List<File> files = new CopyOnWriteArrayList<File>();
    Map<String, Track> byPath = new HashMap();
    Map<String, List<String>> playlists = new LinkedHashMap();
    List<Row> rows = new ArrayList();
    java.util.Set<String> selectedPaths = new java.util.LinkedHashSet<String>();
    boolean selectionMode = false;
    LinearLayout selectionBar;
    TextView selectionCount;
    volatile long seekReq = -1;
    volatile int curSr = 44100;
    volatile String dacLine = "";
    volatile int cur = WHITE;
    boolean bp = true;
    int screen = 0;
    int prevScreen = 0;
    int mode = 0;
    String group = null;
    String groupTitle = "";
    String query = "";
    int saveTick = 0;
    volatile long pendSeekMs = -1;
    volatile String pendSeekPath = null; // позиция из прошлой сессии относится только к этому файлу
    long lastTotalN = 0;
    boolean pendPause = false;
    int rgMode = 0; // ReplayGain: 0 выкл, 1 трек, 2 альбом
    volatile boolean externalOpen = false; // файл открыт снаружи (Open with) — не восстанавливаем прошлую очередь
    static boolean resumePlay = false; // новый экземпляр Activity продолжает игру прежнего
    List<Track> base = new ArrayList();
    volatile int shufMode = 0;
    volatile int repeat = 0;
    volatile int reorderTo = WHITE;
    volatile float fade = 1.0f;
    long sleepAt = 0;
    volatile boolean sleepEnd = false;
    boolean lastNotif = false;
    float speed = 1.0f;
    float pitch = 1.0f;
    boolean pitchLinked = true;
    float[] gains = new float[10];
    boolean eqOn = false;
    /** Параметрический EQ: полосы {тип, Hz, dB, Q}. */
    ArrayList<float[]> peq = new ArrayList<float[]>();
    boolean peqOn = false;
    float peqPre = 0f;
    int enhMode = 0;
    float[] rv = {0f, 1f, 0.3f, 1.8f, 1f, 0.5f, 20f, 1f, 80f, 10000f};
    ImageView likeBtn, dislikeBtn;
    Button actShuffle, actPlay, actImport, actExportAll, actExport;
    Boolean shownPlaying = null;
    String lastTimerStr = null;
    static String pendingExport = null;
    static final int RQ_EXPORT_ONE = 701, RQ_EXPORT_ALL = 702, RQ_IMPORT = 703;

    static class Row {
        Track cover;
        String extra;
        boolean isNew;
        String key;
        String sub;
        String title;
        Track track;

        Row() {
        }
    }

    static class Sq extends ImageView {
        Sq(Context context) {
            super(context);
        }

        @Override // android.widget.ImageView, android.view.View
        protected void onMeasure(int i, int i2) {
            super.onMeasure(i, i);
        }
    }

    /** Обложка подстраивается под пропорции картинки: прямоугольные обложки видны целиком. */
    static class FitCover extends ImageView {
        final int box;
        FitCover(Context context, int box) {
            super(context);
            this.box = box;
        }

        @Override
        protected void onMeasure(int i, int i2) {
            Drawable d = getDrawable();
            int iw = d == null ? 0 : d.getIntrinsicWidth();
            int ih = d == null ? 0 : d.getIntrinsicHeight();
            if (iw <= 0 || ih <= 0) {
                setMeasuredDimension(box, box);
                return;
            }
            float r = (float) iw / (float) ih;
            int mw, mh;
            if (r >= 1f) { mw = box; mh = Math.max(1, Math.round(box / r)); }
            else { mh = box; mw = Math.max(1, Math.round(box * r)); }
            setMeasuredDimension(mw, mh);
        }

        @Override
        public void setImageBitmap(Bitmap b) {
            super.setImageBitmap(b);
            requestLayout();
        }

        @Override
        public void setImageDrawable(Drawable dr) {
            super.setImageDrawable(dr);
            requestLayout();
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        setTheme(android.R.style.Theme_Material_NoActionBar);
        super.onCreate(bundle);
        Fonts.init(this);
        this.am = (AudioManager) getSystemService("audio");
        this.ui = new Handler(Looper.getMainLooper());
        MainActivity old = inst;
        if (old != null && old != this) {
            // Прежний экземпляр (уже уничтоженный) ещё играет. Останавливаем его движок,
            // запоминаем позицию и продолжим в этом экземпляре — иначе будет два плеера сразу.
            resumePlay = old.cur >= 0 && !old.paused;
            old.saveState();
            old.gen++;
            old.paused = true;
            old.ui.removeCallbacksAndMessages(null);
        }
        inst = this;
        this.noisyRx = new BroadcastReceiver() { // from class: com.flacplay.player.MainActivity.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (MainActivity.this.paused || MainActivity.this.cur < 0) {
                    return;
                }
                MainActivity.this.paused = true;
                MainActivity.this.notifyState();
            }
        };
        registerReceiver(this.noisyRx, new IntentFilter("android.media.AUDIO_BECOMING_NOISY"));
        this.shufMode = getSharedPreferences("ui", 0).getInt("shuf", 0);
        this.repeat = getSharedPreferences("ui", 0).getInt("rep", 0);
        this.rgMode = getSharedPreferences("ui", 0).getInt("rg", 0);
        if (this.rgMode < 0 || this.rgMode > 2) this.rgMode = 0;
        I18n.setCode(getSharedPreferences("ui", 0).getString("lang", I18n.detect()));
        buildUi();
        loadDsp();
        // Android 8-10: для записи тегов нужно ещё и WRITE (на 11+ его заменяет «доступ ко всем файлам»)
        boolean needWrite = Build.VERSION.SDK_INT < 30 && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0;
        if (checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0 || needWrite) {
            requestPermissions(needWrite
                    ? new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}
                    : new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, 1);
        } else {
            scan();
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            this.ui.postDelayed(new Runnable() { // from class: com.flacplay.player.MainActivity.2
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        MainActivity.this.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
                    } catch (Throwable th) {
                    }
                }
            }, 1500L);
        }
        tick();
        if (bundle == null) handleView(getIntent());
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleView(intent);
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        if (i == 1) {
            if (iArr != null && iArr.length > 0 && iArr[0] == 0) {
                scan();
            } else {
                Toast.makeText(this, Tx.t("perm_denied"), 1).show();
            }
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        back();
    }

    int dp(int i) {
        return (int) ((i * getResources().getDisplayMetrics().density) + 0.5f);
    }

    GradientDrawable shape(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(i2));
        return gradientDrawable;
    }

    void round(View view, final int i) {
        view.setClipToOutline(true);
        view.setOutlineProvider(new ViewOutlineProvider() { // from class: com.flacplay.player.MainActivity.3
            @Override // android.view.ViewOutlineProvider
            public void getOutline(View view2, Outline outline) {
                outline.setRoundRect(0, 0, view2.getWidth(), view2.getHeight(), MainActivity.this.dp(i));
            }
        });
    }

    TextView tv(String str, int i, int i2, boolean z) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(i);
        textView.setTextColor(i2);
        if (z) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return textView;
    }

    Button pill(String str, View.OnClickListener onClickListener) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextColor(WHITE);
        button.setTextSize(14.0f);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(587202559);
        gradientDrawable.setStroke(dp(2), -1996488705);
        gradientDrawable.setCornerRadius(dp(24));
        button.setBackground(gradientDrawable);
        button.setStateListAnimator(null);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(18), 0, dp(18), 0);
        button.setOnClickListener(onClickListener);
        pressAnim(button);
        return button;
    }

    Button circ(String str, int i, int i2, int i3, View.OnClickListener onClickListener) {
        int i4 = WHITE;
        boolean z = i == WHITE;
        Button button = new Button(this);
        button.setText(str);
        if (z) {
            i4 = -16777216;
        }
        button.setTextColor(i4);
        button.setTextSize(i3);
        button.setAllCaps(false);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(z ? ACC : 1157627903);
        button.setBackground(gradientDrawable);
        button.setStateListAnimator(null);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(0, 0, 0, 0);
        button.setOnClickListener(onClickListener);
        pressAnim(button);
        return button;
    }

    void pressAnim(View view) {
        view.setOnTouchListener(new View.OnTouchListener() { // from class: com.flacplay.player.MainActivity.4
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                int action = motionEvent.getAction();
                if (action != 0) {
                    if (action == 1 || action == 3) {
                        view2.animate().scaleX(1.0f).scaleY(1.0f).setDuration(140L).start();
                        return false;
                    }
                    return false;
                }
                view2.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90L).start();
                return false;
            }
        });
    }

    LinearLayout.LayoutParams lp(int i, int i2, int i3, int i4, int i5, int i6) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(i, i2);
        layoutParams.setMargins(i3, i4, i5, i6);
        return layoutParams;
    }

    Drawable ic(String name, int color, int dpSize) {
        return Icons.get(name, color, dp(dpSize));
    }

    void setIcon(ImageView v, String name, int color, int dpSize) {
        v.setImageDrawable(ic(name, color, dpSize));
    }

    ImageView iconBtn(String name, boolean main, int sizeDp, int iconDp, View.OnClickListener l) {
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(1);
        g.setColor(main ? ACC : 1157627903);
        v.setBackground(g);
        v.setImageDrawable(ic(name, main ? -16777216 : WHITE, iconDp));
        v.setOnClickListener(l);
        pressAnim(v);
        return v;
    }

    /** Текст с маленькой иконкой слева (вместо unicode-символов). */
    CharSequence withIcon(String icon, String text, int dpSize) {
        SpannableStringBuilder sb = new SpannableStringBuilder(" ");
        sb.setSpan(new ImageSpan(ic(icon, WHITE, dpSize), 0), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (text != null && text.length() > 0) sb.append("  ").append(text);
        return sb;
    }

    Button pillI(String icon, String text, View.OnClickListener l) {
        Button b = pill("", l);
        b.setText(withIcon(icon, text, 16));
        if (text == null || text.length() == 0) b.setPadding(dp(14), 0, dp(14), 0);
        return b;
    }

    void updateLikeButtons() {
        if (likeBtn == null || dislikeBtn == null) return;
        int r = nowT == null ? 0 : nowT.rating;
        setIcon(likeBtn, r == 1 ? "favorite" : "favorite_border", r == 1 ? ACC : WHITE, 24);
        setIcon(dislikeBtn, r == -1 ? "thumb_down" : "thumb_down_border", r == -1 ? ACC : WHITE, 22);
    }

    void updatePlayIcons(boolean playing) {
        if (shownPlaying != null && shownPlaying.booleanValue() == playing) return;
        shownPlaying = Boolean.valueOf(playing);
        String n = playing ? "pause" : "play";
        if (playBtn != null) setIcon(playBtn, n, -16777216, 40);
        if (miniPlay != null) setIcon(miniPlay, n, -16777216, 20);
    }

    String fmt(long j) {
        return (j / 60) + ":" + (j % 60 < 10 ? "0" : "") + (j % 60);
    }

    String ext(String str) {
        int iLastIndexOf = str.lastIndexOf(46);
        return iLastIndexOf < 0 ? "" : str.substring(iLastIndexOf + 1).toLowerCase();
    }

    void buildUi() {
        shownPlaying = null;
        lastTimerStr = null;
        getWindow().setStatusBarColor(-15595478);
        getWindow().setNavigationBarColor(-16448251);
        getWindow().setSoftInputMode(16);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        this.rootV = linearLayout;
        setBg(this.bgTop);
        this.content = new FrameLayout(this);
        this.libView = buildLibView();
        this.listView = buildListView();
        this.nowView = buildNowView();
        this.content.addView(this.libView, new FrameLayout.LayoutParams(WHITE, WHITE));
        this.content.addView(this.listView, new FrameLayout.LayoutParams(WHITE, WHITE));
        this.content.addView(this.nowView, new FrameLayout.LayoutParams(WHITE, WHITE));
        this.miniBar = buildMini();
        linearLayout.addView(this.content, new LinearLayout.LayoutParams(WHITE, 0, 1.0f));
        linearLayout.addView(this.miniBar, lp(WHITE, -2, dp(10), dp(4), dp(10), dp(4)));
        linearLayout.addView(buildNav(), lp(WHITE, dp(56), dp(10), dp(2), dp(10), dp(8)));
        setContentView(linearLayout);
        Fonts.watch(this.libView, Fonts.LIB);
        Fonts.watch(this.listView, Fonts.LIB);
        Fonts.watch(this.nowView, Fonts.PLAYER);
        Fonts.watch(this.miniBar, Fonts.NAV);
        Fonts.watch(linearLayout.getChildAt(linearLayout.getChildCount() - 1), Fonts.NAV);
        showScreen(this.screen);
        if (this.nowT != null) {
            showNow(this.nowT);
        }
        if (this.screen == 1) {
            refreshList();
        }
    }

    void showScreen(int i) {
        float fDp;
        float fDp2;
        float fDp3;
        float fDp4;
        final int i2 = this.screen;
        if (i == 2 && this.screen != 2) {
            this.prevScreen = this.screen;
        }
        this.screen = i;
        View[] viewArr = {this.libView, this.listView, this.nowView};
        this.miniBar.setVisibility(i == 2 ? 8 : 0);
        if (i != 1) {
            hideKb();
        }
        if (i2 == i || viewArr[i2].getVisibility() != 0) {
            int i3 = 0;
            while (i3 < 3) {
                viewArr[i3].animate().cancel();
                viewArr[i3].setAlpha(1.0f);
                viewArr[i3].setTranslationX(0.0f);
                viewArr[i3].setTranslationY(0.0f);
                viewArr[i3].setVisibility(i3 == i ? 0 : 8);
                i3++;
            }
            return;
        }
        for (int i4 = 0; i4 < 3; i4++) {
            if (i4 != i && i4 != i2) {
                viewArr[i4].animate().cancel();
                viewArr[i4].setVisibility(8);
            }
        }
        View view = viewArr[i];
        final View view2 = viewArr[i2];
        view.animate().cancel();
        view2.animate().cancel();
        if (i == 2) {
            fDp4 = dp(90);
            fDp3 = 0.0f;
            fDp2 = 0.0f;
            fDp = 0.0f;
        } else if (i2 == 2) {
            fDp3 = dp(90);
            fDp2 = 0.0f;
            fDp4 = 0.0f;
            fDp = 0.0f;
        } else if (i > i2) {
            fDp = dp(48);
            fDp2 = -dp(24);
            fDp3 = 0.0f;
            fDp4 = 0.0f;
        } else {
            fDp = -dp(48);
            fDp2 = dp(24);
            fDp3 = 0.0f;
            fDp4 = 0.0f;
        }
        view.setVisibility(0);
        view.setAlpha(0.0f);
        view.setTranslationX(fDp);
        view.setTranslationY(fDp4);
        if (i2 == 2) {
            view2.bringToFront();
        } else {
            view.bringToFront();
        }
        view.animate().alpha(1.0f).translationX(0.0f).translationY(0.0f).setDuration(260L).setInterpolator(new DecelerateInterpolator(1.5f)).start();
        view2.animate().alpha(0.0f).translationX(fDp2).translationY(fDp3).setDuration(200L).withEndAction(new Runnable() { // from class: com.flacplay.player.MainActivity.5
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.screen != i2) {
                    view2.setVisibility(8);
                }
                view2.setAlpha(1.0f);
                view2.setTranslationX(0.0f);
                view2.setTranslationY(0.0f);
            }
        }).start();
    }

    void hideKb() {
        try {
            ((InputMethodManager) getSystemService("input_method")).hideSoftInputFromWindow(this.content.getWindowToken(), 0);
        } catch (Throwable th) {
        }
    }

    void back() {
        if (this.selectionMode) {
            exitSelection();
            return;
        }
        if (this.screen == 2) {
            showScreen(this.prevScreen != 2 ? this.prevScreen : 0);
            return;
        }
        if (this.screen == 1) {
            if (this.mode == 9 || this.group == null) {
                showScreen(0);
                return;
            } else {
                this.group = null;
                refreshList();
                return;
            }
        }
        if (this.cur >= 0 && !this.paused) {
            moveTaskToBack(true);
        } else {
            finish();
        }
    }

    void openMode(int i) {
        this.mode = i;
        this.group = null;
        this.groupTitle = "";
        this.query = "";
        this.noSearchEvt = true;
        this.searchEt.setText("");
        this.noSearchEvt = false;
        showScreen(1);
        refreshList();
        if (i == 9) {
            this.searchEt.requestFocus();
            this.ui.postDelayed(new Runnable() { // from class: com.flacplay.player.MainActivity.6
                @Override // java.lang.Runnable
                public void run() {
                    ((InputMethodManager) MainActivity.this.getSystemService("input_method")).showSoftInput(MainActivity.this.searchEt, 0);
                }
            }, 200L);
        }
    }

    View buildLibView() {
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(24), dp(24), dp(24), dp(16));
        TextView textViewTv = tv(I18n.t(0), 32, WHITE, false);
        textViewTv.setTypeface(Typeface.create("sans-serif-light", 0));
        linearLayout.addView(textViewTv);
        this.libStatus = tv("", 12, GREY, false);
        linearLayout.addView(this.libStatus, lp(WHITE, -2, 0, 0, 0, dp(14)));
        for (int i_ = 0; i_ < 9; i_++) { final int i = i_;
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.setPadding(0, dp(10), 0, dp(10));
            ImageView textViewTv2 = new ImageView(this);
            textViewTv2.setScaleType(ImageView.ScaleType.CENTER);
            textViewTv2.setImageDrawable(ic(GL[i], WHITE, 24));
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setShape(1);
            gradientDrawable.setColor(COLS[i]);
            textViewTv2.setBackground(gradientDrawable);
            linearLayout2.addView(textViewTv2, new LinearLayout.LayoutParams(dp(46), dp(46)));
            TextView textViewTv3 = tv(I18n.t(i + 1), 19, WHITE, false);
            textViewTv3.setPadding(dp(18), 0, 0, 0);
            linearLayout2.addView(textViewTv3);
            linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.7
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    MainActivity.this.openMode(i);
                }
            });
            pressAnim(linearLayout2);
            linearLayout.addView(linearLayout2);
        }
int[] extraModes = {10, 11, 12, 13, 14, 15, 16};
        String[] extraGlyphs = {"list", "favorite", "thumb_down", "bar_chart", "schedule", "history", "timer"};
        int[] extraColors = {0xFF8A7AC4, 0xFFE05A5A, 0xFF5A6ED0, 0xFFD0A05A, 0xFF5AA0D0, 0xFF7AC47A, 0xFFC47AA8};
        String[] extraKeys = {"queue", "liked", "disliked", "mostplayed", "longest", "recent", "short"};
        for (int ei = 0; ei < extraModes.length; ei++) {
            final int em = extraModes[ei];
            LinearLayout erow = new LinearLayout(this);
            erow.setOrientation(0);
            erow.setGravity(16);
            erow.setPadding(0, dp(10), 0, dp(10));
            ImageView eic = new ImageView(this);
            eic.setScaleType(ImageView.ScaleType.CENTER);
            eic.setImageDrawable(ic(extraGlyphs[ei], WHITE, 24));
            GradientDrawable egd = new GradientDrawable();
            egd.setShape(1);
            egd.setColor(extraColors[ei]);
            eic.setBackground(egd);
            erow.addView(eic, new LinearLayout.LayoutParams(dp(46), dp(46)));
            TextView enm = tv(I18n.x(extraKeys[ei]), 19, WHITE, false);
            enm.setPadding(dp(18), 0, 0, 0);
            erow.addView(enm);
            erow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) { MainActivity.this.openMode(em); }
            });
            pressAnim(erow);
            linearLayout.addView(erow);
        }
        scrollView.addView(linearLayout);
        return scrollView;
    }

    /** Порог вкладки «Короткие», мс. */
    static final int SHORT_MS = 60000;

    View buildListView() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(14), dp(12), dp(14), 0);
        this.backPill = pill("", new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.back();
            }
        });
        linearLayout.addView(this.backPill, new LinearLayout.LayoutParams(-2, dp(44)));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(0, dp(12), 0, dp(6));
        this.headCover = new ImageView(this);
        this.headCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.headCover.setBackground(shape(-14015452, 14));
        round(this.headCover, 14);
        this.headCover.setVisibility(8);
        linearLayout2.addView(this.headCover, new LinearLayout.LayoutParams(dp(110), dp(110)));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(4), 0, 0, 0);
        this.listTitle = tv("", 26, WHITE, true);
        this.listSub = tv("", 13, GREY, false);
        linearLayout3.addView(this.listTitle);
        linearLayout3.addView(this.listSub);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        this.actionRow = new FitRow(this);
        this.actShuffle = pillI("shuffle", I18n.t(18), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.playList(MainActivity.this.curTracks, 0, true);
            }
        });
        this.actionRow.addView(this.actShuffle, lp(-2, dp(44), 0, dp(4), dp(8), dp(8)));
        this.actPlay = pillI("play", I18n.t(16), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.playList(MainActivity.this.curTracks, 0, false);
            }
        });
        this.actionRow.addView(this.actPlay, lp(-2, dp(44), 0, dp(4), dp(8), dp(8)));
        this.actExport = pillI("download", "", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.exportPlaylist(MainActivity.this.group);
            }
        });
        this.actionRow.addView(this.actExport, lp(-2, dp(44), 0, dp(4), dp(8), dp(8)));
        this.actImport = pillI("upload", Tx.t("pl_import_short"), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.importPlaylists();
            }
        });
        this.actionRow.addView(this.actImport, lp(-2, dp(44), 0, dp(4), dp(8), dp(8)));
        this.actExportAll = pillI("download", Tx.t("pl_export_all_short"), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.exportAllPlaylists();
            }
        });
        this.actionRow.addView(this.actExportAll, lp(-2, dp(44), 0, dp(4), dp(8), dp(8)));
        this.actExport.setVisibility(8);
        this.actImport.setVisibility(8);
        this.actExportAll.setVisibility(8);

        this.selectionBar = new LinearLayout(this);
        this.selectionBar.setOrientation(1);
        this.selectionBar.setPadding(0, dp(4), 0, dp(6));

        this.selectionCount = tv(I18n.x("selected") + ": 0", 13, WHITE, true);
        this.selectionBar.addView(
            this.selectionCount,
            new LinearLayout.LayoutParams(-1, -2)
        );
        FitRow selRow = new FitRow(this);
        selRow.setGravity(5);
        this.selectionBar.addView(selRow, new LinearLayout.LayoutParams(-1, -2));

        selRow.addView(pill(I18n.x("select_all"), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.selectAllVisible();
            }
        }), lp(-2, dp(40), 0, 0, dp(4), 0));

        selRow.addView(pill(I18n.x("actions"), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.showSelectionActions();
            }
        }), lp(-2, dp(40), 0, 0, dp(4), 0));

        selRow.addView(pill(I18n.x("cancel"), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.exitSelection();
            }
        }), lp(-2, dp(40), 0, 0, 0, 0));

        this.selectionBar.setVisibility(8);
        this.searchEt = new EditText(this);
        this.searchEt.setSingleLine(true);
        this.searchEt.setHint(I18n.t(10));
        this.searchEt.setHintTextColor(-8752526);
        this.searchEt.setTextColor(WHITE);
        this.searchEt.setBackground(shape(PANEL, 20));
        this.searchEt.setPadding(dp(16), dp(10), dp(16), dp(10));
        this.searchEt.addTextChangedListener(new TextWatcher() { // from class: com.flacplay.player.MainActivity.11
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                if (!MainActivity.this.noSearchEvt) {
                    String lowerCase = editable.toString().trim().toLowerCase();
                    if (!lowerCase.equals(MainActivity.this.query)) {
                        MainActivity.this.query = lowerCase;
                        MainActivity.this.refreshList();
                    }
                }
            }
        });
        this.searchEt.setVisibility(8);
        linearLayout.addView(this.searchEt, lp(WHITE, -2, 0, dp(4), 0, dp(8)));
        this.adapter = new RowAdapter();
        this.lv = new ListView(this);
        this.lv.setDividerHeight(0);
        this.lv.addHeaderView(this.actionRow, null, false);
        
        this.lv.setAdapter((ListAdapter) this.adapter);
        this.gv = new GridView(this);
        this.gv.setNumColumns(3);
        this.gv.setHorizontalSpacing(dp(10));
        this.gv.setVerticalSpacing(dp(12));
        this.gv.setAdapter((ListAdapter) this.adapter);
        AdapterView.OnItemClickListener onItemClickListener = new AdapterView.OnItemClickListener() { // from class: com.flacplay.player.MainActivity.12
            @Override // android.widget.AdapterView.OnItemClickListener
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
                int rowIndex = i;
                if (adapterView == MainActivity.this.lv) {
                    rowIndex -= MainActivity.this.lv.getHeaderViewsCount();

                }
                if (rowIndex >= 0 && rowIndex < MainActivity.this.rows.size()) {
                    Row row = MainActivity.this.rows.get(rowIndex);
                    if (MainActivity.this.selectionMode) {
                        if (row.track != null) {
                            MainActivity.this.toggleSelection(row.track);
                        } else if (!row.isNew && row.key != null && MainActivity.this.mode >= 1 && MainActivity.this.mode <= 7) {
                            MainActivity.this.toggleGroupSelection(row.key);
                        }
                        return;
                    }
                    if (!row.isNew) {
                        if (row.track == null) {
                            MainActivity.this.group = row.key;
                            MainActivity.this.groupTitle = row.title;
                            MainActivity.this.refreshList();
                            return;
                        }
                        int iIndexOf = MainActivity.this.curTracks.indexOf(row.track);
                        MainActivity mainActivity = MainActivity.this;
                        List<Track> list = MainActivity.this.curTracks;
                        if (iIndexOf < 0) {
                            iIndexOf = 0;
                        }
                        mainActivity.playList(list, iIndexOf, false);
                        return;
                    }
                    MainActivity.this.newPlaylist(null);
                }
            }
        };
        AdapterView.OnItemLongClickListener onItemLongClickListener = new AdapterView.OnItemLongClickListener() { // from class: com.flacplay.player.MainActivity.13
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long j) {
                int rowIndex = i;
                if (adapterView == MainActivity.this.lv) {
                    rowIndex -= MainActivity.this.lv.getHeaderViewsCount();

                }
                if (rowIndex >= 0 && rowIndex < MainActivity.this.rows.size()) {
                    final Row row = MainActivity.this.rows.get(rowIndex);
                    if (row.track != null) {
                        MainActivity.this.enterSelection(row.track);
                    } else if (row.key != null && !row.isNew
                            && MainActivity.this.mode >= 1
                            && MainActivity.this.mode <= 7) {
                        MainActivity.this.toggleGroupSelection(row.key);
                    } else if (MainActivity.this.mode == 8 && row.key != null) {
                        MainActivity.this.playlistMenu(row.key);
                    }
                }
                return true;
            }
        };
        this.lv.setOnItemClickListener(onItemClickListener);
        this.gv.setOnItemClickListener(onItemClickListener);
        this.lv.setOnItemLongClickListener(onItemLongClickListener);
        this.gv.setOnItemLongClickListener(onItemLongClickListener);
        FrameLayout listContainer = new FrameLayout(this);

        listContainer.addView(this.lv,
                new FrameLayout.LayoutParams(WHITE, WHITE));
        listContainer.addView(this.gv,
                new FrameLayout.LayoutParams(WHITE, WHITE));

        this.selectionBar.setBackground(shape(PANEL, 20));
        this.selectionBar.setPadding(
                dp(12), dp(4), dp(12), dp(6));
        this.selectionBar.setElevation(dp(12));

        FrameLayout.LayoutParams selectionParams =
                new FrameLayout.LayoutParams(
                        WHITE, -2, android.view.Gravity.BOTTOM);
        selectionParams.setMargins(
                dp(10), 0, dp(10), dp(10));

        listContainer.addView(this.selectionBar, selectionParams);

        linearLayout.addView(listContainer,
                new LinearLayout.LayoutParams(WHITE, 0, 1.0f));
        return linearLayout;
    }

    class RowAdapter extends BaseAdapter {
        RowAdapter() {
        }

        @Override
        public int getCount() {
            return MainActivity.this.rows.size();
        }

        @Override
        public Object getItem(int i) {
            return MainActivity.this.rows.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public int getViewTypeCount() {
            return 3;
        }

        @Override
        public int getItemViewType(int i) {
            return MainActivity.this.grid ? 1 : 0;
        }

        void updateSelectionIndicator(ImageView indicator, Row row) {
            if (!MainActivity.this.selectionMode) {
                indicator.setVisibility(View.GONE);
                return;
            }

            int state;
            if (row.track != null) {
                state = MainActivity.this.selectedPaths.contains(row.track.path) ? 2 : 0;
            } else if (!row.isNew && row.key != null
                    && MainActivity.this.mode >= 1
                    && MainActivity.this.mode <= 7) {
                state = MainActivity.this.groupSelectionState(row.key);
            } else {
                indicator.setVisibility(View.GONE);
                return;
            }

            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);

            if (state == 2) {
                circle.setColor(MainActivity.WHITE);
                indicator.setImageDrawable(MainActivity.this.ic("check", MainActivity.PANEL, 16));
            } else {
                circle.setColor(Color.TRANSPARENT);
                circle.setStroke(
                        MainActivity.this.dp(2),
                        state == 1 ? MainActivity.WHITE : MainActivity.GREY
                );
                indicator.setImageDrawable(state == 1 ? MainActivity.this.ic("minus", MainActivity.WHITE, 14) : null);
            }

            indicator.setBackground(circle);
            indicator.setVisibility(View.VISIBLE);
        }

        @Override
        public View getView(int i, View view, ViewGroup viewGroup) {
            int rowIndex = i;
            View view2 = view;

            if (view2 == null) {
                if (MainActivity.this.grid) {
                    LinearLayout layout = new LinearLayout(MainActivity.this);
                    layout.setOrientation(1);

                    Sq cover = new Sq(MainActivity.this);
                    cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    cover.setBackground(MainActivity.this.shape(-14015452, 14));
                    MainActivity.this.round(cover, 14);
                    layout.addView(cover,
                            new LinearLayout.LayoutParams(MainActivity.WHITE, -2));

                    TextView title = MainActivity.this.tv("", 14, MainActivity.WHITE, true);
                    title.setSingleLine(true);
                    title.setEllipsize(TextUtils.TruncateAt.END);
                    title.setPadding(MainActivity.this.dp(4),
                            MainActivity.this.dp(6), 0, 0);

                    TextView sub = MainActivity.this.tv("", 12, MainActivity.GREY, false);
                    sub.setSingleLine(true);
                    sub.setEllipsize(TextUtils.TruncateAt.END);
                    sub.setPadding(MainActivity.this.dp(4), 0, 0,
                            MainActivity.this.dp(4));

                    layout.addView(title);
                    layout.addView(sub);
                    layout.setTag(new View[]{cover, title, sub, null});
                    view2 = layout;
                } else {
                    LinearLayout layout = new LinearLayout(MainActivity.this);
                    layout.setOrientation(0);
                    layout.setGravity(16);
                    layout.setPadding(0, MainActivity.this.dp(6),
                            0, MainActivity.this.dp(6));

                    ImageView indicator = new ImageView(MainActivity.this);
                    indicator.setScaleType(ImageView.ScaleType.CENTER);

                    LinearLayout.LayoutParams indicatorParams =
                            new LinearLayout.LayoutParams(
                                    MainActivity.this.dp(24),
                                    MainActivity.this.dp(24));
                    indicatorParams.rightMargin = MainActivity.this.dp(10);
                    layout.addView(indicator, indicatorParams);

                    ImageView cover = new ImageView(MainActivity.this);
                    cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    cover.setBackground(MainActivity.this.shape(-14015452, 10));
                    MainActivity.this.round(cover, 10);

                    layout.addView(cover, new LinearLayout.LayoutParams(
                            MainActivity.this.dp(58), MainActivity.this.dp(58)));

                    LinearLayout textLayout = new LinearLayout(MainActivity.this);
                    textLayout.setOrientation(1);
                    textLayout.setPadding(MainActivity.this.dp(12), 0, 0, 0);

                    TextView title = MainActivity.this.tv("", 17,
                            MainActivity.WHITE, true);
                    title.setSingleLine(true);
                    title.setEllipsize(TextUtils.TruncateAt.END);

                    TextView sub = MainActivity.this.tv("", 13,
                            MainActivity.GREY, false);
                    sub.setSingleLine(true);
                    sub.setEllipsize(TextUtils.TruncateAt.END);

                    TextView extra = MainActivity.this.tv("", 12,
                            -7699838, false);
                    extra.setSingleLine(true);

                    textLayout.addView(title);
                    textLayout.addView(sub);
                    textLayout.addView(extra);

                    layout.addView(textLayout,
                            new LinearLayout.LayoutParams(0, -2, 1.0f));

                    layout.setTag(new View[]{
                            cover, title, sub, extra, indicator
                    });
                    view2 = layout;
                }
            }

            View[] views = (View[]) view2.getTag();
            Row row = MainActivity.this.rows.get(rowIndex);

            ((TextView) views[1]).setText(row.title);
            ((TextView) views[2]).setText(
                    row.sub == null ? "" : row.sub);

            if (views[3] != null) {
                TextView extra = (TextView) views[3];
                extra.setText(row.extra == null ? "" : row.extra);
                extra.setVisibility(row.extra == null ? View.GONE : View.VISIBLE);
            }

            if (!MainActivity.this.grid && views.length > 4) {
                updateSelectionIndicator((ImageView) views[4], row);
            }

            ImageView cover = (ImageView) views[0];
            if (row.cover != null) {
                Covers.async(row.cover,
                        MainActivity.this.grid ? 360 : 160, cover);
            } else {
                cover.setTag(null);
                cover.setImageDrawable(null);
            }

            return view2;
        }
    }

    View buildNowView() {
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        linearLayout.setPadding(dp(18), dp(12), dp(18), dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(0);
        top.setGravity(16);
        top.addView(pillI("chevron_down", I18n.t(0), new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.back();
            }
        }), new LinearLayout.LayoutParams(-2, dp(44)));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
        top.addView(iconBtn("more", false, 44, 22, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (MainActivity.this.nowT != null) MainActivity.this.trackMenu(MainActivity.this.nowT);
            }
        }), new LinearLayout.LayoutParams(dp(44), dp(44)));
        linearLayout.addView(top, new LinearLayout.LayoutParams(WHITE, -2));

        FrameLayout coverBox = new FrameLayout(this);
        this.nowCover = new FitCover(this, dp(306));
        this.nowCover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        this.nowCover.setBackground(shape(-14015452, 20));
        round(this.nowCover, 20);
        this.nowCover.setElevation(dp(12));
        coverBox.addView(this.nowCover, new FrameLayout.LayoutParams(-2, -2, android.view.Gravity.CENTER));
        linearLayout.addView(coverBox, lp(dp(306), dp(306), 0, dp(14), 0, dp(14)));

        this.nowTitle = tv("", 22, WHITE, true);
        this.nowTitle.setSingleLine(true);
        this.nowTitle.setEllipsize(TextUtils.TruncateAt.END);
        this.nowSub = tv("", 14, GREY, false);
        this.nowSub.setSingleLine(true);
        this.nowSub.setEllipsize(TextUtils.TruncateAt.END);
        View.OnClickListener onClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.tagsDialog(MainActivity.this.nowT);
            }
        };
        this.nowTitle.setOnClickListener(onClickListener);
        this.nowSub.setOnClickListener(onClickListener);
        linearLayout.addView(this.nowTitle, new LinearLayout.LayoutParams(WHITE, -2));
        linearLayout.addView(this.nowSub, new LinearLayout.LayoutParams(WHITE, -2));
        this.nowSeek = new SeekBar(this);
        this.nowSeek.setProgressTintList(ColorStateList.valueOf(ACC));
        this.nowSeek.setThumbTintList(ColorStateList.valueOf(ACC));
        this.nowSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                MainActivity.this.dragging = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                MainActivity.this.dragging = false;
                MainActivity.this.seekReq = ((long) seekBar.getProgress()) * ((long) MainActivity.this.curSr);
                MainActivity.this.pos = MainActivity.this.seekReq;
            }
        });
        linearLayout.addView(this.nowSeek, lp(WHITE, -2, 0, dp(10), 0, 0));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        this.nowTimeL = tv("0:00", 12, GREY, false);
        this.nowTimeR = tv("0:00", 12, GREY, false);
        linearLayout2.addView(this.nowTimeL, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(this.nowTimeR);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(WHITE, -2));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(17);
        linearLayout3.addView(iconBtn("prev", false, 64, 30, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.prev();
            }
        }), lp(dp(64), dp(64), dp(8), 0, dp(8), 0));
        this.playBtn = iconBtn("play", true, 84, 40, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.togglePlay();
            }
        });
        linearLayout3.addView(this.playBtn, lp(dp(84), dp(84), dp(8), 0, dp(8), 0));
        linearLayout3.addView(iconBtn("next", false, 64, 30, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.next();
            }
        }), lp(dp(64), dp(64), dp(8), 0, dp(8), 0));
        linearLayout.addView(linearLayout3, lp(WHITE, -2, 0, dp(14), 0, dp(10)));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        this.shufBtn = pill("", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.shuffleDialog();
            }
        });
        this.repBtn = pill("", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.repeatDialog();
            }
        });
        this.timerBtn = pill("", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.timerDialog();
            }
        });
        for (Button button : new Button[]{this.shufBtn, this.repBtn, this.timerBtn}) {
            button.setTextSize(12.0f);
            button.setSingleLine(true);
            button.setEllipsize(TextUtils.TruncateAt.END);
            button.setPadding(dp(8), 0, dp(8), 0);
            LinearLayout.LayoutParams layoutParamsLp = lp(0, dp(42), dp(3), 0, dp(3), 0);
            layoutParamsLp.weight = 1.0f;
            linearLayout4.addView(button, layoutParamsLp);
        }
        linearLayout.addView(linearLayout4, lp(WHITE, -2, 0, 0, 0, dp(8)));
        updateXBtns();
        tintAccentUi();
        this.dacChip = tv("", 12, GREY, true);
        this.dacChip.setBackground(shape(-14410210, 16));
        this.dacChip.setPadding(dp(14), dp(6), dp(14), dp(6));
        linearLayout.addView(this.dacChip, lp(-2, -2, 0, dp(4), 0, dp(8)));

        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(0);
        acts.setGravity(17);
        this.likeBtn = iconBtn("favorite_border", false, 48, 24, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (MainActivity.this.nowT != null) MainActivity.this.setRating(MainActivity.this.nowT, 1);
            }
        });
        this.dislikeBtn = iconBtn("thumb_down_border", false, 48, 22, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (MainActivity.this.nowT != null) MainActivity.this.setRating(MainActivity.this.nowT, -1);
            }
        });
        ImageView lyricsBtn = iconBtn("lyrics", false, 48, 22, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.lyricsDialog(MainActivity.this.nowT, true);
            }
        });
        ImageView reverbBtn = iconBtn("graphic_eq", false, 48, 22, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.reverbDialog();
            }
        });
        ImageView infoBtn = iconBtn("info", false, 48, 22, onClickListener);
        ImageView[] actBtns = {this.likeBtn, this.dislikeBtn, lyricsBtn, reverbBtn, infoBtn};
        for (ImageView b : actBtns) {
            acts.addView(b, lp(dp(48), dp(48), dp(6), 0, dp(6), 0));
        }
        linearLayout.addView(acts, lp(WHITE, -2, 0, dp(4), 0, dp(8)));
        updateLikeButtons();
        scrollView.addView(linearLayout);
        return scrollView;
    }

    void setBg(int i) {
        this.bgTop = i;
        if (this.rootV != null) {
            this.rootV.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{i, -16119800, -16514044}));
            getWindow().setStatusBarColor(i);
        }
    }

    int[] pickColors(Bitmap bitmap) {
        if (bitmap == null || bitmap.getWidth() <= 1) {
            return null;
        }
        Bitmap bitmapCreateScaledBitmap = Bitmap.createScaledBitmap(bitmap, 24, 24, true);
        float[] fArr = new float[3];
        double[] dArr = new double[12];
        double[] dArr2 = new double[12];
        int i = 0;
        while (true) {
            int i2 = i;
            if (i2 >= 24) {
                break;
            }
            for (int i3 = 0; i3 < 24; i3++) {
                Color.colorToHSV(bitmapCreateScaledBitmap.getPixel(i3, i2), fArr);
                if (fArr[1] >= 0.2f && fArr[2] >= 0.2f) {
                    double d = fArr[1] * fArr[2];
                    int iMin = Math.min(11, (int) (fArr[0] / 30.0f));
                    dArr[iMin] = dArr[iMin] + d;
                    dArr2[iMin] = (d * ((double) fArr[0])) + dArr2[iMin];
                }
            }
            i = i2 + 1;
        }
        int i4 = 0;
        for (int i5 = 1; i5 < 12; i5++) {
            if (dArr[i5] > dArr[i4]) {
                i4 = i5;
            }
        }
        if (dArr[i4] < 6.0d) {
            return null;
        }
        float f = (float) (dArr2[i4] / dArr[i4]);
        return new int[]{Color.HSVToColor(new float[]{f, 0.45f, 1.0f}), Color.HSVToColor(new float[]{f, 0.65f, 0.28f})};
    }

    void themeFrom(final Track track) {
        final int i = this.themeSeq + 1;
        this.themeSeq = i;
        Covers.ex.execute(new Runnable() { // from class: com.flacplay.player.MainActivity.24
            @Override // java.lang.Runnable
            public void run() {
                int[] iArrPickColorsT = null;
                try {
                    iArrPickColorsT = MainActivity.this.pickColors(Covers.load(track, 48));
                } catch (Throwable th) {
                }
                final int[] iArrPickColors = iArrPickColorsT;
                MainActivity.this.ui.post(new Runnable() { // from class: com.flacplay.player.MainActivity.24.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (i == MainActivity.this.themeSeq) {
                            MainActivity.this.applyTheme(iArrPickColors);
                        }
                    }
                });
            }
        });
    }

    void mainBtn(View button, int i) {
        if (button != null) {
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setShape(1);
            gradientDrawable.setColor(i);
            button.setBackground(gradientDrawable);
        }
    }

    /** Пилюли shuffle/repeat/timer и иконки нижней навигации в цвет обложки. */
    void tintAccentUi() {
        Button[] bs = {this.shufBtn, this.repBtn, this.timerBtn};
        for (Button b : bs) {
            if (b == null) continue;
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(22));
            g.setColor((ACC & 0x00FFFFFF) | 0x26000000);
            g.setStroke(Math.max(1, dp(1)), (ACC & 0x00FFFFFF) | 0x80000000);
            b.setBackground(g);
        }
        for (int i = 0; i < navBtns.length; i++) {
            if (navBtns[i] != null) navBtns[i].setCompoundDrawables(null, ic(NAV_IC[i], ACC, 22), null, null);
        }
    }

    void applyTheme(int[] iArr) {
        int i = iArr == null ? -2567984 : iArr[0];
        int i2 = iArr == null ? -14805998 : iArr[1];
        ACC = i;
        ACC2 = i;
        if (this.bgAnim != null) {
            this.bgAnim.cancel();
        }
        this.bgAnim = ValueAnimator.ofObject(new ArgbEvaluator(), Integer.valueOf(this.bgTop), Integer.valueOf(i2));
        this.bgAnim.setDuration(600L);
        this.bgAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.flacplay.player.MainActivity.25
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                MainActivity.this.setBg(((Integer) valueAnimator.getAnimatedValue()).intValue());
            }
        });
        this.bgAnim.start();
        ColorStateList colorStateListValueOf = ColorStateList.valueOf(i);
        if (this.nowSeek != null) {
            this.nowSeek.setProgressTintList(colorStateListValueOf);
            this.nowSeek.setThumbTintList(colorStateListValueOf);
        }
        if (this.miniProg != null) {
            this.miniProg.setProgressTintList(colorStateListValueOf);
        }
        mainBtn(this.playBtn, i);
        mainBtn(this.miniPlay, i);
        updateLikeButtons();
        tintAccentUi();
    }

    void togglePlay() {
        if (this.cur < 0) {
            if (!this.all.isEmpty()) {
                playList(this.all, 0, false);
            }
        } else {
            if (this.paused) {
                this.fade = 1.0f;
                this.focusPaused = false;
                requestFocus();
            }
            this.paused = this.paused ? false : true;
        }
    }

    View buildMini() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(shape(PANEL, 22));
        linearLayout.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        this.miniCover = new ImageView(this);
        this.miniCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.miniCover.setBackground(shape(-14015452, 10));
        round(this.miniCover, 10);
        linearLayout2.addView(this.miniCover, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(12), 0, dp(8), 0);
        this.miniTitle = tv("", 15, WHITE, true);
        this.miniTitle.setSingleLine(true);
        this.miniTitle.setEllipsize(TextUtils.TruncateAt.END);
        this.miniSub = tv("", 12, GREY, false);
        this.miniSub.setSingleLine(true);
        this.miniSub.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout3.addView(this.miniTitle);
        linearLayout3.addView(this.miniSub);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.miniPlay = iconBtn("play", true, 42, 20, new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.26
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.togglePlay();
            }
        });
        linearLayout2.addView(this.miniPlay, new LinearLayout.LayoutParams(dp(42), dp(42)));
        linearLayout.addView(linearLayout2);
        this.miniProg = new ProgressBar(this, null, R.attr.progressBarStyleHorizontal);
        this.miniProg.setProgressTintList(ColorStateList.valueOf(ACC));
        this.miniProg.setProgressBackgroundTintList(ColorStateList.valueOf(872415231));
        linearLayout.addView(this.miniProg, lp(WHITE, dp(4), 0, dp(8), 0, 0));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.27
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.showScreen(2);
            }
        });
        return linearLayout;
    }

    Button[] navBtns = new Button[6];
    static final String[] NAV_IC = {"library", "equalizer", "speed", "search", "store", "tune"};

    View buildNav() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setBackground(shape(PANEL, 26));
        String[] strArr = {I18n.t(0), "EQ", I18n.x("speed"), I18n.t(10), Tx.t("store"), I18n.t(11)};
        String[] navIc = NAV_IC;
        for (int i_ = 0; i_ < 6; i_++) { final int i = i_;
            Button button = new Button(this);
            button.setText(strArr[i]);
            button.setCompoundDrawables(null, ic(navIc[i], ACC, 22), null, null);
            navBtns[i] = button;
            button.setCompoundDrawablePadding(dp(1));
            button.setAllCaps(false);
            button.setTextColor(WHITE);
            button.setTextSize(10.0f);
            button.setSingleLine(true);
            button.setEllipsize(TextUtils.TruncateAt.END);
            button.setPadding(0, dp(6), 0, dp(2));
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setBackground(null);
            button.setStateListAnimator(null);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.28
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    switch (i) {
                        case 0: MainActivity.this.showScreen(0); break;
                        case 1: MainActivity.this.dspDialog(); break;
                        case 2: MainActivity.this.speedDialog(); break;
                        case 3: MainActivity.this.openMode(9); break;
                        case 4: Store.dialog(MainActivity.this); break;
                        default: MainActivity.this.settingsDialog(); break;
                    }
                }
            });
            pressAnim(button);
            linearLayout.addView(button, new LinearLayout.LayoutParams(0, WHITE, 1.0f));
        }
        return linearLayout;
    }

    void tick() {
        this.ui.postDelayed(new Runnable() { // from class: com.flacplay.player.MainActivity.29
            @Override // java.lang.Runnable
            public void run() {
                try {
                    boolean z = MainActivity.this.total > 0 && MainActivity.this.curSr > 0;
                    long j = z ? MainActivity.this.pos / ((long) MainActivity.this.curSr) : 0L;
                    long j2 = z ? MainActivity.this.total / ((long) MainActivity.this.curSr) : 0L;
                    if (z && !MainActivity.this.dragging) {
                        MainActivity.this.nowSeek.setMax((int) j2);
                        MainActivity.this.nowSeek.setProgress((int) j);
                    }
                    if (z) {
                        MainActivity.this.miniProg.setMax((int) j2);
                        MainActivity.this.miniProg.setProgress((int) j);
                    }
                    MainActivity.this.nowTimeL.setText(MainActivity.this.fmt(j));
                    MainActivity.this.nowTimeR.setText(MainActivity.this.fmt(j2));
                    MainActivity.this.updatePlayIcons(!(MainActivity.this.paused || MainActivity.this.cur < 0));
                    MainActivity.this.updateTimer();
                    MainActivity.this.dacChip.setText(MainActivity.this.dacLine);
                    MainActivity.this.dacChip.setVisibility(MainActivity.this.dacLine.length() == 0 ? 8 : 0);
                } catch (Throwable th) {
                }
                MainActivity.this.ui.postDelayed(this, 300L);
            }
        }, 300L);
    }

    void showNow(final Track track) {
        try { Mp3Warn.update(this, track, nowSub); } catch (Throwable e) {}
        this.nowT = track;
        String str = track.artist + " - " + track.album;
        this.nowTitle.setText(track.title);
        this.nowSub.setText(str);
        this.miniTitle.setText(track.title);
        this.miniSub.setText(str);
        Covers.async(track, 960, this.nowCover);
        Covers.async(track, 160, this.miniCover);
        updateLikeButtons();
        themeFrom(track);
        PlayerService.cover = null;
        Covers.ex.execute(new Runnable() { // from class: com.flacplay.player.MainActivity.30
            @Override // java.lang.Runnable
            public void run() {
                Bitmap bitmapLoad = null;
                try {
                    bitmapLoad = Covers.loadSquare(track, 640);
                } catch (Throwable th) {
                }
                PlayerService.cover = bitmapLoad;
                MainActivity.this.ui.post(new Runnable() { // from class: com.flacplay.player.MainActivity.30.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (MainActivity.this.nowT == track) {
                            MainActivity.this.notifyState();
                        }
                    }
                });
            }
        });
        notifyState();
    }

    String label(Track track) {
        String strT = I18n.t(14);
        switch (this.mode) {
            case 1:
                File parentFile = new File(track.path).getParentFile();
                return parentFile != null ? parentFile.getName() : strT;
            case 2:
                return track.album;
            case 3:
                return track.artist;
            case 4:
                return track.albumArtist.length() > 0 ? track.albumArtist : track.artist;
            case 5:
                return track.genre.length() != 0 ? track.genre : strT;
            case 6:
                return track.year > 0 ? String.valueOf(track.year) : strT;
            case 7:
                return track.composer.length() != 0 ? track.composer : strT;
            default:
                return "";
        }
    }

    void sortTracks(List<Track> list, final int i) {
        Collections.sort(list, new Comparator<Track>() { // from class: com.flacplay.player.MainActivity.31
            @Override // java.util.Comparator
            public int compare(Track track, Track track2) {
                if (i == 0) {
                    return track.title.compareToIgnoreCase(track2.title);
                }
                int iCompareToIgnoreCase = i == 2 ? track.album.compareToIgnoreCase(track2.album) : 0;
                if (iCompareToIgnoreCase == 0) {
                    iCompareToIgnoreCase = track.disc - track2.disc;
                }
                if (iCompareToIgnoreCase == 0) {
                    iCompareToIgnoreCase = track.no - track2.no;
                }
                return iCompareToIgnoreCase == 0 ? track.title.compareToIgnoreCase(track2.title) : iCompareToIgnoreCase;
            }
        });
    }

    void addTracks(List<Track> list, boolean z, boolean z2) {
        for (Track track : list) {
            Row row = new Row();
            row.title = ((!z2 || track.no <= 0) ? "" : track.no + ". ") + track.title;
            row.sub = track.artist + (z ? " - " + track.album : "");
            row.extra = (track.dur > 0 ? fmt(track.dur / 1000) + " | " : "") + ext(track.path);
            row.cover = track;
            row.track = track;
            this.rows.add(row);
            this.curTracks.add(track);
        }
    }

    String tabName(int m) {
        if (m == 9) return I18n.t(10);
        String[] extraKeys = {"queue", "liked", "disliked", "mostplayed", "longest", "recent", "short"};
        if (m >= 10 && m <= 16) return I18n.x(extraKeys[m - 10]);
        return I18n.t(m + 1);
    }

    void setRating(Track t, int r) {
        if (t == null) return;
        t.rating = (t.rating == r) ? 0 : r;
        try { Library.saveRatings(this, this.all); } catch (Throwable e) {}
        updateLikeButtons();
        if (this.screen == 1) refreshListPreservingPosition();
    }

    void refreshListPreservingPosition() {
        final boolean wasGrid = this.grid;
        final AdapterView<?> oldView = wasGrid ? this.gv : this.lv;
        final int first = oldView.getFirstVisiblePosition();
        final View child = oldView.getChildAt(0);
        final int top = child == null ? 0 : child.getTop();
        final int rowPosition = wasGrid
                ? first
                : first - this.lv.getHeaderViewsCount();

        refreshList();

        final int targetPosition = this.grid
                ? rowPosition
                : rowPosition + this.lv.getHeaderViewsCount();

        if (this.grid) {
            this.gv.post(new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.gv.setSelectionFromTop(
                            Math.max(0, targetPosition), top);
                }
            });
        } else {
            this.lv.post(new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.lv.setSelectionFromTop(
                            Math.max(0, targetPosition), top);
                }
            });
        }
    }

    void refreshList() {
        String str;
        if (this.listTitle != null) {
            this.rows.clear();
            this.curTracks = new ArrayList();
            this.grid = false;
            String strT = tabName(this.mode);
            String str2 = "";
            Track track = null;
            final String strT2 = I18n.t(14);
            String str3 = " " + I18n.t(15);
            if (this.mode == 9) {
                ArrayList arrayList = new ArrayList();
                if (this.query.length() > 0) {
                    for (Track track2 : this.all) {
                        if (track2.title.toLowerCase().contains(this.query) || track2.artist.toLowerCase().contains(this.query) || track2.album.toLowerCase().contains(this.query)) {
                            arrayList.add(track2);
                        }
                    }
                }
                sortTracks(arrayList, 0);
                addTracks(arrayList, true, false);
                str2 = arrayList.size() + str3;
            } else if (this.mode == 0) {
                ArrayList arrayList2 = new ArrayList(this.all);
                sortTracks(arrayList2, 0);
                addTracks(arrayList2, true, false);
                str2 = arrayList2.size() + str3;
            } else if (this.mode == 8) {
                if (this.group == null) {
                    Row row = new Row();
                    row.title = "+ " + I18n.t(13);
                    row.isNew = true;
                    this.rows.add(row);
                    for (String str4 : this.playlists.keySet()) {
                        Row row2 = new Row();
                        row2.title = str4;
                        row2.key = str4;
                        List<String> list = this.playlists.get(str4);
                        row2.sub = list.size() + str3;
                        row2.cover = list.isEmpty() ? null : this.byPath.get(list.get(0));
                        this.rows.add(row2);
                    }
                } else {
                    strT = this.group;
                    ArrayList arrayList3 = new ArrayList();
                    List<String> list2 = this.playlists.get(this.group);
                    if (list2 != null) {
                        Iterator<String> it = list2.iterator();
                        while (it.hasNext()) {
                            Track track3 = this.byPath.get(it.next());
                            if (track3 != null) {
                                arrayList3.add(track3);
                            }
                        }
                    }
                    addTracks(arrayList3, true, false);
                    Track track4 = !arrayList3.isEmpty() ? (Track) arrayList3.get(0) : null;
                    str2 = arrayList3.size() + str3;
                    track = track4;
                }
            } else if (this.mode == 10) {
                ArrayList<Track> qlist = new ArrayList<Track>(this.queue);
                addTracks(qlist, true, false);
                str2 = qlist.size() + str3;
            } else if (this.mode == 11 || this.mode == 12) {
                int wantRating = this.mode == 11 ? 1 : -1;
                ArrayList<Track> flist = new ArrayList<Track>();
                for (Track tr : this.all) if (tr.rating == wantRating) flist.add(tr);
                sortTracks(flist, 0);
                addTracks(flist, true, false);
                str2 = flist.size() + str3;
            } else if (this.mode == 13) {
                ArrayList<Track> plist = new ArrayList<Track>(this.all);
                Collections.sort(plist, new Comparator<Track>() {
                    @Override public int compare(Track a, Track b) {
                        return Long.compare(Plays.total(MainActivity.this, b.path), Plays.total(MainActivity.this, a.path));
                    }
                });
                addTracks(plist, true, false);
                for (Row r : this.rows) {
                    if (r.track != null) {
                        long tot = Plays.total(this, r.track.path);
                        long mon = Plays.month(this, r.track.path);
                        r.extra = tot + "x " + Tx.t("plays_total") + ", " + mon + "x " + I18n.x("thismonth");
                    }
                }
                str2 = plist.size() + str3;
            } else if (this.mode == 14) {
                ArrayList<Track> llist = new ArrayList<Track>(this.all);
                Collections.sort(llist, new Comparator<Track>() {
                    @Override public int compare(Track a, Track b) { return Long.compare(b.dur, a.dur); }
                });
                addTracks(llist, true, false);
                str2 = llist.size() + str3;
            } else if (this.mode == 15) {
                ArrayList<Track> rlist = new ArrayList<Track>(this.all);
                Collections.sort(rlist, new Comparator<Track>() {
                    @Override public int compare(Track a, Track b) { return Long.compare(b.mtime, a.mtime); }
                });
                addTracks(rlist, true, false);
                str2 = rlist.size() + str3;
            } else if (this.mode == 16) {
                // «Короткие»: треки короче SHORT_MS (длительность неизвестна — не считаем), самые короткие сверху
                ArrayList<Track> slist = new ArrayList<Track>();
                for (Track tr : this.all) if (tr.dur > 0 && tr.dur < SHORT_MS) slist.add(tr);
                Collections.sort(slist, new Comparator<Track>() {
                    @Override public int compare(Track a, Track b) { return Long.compare(a.dur, b.dur); }
                });
                addTracks(slist, true, false);
                str2 = slist.size() + str3;
            } else {
                HashMap map = new HashMap();
                final HashMap map2 = new HashMap();
                for (Track track5 : this.all) {
                    String strLabel = label(track5);
                    String strKey = this.mode == 2 ? Covers.key(track5) : strLabel;
                    List arrayList4 = (List) map.get(strKey);
                    if (arrayList4 == null) {
                        arrayList4 = new ArrayList();
                        map.put(strKey, arrayList4);
                        map2.put(strKey, strLabel);
                    }
                    arrayList4.add(track5);
                }
                if (this.group == null) {
                    ArrayList<String> arrayList5 = new ArrayList(map.keySet());
                    final int i = this.mode;
                    Collections.sort(arrayList5, new Comparator<String>() { // from class: com.flacplay.player.MainActivity.32
                        @Override // java.util.Comparator
                        public int compare(String str5, String str6) {
                            String str7 = (String) map2.get(str5);
                            String str8 = (String) map2.get(str6);
                            boolean zEquals = str7.equals(strT2);
                            if (zEquals == str8.equals(strT2)) {
                                int iCompareToIgnoreCase = str7.compareToIgnoreCase(str8);
                                return i == 6 ? -iCompareToIgnoreCase : iCompareToIgnoreCase;
                            }
                            if (zEquals) {
                                return 1;
                            }
                            return MainActivity.WHITE;
                        }
                    });
                    for (String str5 : arrayList5) {
                        List list3 = (List) map.get(str5);
                        Row row3 = new Row();
                        row3.title = (String) map2.get(str5);
                        row3.key = str5;
                        row3.cover = (Track) list3.get(0);
                        Track track6 = (Track) list3.get(0);
                        String str6 = track6.albumArtist.length() > 0 ? track6.albumArtist : track6.artist;
                        if (this.mode != 2) {
                            str6 = list3.size() + str3;
                        }
                        row3.sub = str6;
                        this.rows.add(row3);
                    }
                    this.grid = this.mode == 2;
                    str2 = arrayList5.size() + "";
                } else {
                    List<Track> list4 = (List) map.get(this.group);
                    List<Track> arrayList6 = list4 == null ? new ArrayList() : list4;
                    sortTracks(arrayList6, this.mode == 2 ? 1 : 2);
                    addTracks(arrayList6, this.mode != 2, this.mode == 2);
                    if (arrayList6.isEmpty()) {
                        str = "";
                    } else {
                        Track track7 = arrayList6.get(0);
                        str = (this.mode == 2 ? track7.artist + " | " : "") + arrayList6.size() + str3 + ((this.mode != 2 || track7.year <= 0) ? "" : " | " + track7.year);
                        track = track7;
                    }
                    str2 = str;
                    strT = map2.get(this.group) != null ? (String) map2.get(this.group) : this.groupTitle;
                }
            }
            this.listTitle.setText(strT);
            this.listSub.setText(str2);
            this.headCover.setVisibility(track != null ? 0 : 8);
            if (track != null) {
                Covers.async(track, 360, this.headCover);
            }
            this.backPill.setText(withIcon("arrow_up", this.group != null ? tabName(this.mode) : I18n.t(0), 16));
            boolean plRoot = this.mode == 8 && this.group == null;
            boolean plIn = this.mode == 8 && this.group != null;
            boolean noPlay = plRoot || this.curTracks.isEmpty();
            this.actShuffle.setVisibility(noPlay ? 8 : 0);
            this.actPlay.setVisibility(noPlay ? 8 : 0);
            this.actExport.setVisibility(plIn ? 0 : 8);
            this.actImport.setVisibility(plRoot ? 0 : 8);
            this.actExportAll.setVisibility(plRoot && !this.playlists.isEmpty() ? 0 : 8);
            this.actionRow.setVisibility(plRoot || !this.curTracks.isEmpty() ? 0 : 8);
            this.searchEt.setVisibility(this.mode == 9 ? 0 : 8);
            if (this.selectionMode) this.grid = false;
            this.lv.setVisibility(this.grid ? 8 : 0);
            this.gv.setVisibility(this.grid ? 0 : 8);
            this.adapter.notifyDataSetChanged();
            updateSelectionUI();
            this.lv.setSelection(0);
            this.gv.setSelection(0);
            if (this.mode != 9) {
                View view = this.grid ? this.gv : this.lv;
                view.animate().cancel();
                view.setAlpha(0.0f);
                view.setTranslationY(dp(14));
                view.animate().alpha(1.0f).translationY(0.0f).setDuration(220L).start();
            }
        }
    }

    void playList(List<Track> list, int i, boolean z) {
        if (!list.isEmpty()) {
            this.pendSeekMs = -1; // пользователь сам запустил воспроизведение — старую позицию не применяем
            this.pendSeekPath = null;
            if (i < 0 || i >= list.size()) {
                i = 0;
            }
            this.base = new ArrayList(list);
            int i2 = (z && this.shufMode == 0) ? 1 : this.shufMode;
            setQueue(i2 == 0 ? new ArrayList<>(this.base) : shuffled(this.base, z ? null : list.get(i), i2));
            if (i2 != 0) {
                i = 0;
            }
            start(i);
        }
    }

    void setQueue(List<Track> list) {
        CopyOnWriteArrayList<File> newFiles = new CopyOnWriteArrayList<File>();
        CopyOnWriteArrayList<Track> newQueue = new CopyOnWriteArrayList<Track>();
        for (Track t : new ArrayList<Track>(list)) {
            newQueue.add(t);
            newFiles.add(new File(t.path));
        }
        // сначала files, потом queue: поток воспроизведения всегда видит согласованную пару
        this.files = newFiles;
        this.queue = newQueue;
    }

    void spread(List<Track> list) {
        int i = 1;
        while (true) {
            int i2 = i;
            if (i2 < list.size()) {
                if (list.get(i2).artist.equals(list.get(i2 + WHITE).artist)) {
                    int i3 = i2 + 1;
                    while (true) {
                        int i4 = i3;
                        if (i4 >= list.size()) {
                            break;
                        }
                        if (!list.get(i4).artist.equals(list.get(i2 + WHITE).artist)) {
                            Collections.swap(list, i2, i4);
                            break;
                        }
                        i3 = i4 + 1;
                    }
                }
                i = i2 + 1;
            } else {
                return;
            }
        }
    }

    List<Track> shuffled(List<Track> list, Track track, int i) {
        String str;
        String strKey;
        String strKey2;
        Random random = new Random();
        List<Track> arrayList = new ArrayList<>();
        if (i == 5) {
            if (track != null) {
                arrayList.add(track);
            }
            while (arrayList.size() < 300 && !list.isEmpty()) {
                arrayList.add(list.get(random.nextInt(list.size())));
            }
            return arrayList;
        }
        if (i == 1 || i == 2) {
            arrayList.addAll(list);
            Collections.shuffle(arrayList, random);
            if (track != null) {
                arrayList.remove(track);
                arrayList.add(0, track);
            }
            if (i == 2) {
                spread(arrayList);
            }
            return arrayList;
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Track track2 : list) {
            if (i == 3) {
                strKey2 = Covers.key(track2);
            } else {
                strKey2 = i == 4 ? track2.artist : track2.genre;
            }
            List arrayList2 = (List) linkedHashMap.get(strKey2);
            if (arrayList2 == null) {
                arrayList2 = new ArrayList();
                linkedHashMap.put(strKey2, arrayList2);
            }
            arrayList2.add(track2);
        }
        ArrayList<String> arrayList3 = new ArrayList(linkedHashMap.keySet());
        Collections.shuffle(arrayList3, random);
        if (track == null) {
            str = null;
        } else {
            if (i == 3) {
                strKey = Covers.key(track);
            } else {
                strKey = i == 4 ? track.artist : track.genre;
            }
            arrayList3.remove(strKey);
            arrayList3.add(0, strKey);
            str = strKey;
        }
        for (String str2 : arrayList3) {
            List<Track> list2 = (List) linkedHashMap.get(str2);
            if (i == 3) {
                sortTracks(list2, 1);
            } else {
                Collections.shuffle(list2, random);
            }
            if (track != null && str2.equals(str)) {
                if (i == 3) {
                    int iIndexOf = list2.indexOf(track);
                    List<Track> arrayList4 = new ArrayList<>(list2.subList(iIndexOf, list2.size()));
                    arrayList4.addAll(list2.subList(0, iIndexOf));
                    list2 = arrayList4;
                } else {
                    list2.remove(track);
                    list2.add(0, track);
                }
            }
            arrayList.addAll(list2);
        }
        return arrayList;
    }

    void applyShuffle() {
        getSharedPreferences("ui", 0).edit().putInt("shuf", this.shufMode).putInt("rep", this.repeat).apply();
        updateXBtns();
        if (!this.base.isEmpty() && this.cur >= 0 && this.cur < this.queue.size()) {
            Track track = this.queue.get(this.cur);
            List<Track> arrayList = this.shufMode == 0 ? new ArrayList<>(this.base) : shuffled(this.base, track, this.shufMode);
            int iIndexOf = arrayList.indexOf(track);
            if (iIndexOf < 0) {
                iIndexOf = 0;
            }
            setQueue(arrayList);
            this.cur = iIndexOf;
            this.reorderTo = iIndexOf;
        }
    }

    void next() {
        int i = this.cur + 1;
        if (i >= this.files.size()) {
            if (this.repeat != 0 && !this.files.isEmpty()) {
                i = 0;
            } else {
                return;
            }
        }
        start(i);
    }

    void prev() {
        if (this.cur < 0 || this.pos <= 3 * ((long) this.curSr)) {
            int size = this.cur + WHITE;
            if (size < 0) {
                if (this.repeat == 0 || this.files.isEmpty()) {
                    if (this.cur >= 0) {
                        this.seekReq = 0L;
                        this.pos = 0L;
                        return;
                    }
                    return;
                }
                size = this.files.size() + WHITE;
            }
            start(size);
            return;
        }
        this.seekReq = 0L;
        this.pos = 0L;
    }

    void mediaCmd(final int i) {
        this.ui.post(new Runnable() { // from class: com.flacplay.player.MainActivity.33
            @Override // java.lang.Runnable
            public void run() {
                if (i != 0) {
                    if (i != 1) {
                        if (i != 2) {
                            if (i != 3) {
                                if (i == 4) {
                                    if (MainActivity.this.paused || MainActivity.this.cur < 0) {
                                        MainActivity.this.togglePlay();
                                        return;
                                    }
                                    return;
                                }
                                if (i != 5 || MainActivity.this.paused) {
                                    return;
                                }
                                MainActivity.this.togglePlay();
                                return;
                            }
                            MainActivity.this.paused = true;
                            return;
                        }
                        MainActivity.this.next();
                        return;
                    }
                    MainActivity.this.togglePlay();
                    return;
                }
                MainActivity.this.prev();
            }
        });
    }

    void notifyState() {
        if (this.nowT != null) {
            PlayerService.title = this.nowT.title;
            PlayerService.sub = this.nowT.artist + " - " + this.nowT.album;
            PlayerService.playing = !this.paused && this.cur >= 0;
            PlayerService.dur = (this.total <= 0 || this.curSr <= 0) ? 0L : (this.total * 1000) / ((long) this.curSr);
            PlayerService.position = this.curSr > 0 ? (this.pos * 1000) / ((long) this.curSr) : 0L;
            PlayerService.spd = this.speed;
            PlayerService playerService = PlayerService.inst;
            if (playerService == null) {
                try {
                    startForegroundService(new Intent(this, (Class<?>) PlayerService.class));
                } catch (Throwable th) {
                }
            } else {
                playerService.post();
            }
        }
    }

    void updateTimer() {
        String str;
        if (this.sleepAt > 0) {
            long jElapsedRealtime = this.sleepAt - SystemClock.elapsedRealtime();
            if (jElapsedRealtime <= 0) {
                this.sleepAt = 0L;
                this.paused = true;
            } else if (jElapsedRealtime < 10000) {
                this.fade = jElapsedRealtime / 10000.0f;
            }
        }
        if (this.timerBtn != null) {
            if (this.sleepAt > 0) {
                str = fmt(Math.max(0L, (this.sleepAt - SystemClock.elapsedRealtime()) / 1000));
            } else {
                str = this.sleepEnd ? I18n.x("end_track") : I18n.x("off");
            }
            if (!str.equals(this.lastTimerStr)) {
                this.lastTimerStr = str;
                this.timerBtn.setText(withIcon("timer", str, 16));
            }
        }
        boolean z = !this.paused && this.cur >= 0;
        int i = this.saveTick + 1;
        this.saveTick = i;
        if (i % 33 == 0 || z != this.lastNotif) {
            saveState();
        }
        if (z != this.lastNotif) {
            this.lastNotif = z;
            notifyState();
        } else if (this.total != this.lastTotalN) {
            this.lastTotalN = this.total;
            notifyState();
        }
    }

    String shufName(int i) {
        return I18n.x(new String[]{"off", "sh_rand", "sh_smart", "sh_album", "sh_artist", "sh_true", "sh_genre"}[i]);
    }

    String repName(int i) {
        return I18n.x(i == 0 ? "off" : i == 1 ? "rep_all" : "rep_one");
    }

    void updateXBtns() {
        if (this.shufBtn != null) {
            this.shufBtn.setText(withIcon("shuffle", shufName(this.shufMode), 16));
            this.repBtn.setText(withIcon(this.repeat == 2 ? "repeat_one" : "repeat", repName(this.repeat), 16));
        }
    }

    void shuffleDialog() {
        String[] strArr = new String[7];
        for (int i = 0; i < 7; i++) {
            strArr[i] = shufName(i);
        }
        new Dlg.Builder(this).setTitle(I18n.x("shuffle")).setSingleChoiceItems(strArr, this.shufMode, new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.34
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.shufMode = i2;
                MainActivity.this.applyShuffle();
                dialogInterface.dismiss();
            }
        }).show();
    }

    void repeatDialog() {
        new Dlg.Builder(this).setTitle(I18n.x("repeat")).setSingleChoiceItems(new String[]{repName(0), repName(1), repName(2)}, this.repeat, new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.35
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.repeat = i;
                MainActivity.this.applyShuffle();
                dialogInterface.dismiss();
            }
        }).show();
    }

    void setSleep(float f) {
        this.sleepEnd = false;
        this.fade = 1.0f;
        this.sleepAt = SystemClock.elapsedRealtime() + ((long) (60000.0f * f));
    }

    void customTimer() {
        final EditText editText = new EditText(this);
        editText.setInputType(8194);
        editText.setSingleLine(true);
        editText.setHint(I18n.x("min"));
        new Dlg.Builder(this).setTitle(I18n.x("timer")).setView(editText).setPositiveButton(Tx.t("ok"), new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.36
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                try {
                    float f = Float.parseFloat(editText.getText().toString().trim().replace(',', '.'));
                    if (f > 0.0f) {
                        MainActivity.this.setSleep(f);
                    }
                } catch (Exception e) {
                }
                MainActivity.this.updateTimer();
            }
        }).setNegativeButton(I18n.x("cancel"), (DialogInterface.OnClickListener) null).show();
    }

    void timerDialog() {
        final int[] iArr = {5, 10, 15, 30, 45, 60, 90};
        String[] strArr = new String[iArr.length + 3];
        for (int i = 0; i < iArr.length; i++) {
            strArr[i] = iArr[i] + " " + I18n.x("min");
        }
        strArr[iArr.length] = I18n.x("end_track");
        strArr[iArr.length + 1] = I18n.x("custom");
        strArr[iArr.length + 2] = I18n.x("cancel_timer");
        new Dlg.Builder(this).setTitle(I18n.x("timer")).setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.37
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                if (i2 < iArr.length) {
                    MainActivity.this.setSleep(iArr[i2]);
                } else if (i2 == iArr.length) {
                    MainActivity.this.sleepAt = 0L;
                    MainActivity.this.sleepEnd = true;
                    MainActivity.this.fade = 1.0f;
                } else if (i2 != iArr.length + 1) {
                    MainActivity.this.sleepAt = 0L;
                    MainActivity.this.sleepEnd = false;
                    MainActivity.this.fade = 1.0f;
                } else {
                    MainActivity.this.customTimer();
                    return;
                }
                MainActivity.this.updateTimer();
            }
        }).show();
    }

    void requestFocus() {
        try {
            if (this.focusReq == null) {
                this.focusReq = new AudioFocusRequest.Builder(1).setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(2).build()).setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() { // from class: com.flacplay.player.MainActivity.38
                    @Override // android.media.AudioManager.OnAudioFocusChangeListener
                    public void onAudioFocusChange(int i) {
                        if (i == MainActivity.WHITE) {
                            MainActivity.this.focusPaused = false;
                            if (!MainActivity.this.paused) {
                                MainActivity.this.paused = true;
                                MainActivity.this.notifyState();
                                return;
                            }
                            return;
                        }
                        if (i == -2) {
                            if (!MainActivity.this.paused) {
                                MainActivity.this.paused = true;
                                MainActivity.this.focusPaused = true;
                                MainActivity.this.notifyState();
                                return;
                            }
                            return;
                        }
                        if (i != -3) {
                            if (i == 1) {
                                MainActivity.this.fade = 1.0f;
                                if (MainActivity.this.focusPaused) {
                                    MainActivity.this.focusPaused = false;
                                    MainActivity.this.paused = false;
                                    MainActivity.this.notifyState();
                                    return;
                                }
                                return;
                            }
                            return;
                        }
                        MainActivity.this.fade = 0.25f;
                    }
                }, this.ui).build();
            }
            this.am.requestAudioFocus(this.focusReq);
        } catch (Throwable th) {
        }
    }

    void seekToMs(final long j) {
        this.ui.post(new Runnable() { // from class: com.flacplay.player.MainActivity.39
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.cur >= 0 && MainActivity.this.curSr > 0) {
                    MainActivity.this.seekReq = (j * ((long) MainActivity.this.curSr)) / 1000;
                    MainActivity.this.pos = MainActivity.this.seekReq;
                    MainActivity.this.notifyState();
                }
            }
        });
    }

    void enqueue(Track track, boolean z) {
        if (this.queue.isEmpty() || this.cur < 0 || this.cur >= this.queue.size()) {
            ArrayList arrayList = new ArrayList();
            arrayList.add(track);
            playList(arrayList, 0, false);
        } else {
            int iMin = z ? Math.min(this.cur + 1, this.queue.size()) : this.queue.size();
            this.queue.add(iMin, track);
            this.files.add(iMin, new File(track.path));
            Toast.makeText(this, Tx.t("ok"), 0).show();
        }
    }

    void saveState() {
        try {
            if (!this.queue.isEmpty() && this.cur >= 0 && this.cur < this.queue.size()) {
                JSONObject jSONObject = new JSONObject();
                JSONArray jSONArray = new JSONArray();
                Iterator<Track> it = this.queue.iterator();
                while (it.hasNext()) {
                    jSONArray.put(it.next().path);
                }
                jSONObject.put("q", jSONArray);
                jSONObject.put("i", this.cur);
                jSONObject.put("p", this.curSr > 0 ? (this.pos * 1000) / ((long) this.curSr) : 0L);
                Library.writeAtomic(new File(getFilesDir(), "state.json"), jSONObject.toString().getBytes("UTF-8"));
            }
        } catch (Throwable th) {
            Log.w("Bitwise", "saveState failed", th);
        }
    }

    void restoreState() {
        int i;
        if (this.cur < 0 && !this.externalOpen) {
            try {
                File file = new File(getFilesDir(), "state.json");
                if (file.exists()) {
                    byte[] bArr = new byte[(int) file.length()];
                    FileInputStream fileInputStream = new FileInputStream(file);
                    int i2 = 0;
                    while (i2 < bArr.length && (i = fileInputStream.read(bArr, i2, bArr.length - i2)) >= 0) {
                        i2 += i;
                    }
                    fileInputStream.close();
                    JSONObject jSONObject = new JSONObject(new String(bArr, "UTF-8"));
                    JSONArray jSONArray = jSONObject.getJSONArray("q");
                    int iOptInt = jSONObject.optInt("i", 0);
                    ArrayList arrayList = new ArrayList();
                    int size = 0;
                    for (int i3 = 0; i3 < jSONArray.length(); i3++) {
                        Track track = this.byPath.get(jSONArray.getString(i3));
                        if (i3 == iOptInt) {
                            size = arrayList.size();
                        }
                        if (track != null) {
                            arrayList.add(track);
                        }
                    }
                    if (!arrayList.isEmpty()) {
                        int i4 = size < arrayList.size() ? size : 0;
                        this.base = new ArrayList(arrayList);
                        setQueue(arrayList);
                        this.pendSeekMs = jSONObject.optLong("p", 0L);
                        this.pendSeekPath = ((Track) arrayList.get(i4)).path;
                        this.pendPause = !resumePlay;
                        resumePlay = false;
                        showNow((Track) arrayList.get(i4));
                        start(i4);
                    }
                }
            } catch (Throwable th) {
            }
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        saveState();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        try {
            unregisterReceiver(this.noisyRx);
        } catch (Throwable th) {
        }
        saveState();
        if (this.cur < 0 || this.paused) {
            // Ничего не играет — полностью выключаемся, без «зомби» Activity
            this.gen++;
            this.ui.removeCallbacksAndMessages(null);
            if (inst == this) inst = null;
            PlayerService s = PlayerService.inst;
            if (s != null) s.stopSelfClean();
        }
        // Если музыка играет, движок продолжает работать (кнопки уведомления живут);
        // следующий экземпляр Activity аккуратно подхватит позицию (см. onCreate).
        super.onDestroy();
    }

    void trackMenu(final Track track) {
        if (track == null) return;
        List<String> inList = this.mode == 8 && this.group != null ? this.playlists.get(this.group) : null;
        boolean inPlaylist = inList != null && inList.contains(track.path);
        final ArrayList<Integer> ids = new ArrayList<Integer>();
        ArrayList<String> labels = new ArrayList<String>();
        labels.add(I18n.x("play_next")); ids.add(0);
        labels.add(I18n.x("add_queue")); ids.add(1);
        labels.add("+ " + I18n.t(9)); ids.add(2);
        if (inPlaylist) { labels.add(Tx.t("remove_from_pl")); ids.add(4); }
        labels.add(track.rating == 1 ? Tx.t("unlike") : Tx.t("like")); ids.add(5);
        labels.add(track.rating == -1 ? Tx.t("undislike") : Tx.t("dislike")); ids.add(6);
        labels.add(Tx.t("lyrics")); ids.add(7);
        labels.add(I18n.x("tags")); ids.add(3);
        labels.add(Tx.t("te_edit")); ids.add(8);
        new Dlg.Builder(this).setTitle(track.title).setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                int action = ids.get(i);
                switch (action) {
                    case 0: MainActivity.this.enqueue(track, true); break;
                    case 1: MainActivity.this.enqueue(track, false); break;
                    case 2: MainActivity.this.addToPlaylist(track); break;
                    case 3: MainActivity.this.tagsDialog(track); break;
                    case 4: {
                        ArrayList<Track> one = new ArrayList<Track>();
                        one.add(track);
                        MainActivity.this.removeFromCurrentPlaylist(one);
                        break;
                    }
                    case 5: MainActivity.this.setRating(track, 1); break;
                    case 6: MainActivity.this.setRating(track, -1); break;
                    case 7: MainActivity.this.lyricsDialog(track, track == MainActivity.this.nowT); break;
                    case 8: TagUi.edit(MainActivity.this, track); break;
                }
            }
        }).show();
    }

    /** Убирает треки из открытого плейлиста (сам файл трека не трогается). */
    void removeFromCurrentPlaylist(List<Track> chosen) {
        if (this.mode != 8 || this.group == null || chosen == null) return;
        List<String> list = this.playlists.get(this.group);
        if (list == null) return;
        int n = 0;
        for (Track t : chosen) {
            while (list.remove(t.path)) n++;
        }
        savePlaylists();
        if (this.selectionMode) {
            exitSelection();
        } else if (this.screen == 1) {
            refreshListPreservingPosition();
        }
        Toast.makeText(this, n + " " + Tx.t("removed_n"), 0).show();
    }

    void openGroupFor(Track track, int i) {
        this.mode = i;
        String strKey = i == 2 ? Covers.key(track) : label(track);
        this.group = strKey;
        if (i == 2) {
            strKey = track.album;
        }
        this.groupTitle = strKey;
        this.query = "";
        this.noSearchEvt = true;
        this.searchEt.setText("");
        this.noSearchEvt = false;
        showScreen(1);
        refreshList();
    }

    void tagsDialog(final Track track) {
        if (track != null) {
            ScrollView scrollView = new ScrollView(this);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(dp(22), dp(8), dp(22), dp(8));
            scrollView.addView(linearLayout);
            final AlertDialog[] alertDialogArr = new AlertDialog[1];
            linearLayout.addView(tv(I18n.x("tap"), 12, GREY, false));
            File parentFile = new File(track.path).getParentFile();
            String[][] strArr = new String[12][];
            strArr[0] = new String[]{"title", track.title, null};
            strArr[1] = new String[]{"artist", track.artist, "3"};
            strArr[2] = new String[]{"albumartist", track.albumArtist, "4"};
            strArr[3] = new String[]{"album", track.album, "2"};
            strArr[4] = new String[]{"genre", track.genre, "5"};
            String[] strArr2 = new String[3];
            strArr2[0] = "year";
            strArr2[1] = track.year > 0 ? String.valueOf(track.year) : "";
            strArr2[2] = "6";
            strArr[5] = strArr2;
            strArr[6] = new String[]{"composer", track.composer, "7"};
            String[] strArr3 = new String[3];
            strArr3[0] = "trackno";
            strArr3[1] = track.no > 0 ? String.valueOf(track.no) : "";
            strArr3[2] = null;
            strArr[7] = strArr3;
            String[] strArr4 = new String[3];
            strArr4[0] = "length";
            strArr4[1] = track.dur > 0 ? fmt(track.dur / 1000) : "";
            strArr4[2] = null;
            strArr[8] = strArr4;
            strArr[9] = new String[]{"format", ext(track.path) + " | " + String.format(Locale.US, "%.1f MB", Double.valueOf(track.size / 1048576.0d)), null};
            String[] strArr5 = new String[3];
            strArr5[0] = "folder";
            strArr5[1] = parentFile == null ? "" : parentFile.getName();
            strArr5[2] = "1";
            strArr[10] = strArr5;
            strArr[11] = new String[]{"file", new File(track.path).getName(), null};
            for (String[] strArr6 : strArr) {
                if (strArr6[1].length() != 0) {
                    linearLayout.addView(tv(I18n.x(strArr6[0]), 12, GREY, false), lp(WHITE, -2, 0, dp(12), 0, 0));
                    TextView textViewTv = tv(strArr6[1], 17, WHITE, true);
                    if (strArr6[2] != null) {
                        textViewTv.setTextColor(-4610305);
                        textViewTv.setPaintFlags(textViewTv.getPaintFlags() | 8);
                        final int i = Integer.parseInt(strArr6[2]);
                        textViewTv.setOnClickListener(new View.OnClickListener() { // from class: com.flacplay.player.MainActivity.41
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                alertDialogArr[0].dismiss();
                                MainActivity.this.openGroupFor(track, i);
                            }
                        });
                    }
                    linearLayout.addView(textViewTv);
                }
            }
            alertDialogArr[0] = new Dlg.Builder(this).setTitle(I18n.x("tags")).setView(scrollView).setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).create();
            alertDialogArr[0].show();
        }
    }


    ArrayList<Track> getGroupTracks(String key) {
        ArrayList<Track> result = new ArrayList<Track>();
        if (key == null || this.mode < 1 || this.mode > 7) return result;

        for (Track track : this.all) {
            String trackKey = this.mode == 2 ? Covers.key(track) : label(track);
            if (key.equals(trackKey)) result.add(track);
        }
        return result;
    }

    int groupSelectionState(String key) {
        ArrayList<Track> tracks = getGroupTracks(key);
        if (tracks.isEmpty()) return 0;

        int count = 0;
        for (Track track : tracks) {
            if (this.selectedPaths.contains(track.path)) count++;
        }

        if (count == 0) return 0;
        return count == tracks.size() ? 2 : 1;
    }

    String groupSelectionMarker(String key) {
        int state = groupSelectionState(key);
        return state == 2 ? "● " : state == 1 ? "◐ " : "○ ";
    }

    void toggleGroupSelection(String key) {
        ArrayList<Track> tracks = getGroupTracks(key);
        if (tracks.isEmpty()) return;

        if (!this.selectionMode) {
            this.selectionMode = true;
            this.selectedPaths.clear();
        }

        boolean allSelected = true;
        for (Track track : tracks) {
            if (!this.selectedPaths.contains(track.path)) {
                allSelected = false;
                break;
            }
        }

        for (Track track : tracks) {
            if (allSelected) {
                this.selectedPaths.remove(track.path);
            } else {
                this.selectedPaths.add(track.path);
            }
        }

        if (this.selectedPaths.isEmpty()) this.selectionMode = false;

        if (this.screen == 1) refreshListPreservingPosition();
        else updateSelectionUI();
    }

    void updateSelectionUI() {
        // в режиме выбора освобождаем место под плашку действий, чтобы последний трек не перекрывался
        int pb = this.selectionMode ? dp(92) : 0;
        if (this.lv != null) { this.lv.setClipToPadding(false); this.lv.setPadding(0, 0, 0, pb); }
        if (this.gv != null) { this.gv.setClipToPadding(false); this.gv.setPadding(0, 0, 0, pb); }
        if (this.selectionBar != null) {
            this.selectionBar.setVisibility(this.selectionMode ? 0 : 8);
        }
        if (this.selectionCount != null) {
            this.selectionCount.setText(I18n.x("selected") + ": " + this.selectedPaths.size());
        }
    }

    void enterSelection(Track track) {
        if (track == null) return;
        if (!this.selectionMode) {
            this.selectionMode = true;
            this.selectedPaths.clear();
        }
        this.selectedPaths.add(track.path);
        updateSelectionUI();
        if (this.grid && this.screen == 1) {
            refreshListPreservingPosition();
            return;
        }
        if (this.adapter != null) this.adapter.notifyDataSetChanged();
    }

    void toggleSelection(Track track) {
        if (track == null) return;

        if (this.selectedPaths.contains(track.path)) {
            this.selectedPaths.remove(track.path);
        } else {
            this.selectedPaths.add(track.path);
        }

        if (this.selectedPaths.isEmpty()) {
            this.selectionMode = false;
            if (this.screen == 1) {
                refreshListPreservingPosition();
                return;
            }
        }

        updateSelectionUI();
        if (this.adapter != null) this.adapter.notifyDataSetChanged();
    }

    void selectAllVisible() {
        if (!this.selectionMode) this.selectionMode = true;
        this.selectedPaths.clear();

        List<Track> source = (this.mode >= 1 && this.mode <= 7
                && this.group == null) ? this.all : this.curTracks;

        for (Track track : source) {
            if (track != null) this.selectedPaths.add(track.path);
        }

        updateSelectionUI();
        if (this.adapter != null) this.adapter.notifyDataSetChanged();
    }

    void exitSelection() {
        this.selectionMode = false;
        this.selectedPaths.clear();

        if (this.screen == 1) {
            refreshListPreservingPosition();
        } else {
            updateSelectionUI();
            if (this.adapter != null) this.adapter.notifyDataSetChanged();
        }
    }

    ArrayList<Track> getSelectedTracks() {
        ArrayList<Track> result = new ArrayList<Track>();
        java.util.HashSet<String> added = new java.util.HashSet<String>();

        for (Track track : this.all) {
            if (track != null && this.selectedPaths.contains(track.path)
                    && added.add(track.path)) {
                result.add(track);
            }
        }

        for (Track track : this.curTracks) {
            if (track != null && this.selectedPaths.contains(track.path)
                    && added.add(track.path)) {
                result.add(track);
            }
        }

        return result;
    }

    void showSelectionActions() {
        final ArrayList<Track> chosen = getSelectedTracks();
        if (chosen.isEmpty()) {
            Toast.makeText(this, I18n.x("select_first"), 0).show();
            return;
        }

        final ArrayList<Integer> ids = new ArrayList<Integer>();
        ArrayList<String> labels = new ArrayList<String>();
        labels.add(I18n.x("play_next")); ids.add(0);
        labels.add(I18n.x("add_queue")); ids.add(1);
        labels.add(I18n.x("add_to_playlist_title")); ids.add(2);
        if (this.mode == 8 && this.group != null) { labels.add(Tx.t("remove_from_pl")); ids.add(5); }
        labels.add(I18n.x("liked")); ids.add(3);
        labels.add(I18n.x("disliked")); ids.add(4);
        if (chosen.size() == 1) { labels.add(I18n.x("menu_this_track")); ids.add(6); }

        new Dlg.Builder(this)
            .setTitle(I18n.x("selected") + ": " + chosen.size())
            .setItems(labels.toArray(new String[labels.size()]),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (ids.get(which)) {
                            case 0: addSelectedToQueue(chosen, true); break;
                            case 1: addSelectedToQueue(chosen, false); break;
                            case 2: addSelectedToPlaylist(chosen); break;
                            case 3: applySelectedRating(chosen, 1); break;
                            case 4: applySelectedRating(chosen, -1); break;
                            case 5: removeFromCurrentPlaylist(chosen); break;
                            case 6:
                                exitSelection();
                                trackMenu(chosen.get(0));
                                break;
                        }
                    }
                }).show();
    }

    void addSelectedToQueue(List<Track> chosen, boolean next) {
        if (chosen == null || chosen.isEmpty()) return;

        if (this.queue.isEmpty() || this.cur < 0
                || this.cur >= this.queue.size()) {
            playList(chosen, 0, false);
        } else {
            int index = next
                ? Math.min(this.cur + 1, this.queue.size())
                : this.queue.size();

            for (Track track : chosen) {
                this.queue.add(index, track);
                this.files.add(index, new File(track.path));
                index++;
            }
            saveState();
        }

        int count = chosen.size();
        exitSelection();
        Toast.makeText(this,
            count + " " + (next ? I18n.x("added_as_next") : I18n.x("added_to_queue2")),
            0).show();
    }

    void applySelectedRating(List<Track> chosen, int rating) {
        if (chosen == null || chosen.isEmpty()) return;

        for (Track track : chosen) {
            track.rating = rating;
        }

        try {
            Library.saveRatings(this, this.all);
        } catch (Throwable e) {
        }

        int count = chosen.size();
        exitSelection();
        updateLikeButtons();

        Toast.makeText(this,
            count + " " + (rating == 1 ? I18n.x("marked_liked") : I18n.x("marked_disliked")),
            0).show();
    }

    void addSelectedToPlaylist(final ArrayList<Track> chosen) {
        if (chosen == null || chosen.isEmpty()) return;

        final ArrayList<String> names =
            new ArrayList<String>(this.playlists.keySet());

        if (names.isEmpty()) {
            createPlaylistForSelected(chosen);
            return;
        }

        String[] options = new String[names.size() + 1];
        for (int i = 0; i < names.size(); i++) {
            options[i] = names.get(i);
        }
        options[names.size()] = "+ " + I18n.t(13);

        new Dlg.Builder(this)
            .setTitle(I18n.x("add_to_playlist_title"))
            .setItems(options, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == names.size()) {
                        createPlaylistForSelected(chosen);
                        return;
                    }

                    List<String> paths = playlists.get(names.get(which));
                    if (paths != null) {
                        for (Track track : chosen) {
                            if (!paths.contains(track.path)) {
                                paths.add(track.path);
                            }
                        }
                    }

                    savePlaylists();
                    int count = chosen.size();
                    exitSelection();
                    refreshList();
                    Toast.makeText(MainActivity.this,
                        count + " " + I18n.x("added_to_playlist2"), 0).show();
                }
            }).show();
    }

    void createPlaylistForSelected(final ArrayList<Track> chosen) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);

        new Dlg.Builder(this)
            .setTitle(I18n.t(13))
            .setView(input)
            .setPositiveButton(Tx.t("ok"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String name = input.getText().toString().trim();

                    if (name.length() == 0 || playlists.containsKey(name)) {
                        Toast.makeText(MainActivity.this,
                            I18n.x("name_empty_or_exists"), 0).show();
                        return;
                    }

                    ArrayList<String> paths = new ArrayList<String>();
                    for (Track track : chosen) {
                        if (!paths.contains(track.path)) {
                            paths.add(track.path);
                        }
                    }

                    playlists.put(name, paths);
                    savePlaylists();

                    int count = chosen.size();
                    exitSelection();
                    refreshList();
                    Toast.makeText(MainActivity.this,
                        count + " " + I18n.x("added_to_new_playlist"), 0).show();
                }
            })
            .setNegativeButton(I18n.x("cancel"), null)
            .show();
    }

    void addToPlaylist(final Track track) {
        final ArrayList arrayList = new ArrayList(this.playlists.keySet());
        if (!arrayList.isEmpty()) {
            String[] strArr = new String[arrayList.size() + 1];
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 >= arrayList.size()) {
                    strArr[arrayList.size()] = "+ " + I18n.t(13);
                    new Dlg.Builder(this).setTitle(I18n.t(9)).setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.42
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialogInterface, int i3) {
                            if (i3 != arrayList.size()) {
                                List<String> list = MainActivity.this.playlists.get(arrayList.get(i3));
                                if (!list.contains(track.path)) {
                                    list.add(track.path);
                                }
                                MainActivity.this.savePlaylists();
                                MainActivity.this.refreshList();
                                return;
                            }
                            MainActivity.this.newPlaylist(track);
                        }
                    }).show();
                    return;
                } else {
                    strArr[i2] = (String) arrayList.get(i2);
                    i = i2 + 1;
                }
            }
        } else {
            newPlaylist(track);
        }
    }

    void newPlaylist(final Track track) {
        final EditText editText = new EditText(this);
        editText.setSingleLine(true);
        new Dlg.Builder(this).setTitle(I18n.t(13)).setView(editText).setPositiveButton(Tx.t("ok"), new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.43
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String strTrim = editText.getText().toString().trim();
                if (strTrim.length() != 0 && !MainActivity.this.playlists.containsKey(strTrim)) {
                    ArrayList arrayList = new ArrayList();
                    if (track != null) {
                        arrayList.add(track.path);
                    }
                    MainActivity.this.playlists.put(strTrim, arrayList);
                    MainActivity.this.savePlaylists();
                    MainActivity.this.refreshList();
                }
            }
        }).setNegativeButton(I18n.x("cancel"), (DialogInterface.OnClickListener) null).show();
    }

    void savePlaylists() {
        try {
            JSONArray jSONArray = new JSONArray();
            for (String str : this.playlists.keySet()) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("n", str);
                JSONArray jSONArray2 = new JSONArray();
                Iterator<String> it = this.playlists.get(str).iterator();
                while (it.hasNext()) {
                    jSONArray2.put(it.next());
                }
                jSONObject.put("p", jSONArray2);
                jSONArray.put(jSONObject);
            }
            Library.writeAtomic(new File(getFilesDir(), "playlists.json"), jSONArray.toString().getBytes("UTF-8"));
        } catch (Throwable th) {
            Log.w("Bitwise", "savePlaylists failed", th);
        }
    }

    void loadPlaylists() {
        int i;
        this.playlists.clear();
        try {
            File file = new File(getFilesDir(), "playlists.json");
            if (file.exists()) {
                byte[] bArr = new byte[(int) file.length()];
                FileInputStream fileInputStream = new FileInputStream(file);
                int i2 = 0;
                while (i2 < bArr.length && (i = fileInputStream.read(bArr, i2, bArr.length - i2)) >= 0) {
                    i2 += i;
                }
                fileInputStream.close();
                JSONArray jSONArray = new JSONArray(new String(bArr, "UTF-8"));
                for (int i3 = 0; i3 < jSONArray.length(); i3++) {
                    JSONObject jSONObject = jSONArray.getJSONObject(i3);
                    ArrayList arrayList = new ArrayList();
                    JSONArray jSONArray2 = jSONObject.getJSONArray("p");
                    for (int i4 = 0; i4 < jSONArray2.length(); i4++) {
                        arrayList.add(jSONArray2.getString(i4));
                    }
                    this.playlists.put(jSONObject.getString("n"), arrayList);
                }
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: renamed from: com.flacplay.player.MainActivity$44, reason: invalid class name */
    class AnonymousClass44 implements Runnable {
        AnonymousClass44() {
        }

        @Override // java.lang.Runnable
        public void run() {
            final List<Track> listLoad = Library.load(MainActivity.this, new Library.Progress() { // from class: com.flacplay.player.MainActivity.44.1
                @Override // com.flacplay.player.Library.Progress
                public void on(final int i, final int i2) {
                    MainActivity.this.runOnUiThread(new Runnable() { // from class: com.flacplay.player.MainActivity.44.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (MainActivity.this.libStatus != null) {
                                MainActivity.this.libStatus.setText("... " + i + "/" + i2);
                            }
                        }
                    });
                }
            });
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.flacplay.player.MainActivity.44.2
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.all = listLoad;
                    MainActivity.this.byPath.clear();
                    for (Track track : listLoad) {
                        MainActivity.this.byPath.put(track.path, track);
                    }
                    MainActivity.this.loadPlaylists();
                    MainActivity.this.restoreState();
                    if (MainActivity.this.libStatus != null) {
                        MainActivity.this.libStatus.setText(listLoad.size() + " " + I18n.t(15));
                    }
                    if (MainActivity.this.screen == 1) {
                        MainActivity.this.refreshList();
                    }
                }
            });
        }
    }

    void scan() {
        new Thread(new AnonymousClass44()).start();
    }

    void settingsDialog() {
        String[] strArr = new String[5];
        strArr[3] = Fonts.t("title");
        strArr[4] = rgLabel();
        strArr[0] = I18n.t(12) + ": " + I18n.names()[I18n.index()];
        strArr[1] = "Bit-perfect: " + (this.bp ? Tx.t("on") : I18n.x("off"));
        strArr[2] = "DAC";
        new Dlg.Builder(this).setTitle(I18n.t(11)).setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.45
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                if (i == 3) {
                    Fonts.dialog(MainActivity.this);
                    return;
                }
                if (i == 4) {
                    MainActivity.this.cycleReplayGain();
                    return;
                }
                if (i != 0) {
                    if (i != 1) {
                        new Dlg.Builder(MainActivity.this).setTitle("DAC").setMessage(MainActivity.this.refreshDac()).setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).show();
                        return;
                    }
                    MainActivity.this.bp = MainActivity.this.bp ? false : true;
                    if (MainActivity.this.cur >= 0) {
                        MainActivity.this.start(MainActivity.this.cur);
                        return;
                    }
                    return;
                }
                MainActivity.this.languageDialog();
            }
        }).show();
    }

    String rgLabel() {
        return Tx.t("rg_title") + ": " + (rgMode == 1 ? Tx.t("rg_track") : rgMode == 2 ? Tx.t("rg_album") : I18n.x("off"));
    }

    /** Выкл → по треку → по альбому. Для текущего трека применяется сразу. */
    void cycleReplayGain() {
        rgMode = (rgMode + 1) % 3;
        getSharedPreferences("ui", 0).edit().putInt("rg", rgMode).apply();
        Toast.makeText(this, rgLabel(), Toast.LENGTH_SHORT).show();
        final int m = rgMode;
        final String path = (cur >= 0 && cur < files.size()) ? files.get(cur).getPath() : null;
        new Thread(new Runnable() {
            public void run() {
                try { Native.setGain(Rg.linear(path, m)); } catch (Throwable ignored) {}
            }
        }).start();
    }

    void languageDialog() {
        new Dlg.Builder(this).setTitle(I18n.t(12)).setItems(I18n.names(), new DialogInterface.OnClickListener() { // from class: com.flacplay.player.MainActivity.46
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                I18n.setIndex(i);
                MainActivity.this.getSharedPreferences("ui", 0).edit().putString("lang", I18n.code(i)).apply();
                Library.localizeUnknown(MainActivity.this.all);
                try { Library.saveRatings(MainActivity.this, MainActivity.this.all); } catch (Throwable ignored) {}
                MainActivity.this.buildUi();
                if (MainActivity.this.libStatus != null) {
                    MainActivity.this.libStatus.setText(MainActivity.this.all.size() + " " + I18n.t(15));
                }
            }
        }).show();
    }

    void loadDsp() {
        SharedPreferences sharedPreferences = getSharedPreferences("dsp", 0);
        this.speed = sharedPreferences.getFloat("speed", 1.0f);
        this.pitch = sharedPreferences.getFloat("pitch", 1.0f);
        this.pitchLinked = sharedPreferences.getBoolean("pitchLinked", true);
        this.eqOn = sharedPreferences.getBoolean("eq", false);
        this.enhMode = sharedPreferences.getInt("enh", 0);
        this.peqOn = sharedPreferences.getBoolean("peqOn", false);
        this.peqPre = sharedPreferences.getFloat("peqPre", 0f);
        this.peq = PeqUi.parse(sharedPreferences.getString("peq", ""));
        for (int r = 0; r < 10; r++) {
            this.rv[r] = sharedPreferences.getFloat("rv" + r, this.rv[r]);
        }
        for (int i = 0; i < 10; i++) {
            this.gains[i] = sharedPreferences.getFloat("g" + i, 0.0f);
        }
        applyDsp(false);
    }

    void applyDsp(boolean z) {
        float f = 0.0f;
        float[] fArr = this.gains;
        int length = fArr.length;
        int i = 0;
        while (i < length) {
            float f2 = fArr[i];
            if (f2 <= f) {
                f2 = f;
            }
            i++;
            f = f2;
        }
        Native.setEq(this.gains, this.eqOn, -f);
        Native.setPeq(PeqUi.flat(this.peq), this.peqOn, this.peqPre);
        Native.setEnh(this.enhMode);
        Native.setReverb(this.rv);
        Native.setPlaybackParams(this.speed, this.pitch, this.pitchLinked);
        if (z) {
            SharedPreferences.Editor editorEdit = getSharedPreferences("dsp", 0).edit();
            for (int r = 0; r < 10; r++) {
                editorEdit.putFloat("rv" + r, this.rv[r]);
            }
            editorEdit.putFloat("speed", this.speed).putFloat("pitch", this.pitch).putBoolean("pitchLinked", this.pitchLinked).putBoolean("eq", this.eqOn).putInt("enh", this.enhMode).putBoolean("peqOn", this.peqOn).putFloat("peqPre", this.peqPre).putString("peq", PeqUi.serialize(this.peq));
            for (int i2 = 0; i2 < 10; i2++) {
                editorEdit.putFloat("g" + i2, this.gains[i2]);
            }
            editorEdit.apply();
        }
    }

    String spTxt() {
        return I18n.x("speed") + " x" + String.format(Locale.US, "%.2f", Float.valueOf(this.speed));
    }

    String gTxt(int i) {
        return FL[i] + " Hz   " + String.format(Locale.US, "%+.1f", Float.valueOf(this.gains[i])) + " dB";
    }

    void setGains(float[] fArr, SeekBar[] seekBarArr, TextView[] textViewArr) {
        for (int i = 0; i < 10; i++) {
            this.gains[i] = fArr[i];
            seekBarArr[i].setProgress(Math.round(fArr[i] * 10.0f) + 120);
            textViewArr[i].setText(gTxt(i));
        }
        applyDsp(true);
    }

    void setSp(float f, SeekBar seekBar, TextView textView, EditText editText) {
        float f2 = f < 0.25f ? 0.25f : f;
        float f3 = f2 <= 4.0f ? f2 : 4.0f;
        this.speed = f3;
        if (this.pitchLinked) this.pitch = f3;
        seekBar.setProgress(Math.round((f3 - 0.25f) * 100.0f));
        textView.setText(spTxt());
        editText.setText(String.format(Locale.US, "%.2f", Float.valueOf(f3)));
        applyDsp(true);
    }

    void speedDialog() {
        DspUi.speed(this);
    }

    void dspDialog() {
        DspUi.eq(this);
    }


    // ===================== Плейлисты: экспорт / импорт (M3U8) =====================

    void playlistMenu(final String key) {
        String[] items = {Tx.t("pl_export"), Tx.t("delete")};
        new Dlg.Builder(this).setTitle(key).setItems(items, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                if (i == 0) {
                    MainActivity.this.exportPlaylist(key);
                } else {
                    MainActivity.this.confirmDeletePlaylist(key);
                }
            }
        }).show();
    }

    void confirmDeletePlaylist(final String key) {
        new Dlg.Builder(this).setTitle(key).setMessage(Tx.t("pl_delete_q"))
            .setPositiveButton(Tx.t("delete"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.playlists.remove(key);
                    MainActivity.this.savePlaylists();
                    MainActivity.this.refreshList();
                }
            }).setNegativeButton(I18n.x("cancel"), (DialogInterface.OnClickListener) null).show();
    }

    String m3uFor(String name) {
        StringBuilder sb = new StringBuilder("#EXTM3U\n#PLAYLIST:").append(name).append('\n');
        List<String> list = this.playlists.get(name);
        if (list != null) {
            for (String p : list) {
                Track t = this.byPath.get(p);
                if (t != null) {
                    sb.append("#EXTINF:").append(t.dur > 0 ? t.dur / 1000 : -1).append(',')
                      .append(t.artist).append(" - ").append(t.title).append('\n');
                }
                sb.append(p).append('\n');
            }
        }
        return sb.toString();
    }

    String safeFileName(String n) {
        String s = n.replaceAll("[\\\\/:*?\"<>|\\n\\r]", "_").trim();
        return s.length() == 0 ? "playlist" : s;
    }

    void exportPlaylist(String name) {
        if (name == null || !this.playlists.containsKey(name)) return;
        pendingExport = name;
        try {
            Intent it = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("application/octet-stream");
            it.putExtra(Intent.EXTRA_TITLE, safeFileName(name) + ".m3u8");
            startActivityForResult(it, RQ_EXPORT_ONE);
        } catch (Throwable e) {
            Toast.makeText(this, Tx.t("pl_export_fail"), 0).show();
        }
    }

    void exportAllPlaylists() {
        if (this.playlists.isEmpty()) return;
        try {
            Toast.makeText(this, Tx.t("export_to_folder"), 0).show();
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), RQ_EXPORT_ALL);
        } catch (Throwable e) {
            Toast.makeText(this, Tx.t("pl_export_fail"), 0).show();
        }
    }

    void importPlaylists() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("*/*");
            it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(it, RQ_IMPORT);
        } catch (Throwable e) {
            Toast.makeText(this, Tx.t("pl_import_fail"), 0).show();
        }
    }

    void writeText(Uri u, String text) throws Exception {
        OutputStream os = getContentResolver().openOutputStream(u, "wt");
        if (os == null) throw new java.io.IOException("no stream");
        try {
            os.write(text.getBytes("UTF-8"));
            os.flush();
        } finally {
            os.close();
        }
    }

    String readText(Uri u) throws Exception {
        InputStream in = getContentResolver().openInputStream(u);
        if (in == null) throw new java.io.IOException("no stream");
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) {
                bo.write(buf, 0, r);
                if (bo.size() > 16 * 1024 * 1024) break;
            }
            return Lyrics.decodeAuto(bo.toByteArray());
        } finally {
            in.close();
        }
    }

    String displayName(Uri u) {
        Cursor c = null;
        try {
            c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Throwable e) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        try {
            if (req == RQ_EXPORT_ONE) {
                Uri u = data.getData();
                String name = pendingExport;
                pendingExport = null;
                if (u == null || name == null) return;
                writeText(u, m3uFor(name));
                Toast.makeText(this, Tx.t("pl_exported") + ": " + name, 1).show();
            } else if (req == RQ_EXPORT_ALL) {
                Uri tree = data.getData();
                if (tree == null) return;
                Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
                int ok = 0;
                ArrayList<String> names = new ArrayList<String>(this.playlists.keySet());
                for (String name : names) {
                    try {
                        Uri f = DocumentsContract.createDocument(getContentResolver(), parent, "application/octet-stream", safeFileName(name) + ".m3u8");
                        if (f != null) {
                            writeText(f, m3uFor(name));
                            ok++;
                        }
                    } catch (Throwable e) {
                        Log.w("Bitwise", "export failed: " + name, e);
                    }
                }
                Toast.makeText(this, Tx.t("pl_exported") + ": " + ok + "/" + names.size(), 1).show();
            } else if (req == Fonts.RQ_FONT) {
                Fonts.onPicked(this, data.getData());
            } else if (req == PeqUi.RQ_PEQ) {
                if (data.getData() != null) PeqUi.onPicked(this, data.getData());
            } else if (req == RQ_IMPORT) {
                ArrayList<Uri> uris = new ArrayList<Uri>();
                ClipData cd = data.getClipData();
                if (cd != null) {
                    for (int i = 0; i < cd.getItemCount(); i++) uris.add(cd.getItemAt(i).getUri());
                } else if (data.getData() != null) {
                    uris.add(data.getData());
                }
                importFiles(uris);
            }
        } catch (Throwable e) {
            Log.w("Bitwise", "activity result failed", e);
            Toast.makeText(this, req == RQ_IMPORT ? Tx.t("pl_import_fail") : Tx.t("pl_export_fail"), 1).show();
        }
    }

    void importFiles(List<Uri> uris) {
        HashMap<String, Track> byName = new HashMap<String, Track>();
        HashMap<String, Track> bySuffix = new HashMap<String, Track>();
        for (Track t : this.all) {
            File f = new File(t.path);
            String base = f.getName().toLowerCase(Locale.US);
            if (!byName.containsKey(base)) byName.put(base, t);
            File par = f.getParentFile();
            if (par != null) {
                String k = par.getName().toLowerCase(Locale.US) + "/" + base;
                if (!bySuffix.containsKey(k)) bySuffix.put(k, t);
            }
        }
        int pls = 0, found = 0, missing = 0;
        boolean readFailed = false;
        for (Uri u : uris) {
            try {
                String text = readText(u);
                String name = null;
                java.util.LinkedHashSet<String> paths = new java.util.LinkedHashSet<String>();
                for (String line : text.replace("\r\n", "\n").replace('\r', '\n').split("\n")) {
                    String l = line.trim();
                    if (l.length() == 0) continue;
                    if (l.startsWith("#")) {
                        if (l.regionMatches(true, 0, "#PLAYLIST:", 0, 10)) name = l.substring(10).trim();
                        continue;
                    }
                    if (l.startsWith("[")) continue; // [playlist] в .pls
                    int eq = l.indexOf('=');
                    if (eq > 0 && l.regionMatches(true, 0, "File", 0, 4)) {
                        l = l.substring(eq + 1).trim(); // .pls: File1=путь
                    } else if (eq > 0 && !l.contains("/") && !l.contains("\\")) {
                        continue; // Title1=, Length1= и т.п.
                    }
                    if (l.startsWith("file://")) l = Uri.decode(l.substring(7));
                    l = l.replace('\\', '/');
                    Track t = this.byPath.get(l);
                    if (t == null) {
                        String[] parts = l.split("/");
                        String base = parts[parts.length - 1].toLowerCase(Locale.US);
                        if (parts.length >= 2) t = bySuffix.get(parts[parts.length - 2].toLowerCase(Locale.US) + "/" + base);
                        if (t == null) t = byName.get(base);
                    }
                    if (t == null) { missing++; continue; }
                    if (paths.add(t.path)) found++;
                }
                if (paths.isEmpty()) continue;
                if (name == null || name.length() == 0) {
                    name = displayName(u);
                    if (name != null) {
                        int dot = name.lastIndexOf('.');
                        if (dot > 0) name = name.substring(0, dot);
                    }
                }
                if (name == null || name.trim().length() == 0) name = Tx.t("playlist_default");
                name = name.trim();
                String unique = name;
                int k = 2;
                while (this.playlists.containsKey(unique)) unique = name + " (" + (k++) + ")";
                this.playlists.put(unique, new ArrayList<String>(paths));
                pls++;
            } catch (Throwable e) {
                Log.w("Bitwise", "import failed", e);
                readFailed = true;
            }
        }
        if (pls > 0) {
            savePlaylists();
            if (this.screen == 1) refreshList();
            String msg = Tx.t("pl_imported") + ": " + pls + " (" + found + " " + Tx.t("pl_tracks_found")
                + (missing > 0 ? ", " + missing + " " + Tx.t("pl_tracks_missing") : "") + ")";
            Toast.makeText(this, msg, 1).show();
        } else {
            Toast.makeText(this, readFailed ? Tx.t("pl_import_fail") : Tx.t("pl_empty_import"), 1).show();
        }
    }

    // ===================== Реверберация =====================

    static final String[] RV_NAMES = {"", "rv_dry", "rv_wet", "rv_decay", "rv_size", "rv_damp", "rv_predelay", "rv_width", "rv_lowcut", "rv_highcut"};
    static final float[] RV_MIN = {0, 0, 0, 0.2f, 0.5f, 0, 0, 0, 20, 1000};
    static final float[] RV_MAX = {1, 1, 1, 12f, 2.0f, 1, 200, 1, 1000, 20000};
    static final boolean[] RV_LOG = {false, false, false, false, false, false, false, false, true, true};
    static final String[] RV_PRESET_KEYS = {"rv_room", "rv_studio", "rv_hall", "rv_cathedral", "rv_plate"};
    // значения для индексов 1..9: dry, wet, decay, size, damp, predelay, width, lowcut, highcut
    static final float[][] RV_PRESETS = {
        {1.0f, 0.22f, 0.9f, 0.70f, 0.60f, 8f, 0.8f, 100f, 9000f},
        {1.0f, 0.25f, 1.2f, 0.85f, 0.35f, 12f, 1.0f, 120f, 12000f},
        {1.0f, 0.30f, 2.6f, 1.20f, 0.45f, 28f, 1.0f, 80f, 10000f},
        {1.0f, 0.35f, 6.5f, 1.70f, 0.55f, 45f, 1.0f, 60f, 8000f},
        {1.0f, 0.28f, 1.6f, 0.90f, 0.15f, 0f, 1.0f, 150f, 16000f}};
    static final float[] RV_DEFAULT = {1.0f, 0.30f, 1.8f, 1.0f, 0.5f, 20f, 1.0f, 80f, 10000f};

    String rvTxt(int i) {
        float v = this.rv[i];
        String t;
        switch (i) {
            case 1: case 2: case 5: case 7: t = Math.round(v * 100f) + " %"; break;
            case 3: t = String.format(Locale.US, "%.1f s", v); break;
            case 4: t = String.format(Locale.US, "x%.2f", v); break;
            case 6: t = Math.round(v) + " ms"; break;
            default: t = Math.round(v) + " Hz"; break;
        }
        return Tx.t(RV_NAMES[i]) + ": " + t;
    }

    int rvToProg(int i, float v) {
        float t;
        if (RV_LOG[i]) t = (float) (Math.log(v / RV_MIN[i]) / Math.log(RV_MAX[i] / RV_MIN[i]));
        else t = (v - RV_MIN[i]) / (RV_MAX[i] - RV_MIN[i]);
        return Math.round(Math.max(0f, Math.min(1f, t)) * 1000f);
    }

    float rvFromProg(int i, int p) {
        float t = p / 1000f;
        return RV_LOG[i] ? (float) (RV_MIN[i] * Math.pow(RV_MAX[i] / RV_MIN[i], t)) : RV_MIN[i] + (RV_MAX[i] - RV_MIN[i]) * t;
    }

    void reverbDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(18), dp(8), dp(18), dp(8));
        sv.addView(root);

        final SeekBar[] bars = new SeekBar[10];
        final TextView[] labels = new TextView[10];

        final CheckBox en = new CheckBox(this);
        en.setText(Tx.t("rv_enable"));
        en.setChecked(this.rv[0] > 0.5f);
        en.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean z) {
                MainActivity.this.rv[0] = z ? 1f : 0f;
                MainActivity.this.applyDsp(true);
            }
        });
        root.addView(en);
        root.addView(tv(Tx.t("rv_note"), 12, GREY, false), lp(WHITE, -2, 0, 0, 0, dp(10)));

        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                for (int i = 1; i < 10; i++) {
                    bars[i].setProgress(MainActivity.this.rvToProg(i, MainActivity.this.rv[i]));
                    labels[i].setText(MainActivity.this.rvTxt(i));
                }
            }
        };

        root.addView(tv(Tx.t("rv_presets"), 13, GREY, false));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout prow = new LinearLayout(this);
        prow.setOrientation(0);
        hs.addView(prow);
        for (int k_ = 0; k_ < RV_PRESETS.length; k_++) {
            final int k = k_;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(Tx.t(RV_PRESET_KEYS[k]));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    for (int j = 1; j < 10; j++) MainActivity.this.rv[j] = RV_PRESETS[k][j - 1];
                    MainActivity.this.rv[0] = 1f;
                    en.setChecked(true);
                    refresh.run();
                    MainActivity.this.applyDsp(true);
                }
            });
            prow.addView(b);
        }
        Button reset = new Button(this);
        reset.setAllCaps(false);
        reset.setText(I18n.x("reset"));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                for (int j = 1; j < 10; j++) MainActivity.this.rv[j] = RV_DEFAULT[j - 1];
                refresh.run();
                MainActivity.this.applyDsp(true);
            }
        });
        prow.addView(reset);
        root.addView(hs, lp(WHITE, -2, 0, 0, 0, dp(6)));

        for (int i_ = 1; i_ < 10; i_++) {
            final int i = i_;
            labels[i] = tv(rvTxt(i), 14, WHITE, false);
            labels[i].setPadding(0, dp(8), 0, 0);
            bars[i] = new SeekBar(this);
            bars[i].setMax(1000);
            bars[i].setProgress(rvToProg(i, this.rv[i]));
            bars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int p, boolean user) {
                    if (!user) return;
                    MainActivity.this.rv[i] = MainActivity.this.rvFromProg(i, p);
                    labels[i].setText(MainActivity.this.rvTxt(i));
                    MainActivity.this.applyDsp(false);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    MainActivity.this.applyDsp(true);
                }
            });
            root.addView(labels[i]);
            root.addView(bars[i]);
        }
        new Dlg.Builder(this).setTitle(Tx.t("reverb")).setView(sv).setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).show();
    }

    // ===================== Тексты песен =====================

    class LyricsPanel {
        final ScrollView sv;
        final LinearLayout col;
        final boolean follow;
        AlertDialog dlg;
        Track shown;
        Lyrics lyr;
        TextView[] views;
        int hi = -1;
        long lastTouch = 0;
        boolean alive = true;
        final Runnable loop = new Runnable() {
            @Override
            public void run() {
                if (!LyricsPanel.this.alive) return;
                LyricsPanel.this.tick();
                MainActivity.this.ui.postDelayed(this, 350);
            }
        };

        LyricsPanel(boolean follow) {
            this.follow = follow;
            this.sv = new ScrollView(MainActivity.this);
            this.col = new LinearLayout(MainActivity.this);
            this.col.setOrientation(1);
            this.col.setPadding(dp(20), dp(8), dp(20), dp(8));
            this.sv.addView(this.col);
            this.sv.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent e) {
                    LyricsPanel.this.lastTouch = SystemClock.elapsedRealtime();
                    return false;
                }
            });
        }

        void show(final Track t) {
            this.shown = t;
            this.hi = -1;
            this.views = null;
            this.lyr = null;
            this.col.removeAllViews();
            this.col.addView(MainActivity.this.tv(Tx.t("lyrics_loading"), 15, GREY, false));
            if (this.dlg != null) this.dlg.setTitle(t.title);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Lyrics l = null;
                    try { l = Lyrics.load(t); } catch (Throwable e) {}
                    final Lyrics fl = l;
                    MainActivity.this.ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (LyricsPanel.this.alive && LyricsPanel.this.shown == t) LyricsPanel.this.fill(fl);
                        }
                    });
                }
            }).start();
        }

        void fill(Lyrics l) {
            this.lyr = l;
            this.col.removeAllViews();
            if (l == null) {
                this.col.addView(MainActivity.this.tv(Tx.t("lyrics_none"), 14, GREY, false));
                return;
            }
            if (l.synced) {
                this.views = new TextView[l.lines.length];
                for (int i_ = 0; i_ < l.lines.length; i_++) {
                    final int i = i_;
                    TextView t = MainActivity.this.tv(l.lines[i].length() == 0 ? " " : l.lines[i], 18, GREY, false);
                    t.setPadding(0, dp(7), 0, dp(7));
                    final long at = l.times[i];
                    t.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (LyricsPanel.this.follow) MainActivity.this.seekToMs(at);
                        }
                    });
                    this.views[i] = t;
                    this.col.addView(t);
                }
            } else {
                TextView t = MainActivity.this.tv(l.text, 16, WHITE, false);
                t.setLineSpacing(0f, 1.2f);
                t.setTextIsSelectable(true);
                this.col.addView(t);
            }
        }

        void tick() {
            if (this.follow && MainActivity.this.nowT != null && MainActivity.this.nowT != this.shown) {
                show(MainActivity.this.nowT);
                return;
            }
            if (this.views == null || this.lyr == null || !this.lyr.synced || MainActivity.this.curSr <= 0) return;
            long ms = this.follow ? (MainActivity.this.pos * 1000L) / (long) MainActivity.this.curSr : 0L;
            if (!this.follow) return;
            int idx = this.lyr.indexAt(ms);
            if (idx == this.hi) return;
            if (this.hi >= 0 && this.hi < this.views.length) {
                this.views[this.hi].setTextColor(GREY);
                this.views[this.hi].setTypeface(Typeface.DEFAULT);
            }
            this.hi = idx;
            if (idx >= 0 && idx < this.views.length) {
                TextView v = this.views[idx];
                v.setTextColor(ACC);
                v.setTypeface(Typeface.DEFAULT_BOLD);
                if (SystemClock.elapsedRealtime() - this.lastTouch > 3000) {
                    this.sv.smoothScrollTo(0, Math.max(0, v.getTop() - this.sv.getHeight() / 3));
                }
            }
        }
    }

    void lyricsDialog(final Track tr, boolean follow) {
        if (tr == null) return;
        final LyricsPanel panel = new LyricsPanel(follow);
        FrameLayout holder = new FrameLayout(this);
        int boxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.6f);
        holder.addView(panel.sv, new FrameLayout.LayoutParams(-1, boxH));
        panel.dlg = new Dlg.Builder(this).setTitle(tr.title).setView(holder)
            .setPositiveButton(Tx.t("close"), (DialogInterface.OnClickListener) null).create();
        panel.dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                panel.alive = false;
                MainActivity.this.ui.removeCallbacks(panel.loop);
            }
        });
        panel.dlg.show();
        panel.show(tr);
        this.ui.postDelayed(panel.loop, 350);
    }

    String encName(int i) {
        return i == 2 ? "16-bit" : i == 21 ? "24-bit packed" : i == 22 ? "32-bit int" : i == 4 ? "float" : "enc" + i;
    }

    int encOf(int i) {
        if (i == 16) {
            return 2;
        }
        if (i == 24) {
            return 21;
        }
        return i == 32 ? 22 : 4;
    }

    int bpsOf(int i) {
        if (i == 16) {
            return 2;
        }
        return i == 24 ? 3 : 4;
    }

    int maskOf(int i) {
        return i == 1 ? 4 : 12;
    }

    AudioDeviceInfo findUsb() {
        AudioDeviceInfo[] devices = this.am.getDevices(2);
        int length = devices.length;
        for (int i = 0; i < length; i++) {
            AudioDeviceInfo audioDeviceInfo = devices[i];
            int type = audioDeviceInfo.getType();
            if (type == 11 || type == 22) {
                return audioDeviceInfo;
            }
        }
        return null;
    }

    String refreshDac() {
        int i = 0;
        StringBuilder sb = new StringBuilder();
        AudioDeviceInfo audioDeviceInfoFindUsb = findUsb();
        if (audioDeviceInfoFindUsb == null) {
            sb.append(Tx.t("dac_not_found"));
        } else {
            sb.append("USB DAC: ").append(audioDeviceInfoFindUsb.getProductName());
            try {
                List list = (List) this.am.getClass().getMethod("getSupportedMixerAttributes", AudioDeviceInfo.class).invoke(this.am, audioDeviceInfoFindUsb);
                if (list.isEmpty()) {
                    sb.append("\n " + Tx.t("dac_no_mixer"));
                }
                for (Object obj : list) {
                    int iIntValue = ((Integer) obj.getClass().getMethod("getMixerBehavior", new Class[0]).invoke(obj, new Object[0])).intValue();
                    AudioFormat audioFormat = (AudioFormat) obj.getClass().getMethod("getFormat", new Class[0]).invoke(obj, new Object[0]);
                    int i2 = i + 1;
                    if (i < 14) {
                        sb.append("\n ").append(iIntValue == 1 ? "BP  " : "mix ").append(audioFormat.getSampleRate()).append(" Hz ").append(encName(audioFormat.getEncoding()));
                    }
                    i = i2;
                }
                if (i > 14) {
                    sb.append("\n ... " + Tx.t("dac_total") + " ").append(i);
                }
            } catch (Throwable th) {
                sb.append("\n bit-perfect API: ").append(th.toString());
            }
        }
        return sb.toString();
    }

    boolean setBP(AudioAttributes audioAttributes, AudioDeviceInfo audioDeviceInfo, int i, int i2, int i3) {
        try {
            List list = (List) this.am.getClass().getMethod("getSupportedMixerAttributes", AudioDeviceInfo.class).invoke(this.am, audioDeviceInfo);
            Class<?> cls = Class.forName("android.media.AudioMixerAttributes");
            for (Object obj : list) {
                int iIntValue = ((Integer) obj.getClass().getMethod("getMixerBehavior", new Class[0]).invoke(obj, new Object[0])).intValue();
                AudioFormat audioFormat = (AudioFormat) obj.getClass().getMethod("getFormat", new Class[0]).invoke(obj, new Object[0]);
                if (iIntValue == 1 && audioFormat.getSampleRate() == i && audioFormat.getEncoding() == i3 && (audioFormat.getChannelMask() == 0 || audioFormat.getChannelMask() == maskOf(i2))) {
                    Object objInvoke = this.am.getClass().getMethod("setPreferredMixerAttributes", AudioAttributes.class, AudioDeviceInfo.class, cls).invoke(this.am, audioAttributes, audioDeviceInfo, obj);
                    return objInvoke instanceof Boolean ? ((Boolean) objInvoke).booleanValue() : ((Integer) objInvoke).intValue() == 0;
                }
            }
        } catch (Throwable th) {
        }
        return false;
    }

    void clearBP(AudioAttributes audioAttributes, AudioDeviceInfo audioDeviceInfo) {
        try {
            this.am.getClass().getMethod("clearPreferredMixerAttributes", AudioAttributes.class, AudioDeviceInfo.class).invoke(this.am, audioAttributes, audioDeviceInfo);
        } catch (Throwable th) {
        }
    }

    int dacRate(AudioDeviceInfo dev) {
    try {
      List<?> l = (List<?>) am.getClass().getMethod("getSupportedMixerAttributes", AudioDeviceInfo.class).invoke(am, dev);
      for (Object a : l) {
        AudioFormat f = (AudioFormat) a.getClass().getMethod("getFormat").invoke(a);
        if (f.getSampleRate() > 0) return f.getSampleRate();
      }
    } catch (Throwable t) {}
    return 48000;
  }

    AudioTrack mk(AudioAttributes audioAttributes, int i, int i2, int i3) {
        try {
            int iEncOf = encOf(i3);
            AudioTrack audioTrackBuild = new AudioTrack.Builder().setAudioAttributes(audioAttributes).setAudioFormat(new AudioFormat.Builder().setSampleRate(i).setEncoding(iEncOf).setChannelMask(maskOf(i2)).build()).setBufferSizeInBytes(Math.max(AudioTrack.getMinBufferSize(i, maskOf(i2), iEncOf), ((i * i2) * bpsOf(i3)) / 4)).setTransferMode(1).build();
            if (audioTrackBuild.getState() == 1) {
                return audioTrackBuild;
            }
            audioTrackBuild.release();
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    void sl(int i) {
        try {
            Thread.sleep(i);
        } catch (Exception e) {
        }
    }

    void start(final int i) {
        if (i >= 0 && i < this.files.size()) {
            final int i2 = this.gen + 1;
            this.gen = i2;
            this.cur = i;
            this.paused = this.pendPause;
            this.pendPause = false;
            this.pos = 0L;
            this.fade = 1.0f;
            this.reorderTo = WHITE;
            if (!this.paused) {
                requestFocus();
            }
            final Thread thread = this.pt;
            this.pt = new Thread(new Runnable() { // from class: com.flacplay.player.MainActivity.53
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        MainActivity.this.playLoop(i2, i, thread);
                    } catch (Throwable th) {
                        Log.e("Bitwise", "playLoop crashed", th);
                        MainActivity.this.dacLine = Tx.t("dac_error") + ": " + th;
                    }
                }
            });
            this.pt.start();
        }
    }

    void drain(AudioTrack audioTrack, long j, long j2, int i) {
        try {
            audioTrack.stop();
        } catch (Throwable th) {
        }
        int i2 = 0;
        while (i == this.gen && ((long) audioTrack.getPlaybackHeadPosition()) - j2 < j) {
            int i3 = i2 + 1;
            if (i2 >= 400) {
                return;
            }
            sl(20);
            i2 = i3;
        }
    }

    String khz(int i) {
        return i % 1000 == 0 ? (i / 1000) + " kHz" : String.format(Locale.US, "%.1f kHz", Double.valueOf(((double) i) / 1000.0d));
    }

    /** Короткий фейд перед паузой и после старта — без щелчков на границе. */
    void rampDown(AudioTrack t) {
        try {
            for (int k = 5; k >= 0; k--) { t.setVolume(fade * k / 6f); sl(8); }
        } catch (Throwable e) {}
    }

    void rampUp(AudioTrack t) {
        try {
            for (int k = 1; k <= 6; k++) { t.setVolume(fade * k / 6f); sl(8); }
        } catch (Throwable e) {}
    }

    // ===================== Открытие аудиофайла снаружи (Open with / Share) =====================

    void handleView(Intent in) {
        try {
            if (in == null || !Intent.ACTION_VIEW.equals(in.getAction()) || in.getData() == null) return;
            final Uri u = in.getData();
            in.setAction(Intent.ACTION_MAIN); // обработали — повторно не запускать
            externalOpen = true;
            new Thread(new Runnable() {
                public void run() {
                    try {
                        final File f = resolveUri(u);
                        if (f == null || !f.exists()) { externalOpen = false; return; }
                        Track known = byPath.get(f.getPath());
                        final Track tr = known != null ? known : Library.read(f);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                ArrayList<Track> one = new ArrayList<Track>();
                                one.add(tr);
                                playList(one, 0, false);
                            }
                        });
                    } catch (Throwable th) {
                        externalOpen = false;
                        Log.w("Bitwise", "open external failed", th);
                    }
                }
            }).start();
        } catch (Throwable th) {
            externalOpen = false;
        }
    }

    File resolveUri(Uri u) throws Exception {
        String sch = u.getScheme();
        if (sch == null || sch.equals("file")) return new File(u.getPath());
        if (!sch.equals("content")) return null;
        // 1) если провайдер отдаёт реальный путь (MediaStore) — играем файл на месте
        Cursor c = null;
        try {
            c = getContentResolver().query(u, new String[]{"_data"}, null, null, null);
            if (c != null && c.moveToFirst()) {
                String p = c.getString(0);
                if (p != null) { File f = new File(p); if (f.canRead()) return f; }
            }
        } catch (Throwable ignored) {
        } finally { try { if (c != null) c.close(); } catch (Throwable ignored) {} }
        // 2) иначе копируем во временный файл (расширение нужно движку, чтобы выбрать декодер)
        String name = null;
        try {
            c = getContentResolver().query(u, new String[]{"_display_name"}, null, null, null);
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (Throwable ignored) {
        } finally { try { if (c != null) c.close(); } catch (Throwable ignored) {} }
        String mime = getContentResolver().getType(u);
        if (name == null || name.indexOf('.') < 0) name = "audio" + extFor(mime);
        name = name.replace('/', '_');
        File dir = new File(getCacheDir(), "open");
        dir.mkdirs();
        File[] old = dir.listFiles();
        if (old != null) for (File o : old) o.delete();
        File out = new File(dir, name);
        InputStream is = getContentResolver().openInputStream(u);
        if (is == null) return null;
        FileOutputStream os = new FileOutputStream(out);
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
        } finally {
            try { os.close(); } catch (Throwable ignored) {}
            try { is.close(); } catch (Throwable ignored) {}
        }
        return out;
    }

    static String extFor(String mime) {
        if (mime == null) return ".mp3";
        mime = mime.toLowerCase(Locale.US);
        if (mime.contains("flac")) return ".flac";
        if (mime.contains("wav")) return ".wav";
        if (mime.contains("opus")) return ".opus";
        if (mime.contains("ogg")) return ".ogg";
        if (mime.contains("mp4") || mime.contains("m4a")) return ".m4a";
        if (mime.contains("aac")) return ".aac";
        return ".mp3";
    }

    void playLoop(final int g, int idx, Thread prev) {
    if (prev != null) { try { prev.join(); } catch (Exception e) {} }
    AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    AudioDeviceInfo usb = findUsb();
    AudioTrack t = null;
    String tKey = ""; int tOut = 0, tMode = 16; boolean tBp = false;
    long wtot = 0, headOrigin = 0;
    int errRun = 0; // сколько файлов подряд не удалось проиграть
    try {
      while (g == gen) {
        final List<File> fls = files;
        final List<Track> qs = queue;
        if (idx < 0 || idx >= fls.size()) break;
        cur = idx;
        final Track nowTr = idx < qs.size() ? qs.get(idx) : null;
        File f = fls.get(idx);
        if (nowTr != null) runOnUiThread(new Runnable() { public void run() { showNow(nowTr); } });
        boolean eof = false, err = false;
        long h = Native.open(f.getPath());
        if (h == 0) {
          dacLine = Tx.t("dac_cannot_open") + ": " + f.getName();
          err = true;
        } else {
          try {
            track: {
              long[] inf = Native.info(h);
              if (inf == null) { err = true; break track; }
              int sr = (int) inf[0], ch = (int) inf[1], bits = (int) inf[2];
              if (sr <= 0 || ch < 1 || ch > 2) {
                dacLine = Tx.t("dac_unsupported") + ": " + ch + " ch / " + sr + " Hz";
                err = true;
                break track;
              }
              String key = sr + "/" + ch + "/" + (bits <= 16 ? 16 : bits <= 24 ? 24 : 32) + "/" + bp + "/" + (usb != null);
              if (t == null || !key.equals(tKey)) {
                if (t != null) {
                  drain(t, wtot, headOrigin, g);
                  try { t.release(); } catch (Throwable e) {}
                  if (usb != null) clearBP(aa, usb);
                  t = null;
                }
                if (g != gen) return;
                int outSr = sr, md = 16; boolean bpOk = false;
                if (bp && usb != null) {
                  int[] order = bits <= 16 ? new int[]{16, 24, 32} : bits <= 24 ? new int[]{24, 32} : new int[]{32};
                  for (int m2 : order) { if (setBP(aa, usb, sr, ch, encOf(m2))) { md = m2; bpOk = true; break; } }
                }
                AudioTrack nt = null;
                if (bpOk) { nt = mk(aa, sr, ch, md); if (nt == null) bpOk = false; }
                if (!bpOk) {
                  if (usb != null) clearBP(aa, usb);
                  if (usb != null) { outSr = dacRate(usb); md = 16; }
                  else md = bits <= 16 ? 16 : 0;
                  nt = mk(aa, outSr, ch, md);
                  if (nt == null && md == 0) { md = 16; nt = mk(aa, outSr, ch, md); }
                  if (nt == null && outSr != sr) { outSr = sr; nt = mk(aa, sr, ch, md); }
                }
                if (nt == null) { dacLine = Tx.t("dac_audiotrack") + " " + sr + " Hz / " + bits + " bit"; return; }
                if (usb != null) nt.setPreferredDevice(usb);
                t = nt; tKey = key; tOut = outSr; tMode = md; tBp = bpOk;
                wtot = 0;
                t.play();
                headOrigin = t.getPlaybackHeadPosition();
                String dev = usb != null ? String.valueOf(usb.getProductName()) : Tx.t("dev_phone");
                String bt = tMode == 16 ? "16 BIT" : tMode == 24 ? "24 BIT" : tMode == 32 ? "32 BIT" : "32 BIT FLOAT";
                dacLine = (tBp ? "BIT-PERFECT  " : "") + dev + "  " + bt + "  " + khz(t.getSampleRate());
              }
              if (Native.setOut(h, tOut) != 0) {
                dacLine = Tx.t("dac_resampler") + ": " + f.getName();
                err = true;
                break track;
              }
              Native.setGain(Rg.linear(f.getPath(), rgMode));
              curSr = sr; total = inf[3]; pos = 0;
              if (pendSeekMs >= 0) {
                // сохранённая позиция применяется только к тому треку, для которого она была сохранена
                if (pendSeekPath != null && pendSeekPath.equals(f.getPath())) { seekReq = pendSeekMs * sr / 1000; pos = seekReq; }
                pendSeekMs = -1; pendSeekPath = null;
              }
              // прослушивание засчитываем после 30 секунд или половины трека (что меньше)
              long playedFrames = 0, countAt = 30L * sr;
              if (inf[3] > 0 && inf[3] / 2 < countAt) countAt = inf[3] / 2;
              boolean counted = false;
              final String playPath = nowTr != null ? nowTr.path : f.getPath();
              int fpc = 4096, bps = bpsOf(tMode);
              byte[] buf = new byte[fpc * ch * 4];
              boolean wasPaused = false;
              while (g == gen) {
                if (paused) { if (!wasPaused) { rampDown(t); t.pause(); wasPaused = true; } sl(50); continue; }
                if (wasPaused) { try { t.setVolume(0f); } catch (Throwable e) {} t.play(); rampUp(t); wasPaused = false; }
                long sk = seekReq;
                if (sk >= 0) {
                  seekReq = -1;
                  t.pause(); t.flush();
                  Native.seek(h, sk);
                  wtot = 0; headOrigin = t.getPlaybackHeadPosition();
                  t.play();
                }
                int got = Native.read(h, buf, fpc, tMode);
                if (got < 0) {
                  // ошибка декодера/ресемплера: раньше это выглядело как тихий конец трека
                  Log.e("Bitwise", "Native.read failed: " + f.getPath());
                  dacLine = Tx.t("dac_decode") + ": " + f.getName();
                  err = true;
                  break;
                }
                if (got == 0) { eof = true; break; }
                int n = got * ch * bps;
                try { t.setVolume(fade); } catch (Throwable e) {}
                int w = t.write(ByteBuffer.wrap(buf, 0, n), n, AudioTrack.WRITE_BLOCKING);
                if (w < 0) { Log.e("Bitwise", "AudioTrack.write failed: " + w); break; }
                wtot += got;
                playedFrames += got;
                if (!counted && playedFrames >= countAt) {
                  counted = true;
                  Plays.record(this, playPath);
                }
                pos = Native.pos(h);
              }
              if (!err) errRun = 0;
            }
          } finally {
            Native.close(h);
          }
        }
        if (err) {
          if (g != gen) break;
          if (++errRun > 20) break; // всё подряд не играется — не крутимся вечно
          idx++; // битый файл всегда пропускаем, даже при повторе одного трека
          if (idx >= files.size() && repeat == 1 && !files.isEmpty()) idx = 0;
          continue;
        }
        if (!(eof && g == gen)) break;
        if (sleepEnd) {
          sleepEnd = false;
          int gd = 0;
          while (g == gen && t != null && (t.getPlaybackHeadPosition() - headOrigin) < wtot && gd++ < 400) sl(20);
          paused = true;
        }
        if (reorderTo >= 0) { idx = reorderTo; reorderTo = -1; }
        if (repeat != 2) idx++;
        if (idx >= files.size() && repeat == 1 && !files.isEmpty()) {
          if (shufMode != 0 && !base.isEmpty()) setQueue(shuffled(base, null, shufMode));
          idx = 0;
        }
      }
      if (t != null && g == gen) drain(t, wtot, headOrigin, g);
    } finally {
      if (t != null) { try { t.release(); } catch (Throwable e) {} }
      if (usb != null) clearBP(aa, usb);
    }
  }

}
