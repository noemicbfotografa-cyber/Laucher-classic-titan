package com.titan.launcher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.inputmethod.InputMethodManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int WHITE = Color.WHITE;
    private static final int APPS_PER_PAGE = 6;
    private static final String[] PREVIOUS_PACKAGES = {
            "com.titan.launcher",
            "com.titan.classiclauncher",
            "com.titan.classiclauncher.v15",
            "com.titan.classiclauncher.v16",
            "com.titan.classiclauncher.v17",
            "com.titan.classiclauncher.v18"
    };
    private static final String[][] PINNED_ALIASES = {
            {"phone", "telephone", "teléfono", "telefono", "dialer", "calls",
                    "com.android.dialer", "com.android.phone"},
            {"messages", "message", "mensaj", "messaging", "sms", "bbm", "com.android.mms",
                    "com.android.messaging", "com.google.android.apps.messaging"},
            {"camera", "cámara", "camara", "com.android.camera", "com.android.camera2"},
            {"chrome", "com.android.chrome", "com.google.android.apps.chrome"}
    };
    private final List<LauncherApp> allApps = new ArrayList<>();
    private final List<LauncherApp> dockApps = new ArrayList<>();
    private LinearLayout appGrid;
    private LinearLayout appArea;
    private LinearLayout pageControls;
    private TextView pageIndicator;
    private TextView emptyMessage;
    private TextView appsButton;
    private EditText searchField;
    private TextView clock;
    private TextView batteryLevel;
    private int currentPage;
    private boolean appDrawerOpen;
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            if (clock != null) {
                clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
                clockHandler.postDelayed(this, 30_000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildHomeScreen();
        loadApps();
        updateBatteryLevel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        clockHandler.removeCallbacks(clockTick);
        clockTick.run();
        updateBatteryLevel();
        if (appGrid != null) {
            loadApps();
        }
    }

    @Override
    protected void onPause() {
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (searchField != null && searchField.hasFocus()) {
            return super.onKeyDown(keyCode, event);
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            return changePage(1) || super.onKeyDown(keyCode, event);
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            return changePage(-1) || super.onKeyDown(keyCode, event);
        }
        return super.onKeyDown(keyCode, event);
    }

    private void buildHomeScreen() {
        FrameLayout screen = new FrameLayout(this);
        ImageView wallpaper = new ImageView(this);
        wallpaper.setImageResource(R.drawable.titan2_wallpaper);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        screen.addView(wallpaper, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        View shade = new View(this);
        shade.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x22000000, 0x00000000, 0x1A000000, 0x44000000}));
        screen.addView(shade, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(14), dp(12), dp(14), dp(8));

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setOrientation(LinearLayout.HORIZONTAL);

        clock = new TextView(this);
        clock.setTextColor(WHITE);
        clock.setTextSize(13);
        clock.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        clock.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        status.addView(clock, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        batteryLevel = new TextView(this);
        batteryLevel.setTextColor(WHITE);
        batteryLevel.setTextSize(10);
        batteryLevel.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        status.addView(batteryLevel);
        page.addView(status);

        LinearLayout searchBar = new LinearLayout(this);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setPadding(dp(13), 0, dp(13), 0);
        searchBar.setBackground(roundRect(0xF7FFFFFF, dp(22)));

        TextView searchMark = new TextView(this);
        searchMark.setText("⌕");
        searchMark.setTextColor(Color.rgb(75, 85, 95));
        searchMark.setTextSize(22);
        searchBar.addView(searchMark);

        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        searchField.setTextSize(14);
        searchField.setFocusable(true);
        searchField.setFocusableInTouchMode(true);
        searchField.setHint("Buscar aplicaciones");
        searchField.setHintTextColor(Color.rgb(100, 105, 110));
        searchField.setTextColor(Color.rgb(32, 36, 40));
        searchField.setPadding(dp(10), 0, dp(6), 0);
        searchField.setBackgroundColor(Color.TRANSPARENT);
        searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchBar.addView(searchField, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1));
        searchBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                focusSearchField();
            }
        });
        searchField.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean hasFocus) {
                if (hasFocus) {
                    showSearchKeyboard();
                }
            }
        });
        searchMark.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                focusSearchField();
            }
        });

        final TextView clearSearch = new TextView(this);
        clearSearch.setText("×");
        clearSearch.setTextColor(Color.rgb(80, 85, 90));
        clearSearch.setTextSize(22);
        clearSearch.setGravity(Gravity.CENTER);
        clearSearch.setVisibility(View.GONE);
        clearSearch.setFocusable(true);
        clearSearch.setContentDescription("Borrar búsqueda");
        clearSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                searchField.setText("");
            }
        });
        searchBar.addView(clearSearch, new LinearLayout.LayoutParams(dp(28), dp(40)));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                0, dp(42), 1);
        searchParams.topMargin = dp(18);
        searchRow.addView(searchBar, searchParams);

        appsButton = new TextView(this);
        appsButton.setText("Apps");
        appsButton.setTextColor(WHITE);
        appsButton.setTextSize(12);
        appsButton.setGravity(Gravity.CENTER);
        appsButton.setFocusable(true);
        appsButton.setClickable(true);
        appsButton.setContentDescription("Mostrar todas las aplicaciones");
        appsButton.setBackground(roundRect(0x77313A42, dp(18)));
        LinearLayout.LayoutParams appsButtonParams = new LinearLayout.LayoutParams(dp(72), dp(42));
        appsButtonParams.leftMargin = dp(7);
        appsButtonParams.topMargin = dp(18);
        searchRow.addView(appsButton, appsButtonParams);
        page.addView(searchRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(60)));

        appsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!appDrawerOpen) {
                    searchField.setText("");
                    appDrawerOpen = true;
                    searchField.clearFocus();
                    hideSearchKeyboard();
                    appsButton.setText("Cerrar");
                    appsButton.setContentDescription("Cerrar todas las aplicaciones");
                } else {
                    appDrawerOpen = false;
                    appsButton.setText("Apps");
                    appsButton.setContentDescription("Mostrar todas las aplicaciones");
                }
                currentPage = 0;
                renderApps(searchField.getText().toString());
            }
        });

        appArea = new LinearLayout(this);
        appArea.setOrientation(LinearLayout.VERTICAL);
        appArea.setVisibility(View.GONE);
        appGrid = new LinearLayout(this);
        appGrid.setOrientation(LinearLayout.VERTICAL);
        appArea.addView(appGrid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        emptyMessage = new TextView(this);
        emptyMessage.setTextColor(WHITE);
        emptyMessage.setTextSize(13);
        emptyMessage.setGravity(Gravity.CENTER);
        emptyMessage.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        emptyMessage.setVisibility(View.GONE);
        appArea.addView(emptyMessage, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        pageControls = new LinearLayout(this);
        pageControls.setGravity(Gravity.CENTER);
        pageControls.setOrientation(LinearLayout.HORIZONTAL);
        pageControls.setPadding(dp(20), dp(3), dp(20), dp(3));
        pageControls.setBackground(roundRect(0x77313A42, dp(18)));
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        controlsParams.topMargin = dp(6);
        appArea.addView(pageControls, controlsParams);
        page.addView(appArea, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setPadding(dp(6), dp(5), dp(6), dp(5));
        dock.setBackground(roundRect(0xCC20252B, dp(18)));
        LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(88));
        dockParams.topMargin = dp(6);
        page.addView(dock, dockParams);
        for (int index = 0; index < 4; index++) {
            dock.addView(createDockTile(index), new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }

        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                appDrawerOpen = false;
                appsButton.setText("Apps");
                appsButton.setContentDescription("Mostrar todas las aplicaciones");
                currentPage = 0;
                clearSearch.setVisibility(value.length() == 0 ? View.GONE : View.VISIBLE);
                renderApps(value.toString());
            }

            @Override
            public void afterTextChanged(Editable value) { }
        });
        searchField.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView view, int actionId, KeyEvent event) {
                renderApps(searchField.getText().toString());
                return true;
            }
        });

        screen.addView(page, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        final FrameLayout content = new FrameLayout(this);
        content.addView(screen, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        content.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                boolean landscape = getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE;
                screen.setRotation(landscape ? 90f : 0f);
            }
        });
        setContentView(content);
    }

    private void loadApps() {
        PackageManager packageManager = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> results = packageManager.queryIntentActivities(query, 0);
        Map<String, LauncherApp> uniqueApps = new LinkedHashMap<>();

        for (ResolveInfo result : results) {
            LauncherApp app = createLauncherApp(result);
            if (app == null) {
                continue;
            }
            if (!isLauncherPackage(app.packageName)
                    && !uniqueApps.containsKey(app.packageName)) {
                uniqueApps.put(app.packageName, app);
            }
        }

        for (android.content.pm.ApplicationInfo installed
                : packageManager.getInstalledApplications(0)) {
            if (isLauncherPackage(installed.packageName)
                    || uniqueApps.containsKey(installed.packageName)) {
                continue;
            }
            Intent launchIntent = packageManager.getLaunchIntentForPackage(installed.packageName);
            if (launchIntent == null || launchIntent.getComponent() == null) {
                continue;
            }
            CharSequence label = packageManager.getApplicationLabel(installed);
            uniqueApps.put(installed.packageName, new LauncherApp(
                    label == null ? installed.packageName : label.toString(),
                    installed.packageName,
                    launchIntent.getComponent().getClassName(),
                    packageManager.getApplicationIcon(installed)));
        }
        List<LauncherApp> discoveredApps = new ArrayList<>(uniqueApps.values());
        Collections.sort(discoveredApps, new Comparator<LauncherApp>() {
            @Override
            public int compare(LauncherApp first, LauncherApp second) {
                return first.label.toLowerCase(Locale.getDefault())
                        .compareTo(second.label.toLowerCase(Locale.getDefault()));
            }
        });

        allApps.clear();
        allApps.addAll(discoveredApps);
        dockApps.clear();
        for (int index = 0; index < PINNED_ALIASES.length; index++) {
            LauncherApp pinnedApp = null;
            for (LauncherApp app : discoveredApps) {
                if (matchesAny(normalizeSearchText(app.label), PINNED_ALIASES[index])
                        || matchesAny(normalizeSearchText(app.packageName),
                        PINNED_ALIASES[index])) {
                    pinnedApp = app;
                    break;
                }
            }
            dockApps.add(pinnedApp);
        }
        currentPage = 0;
        renderApps(searchField == null ? "" : searchField.getText().toString());
    }

    private void renderApps(String filter) {
        if (appGrid == null) {
            return;
        }
        appGrid.removeAllViews();
        String normalizedFilter = normalizeSearchText(filter);
        if (normalizedFilter.isEmpty() && !appDrawerOpen) {
            appArea.setVisibility(View.GONE);
            return;
        }
        appArea.setVisibility(View.VISIBLE);
        List<LauncherApp> filteredApps = new ArrayList<>();
        for (LauncherApp app : allApps) {
            if (!isDockApp(app)
                    && (normalizedFilter.isEmpty() || matchesSearch(app, normalizedFilter))) {
                filteredApps.add(app);
            }
        }

        int pageCount = Math.max(1, (filteredApps.size() + APPS_PER_PAGE - 1) / APPS_PER_PAGE);
        if (currentPage >= pageCount) {
            currentPage = pageCount - 1;
        }
        int start = currentPage * APPS_PER_PAGE;
        int end = Math.min(start + APPS_PER_PAGE, filteredApps.size());

        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            row.setOrientation(LinearLayout.HORIZONTAL);
            appGrid.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

            for (int column = 0; column < 3; column++) {
                int appIndex = start + rowIndex * 3 + column;
                if (appIndex < end) {
                    row.addView(createAppTile(filteredApps.get(appIndex)),
                            new LinearLayout.LayoutParams(0,
                                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
                } else {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.MATCH_PARENT, 1));
                }
            }
        }

        emptyMessage.setVisibility(filteredApps.isEmpty() ? View.VISIBLE : View.GONE);
        emptyMessage.setText(normalizedFilter.isEmpty()
                ? "No hay más aplicaciones"
                : "No se encontraron aplicaciones");
        pageControls.setVisibility(filteredApps.size() > APPS_PER_PAGE ? View.VISIBLE : View.GONE);
        renderPageControls(pageCount);
    }

    private void renderPageControls(int pageCount) {
        pageControls.removeAllViews();
        TextView previous = createPageButton("‹", "Página anterior");
        previous.setEnabled(currentPage > 0);
        previous.setAlpha(currentPage > 0 ? 1f : 0.4f);
        previous.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                changePage(-1);
            }
        });
        pageControls.addView(previous, new LinearLayout.LayoutParams(dp(48),
                LinearLayout.LayoutParams.MATCH_PARENT));

        pageIndicator = new TextView(this);
        pageIndicator.setText((currentPage + 1) + " / " + pageCount);
        pageIndicator.setTextColor(WHITE);
        pageIndicator.setTextSize(12);
        pageIndicator.setGravity(Gravity.CENTER);
        pageControls.addView(pageIndicator, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1));

        TextView next = createPageButton("›", "Página siguiente");
        next.setEnabled(currentPage + 1 < pageCount);
        next.setAlpha(currentPage + 1 < pageCount ? 1f : 0.4f);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                changePage(1);
            }
        });
        pageControls.addView(next, new LinearLayout.LayoutParams(dp(48),
                LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private TextView createPageButton(String symbol, String description) {
        TextView button = new TextView(this);
        button.setText(symbol);
        button.setTextColor(WHITE);
        button.setTextSize(25);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setClickable(true);
        button.setContentDescription(description);
        return button;
    }

    private boolean changePage(int offset) {
        if (searchField == null) {
            return false;
        }
        List<LauncherApp> filteredApps = getFilteredApps(searchField.getText().toString());
        int pageCount = Math.max(1, (filteredApps.size() + APPS_PER_PAGE - 1) / APPS_PER_PAGE);
        int nextPage = currentPage + offset;
        if (nextPage < 0 || nextPage >= pageCount) {
            return false;
        }
        currentPage = nextPage;
        renderApps(searchField.getText().toString());
        return true;
    }

    private List<LauncherApp> getFilteredApps(String filter) {
        String normalizedFilter = normalizeSearchText(filter);
        List<LauncherApp> filteredApps = new ArrayList<>();
        for (LauncherApp app : allApps) {
            if (!isDockApp(app) && matchesSearch(app, normalizedFilter)) {
                filteredApps.add(app);
            }
        }
        return filteredApps;
    }

    private View createAppTile(final LauncherApp app) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(3), dp(4), dp(3), dp(5));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(app.label);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView label = new TextView(this);
        label.setText(app.label);
        label.setTextColor(WHITE);
        label.setTextSize(10);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30));
        labelParams.topMargin = dp(4);
        tile.addView(label, labelParams);

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                launchApp(app);
            }
        });
        return tile;
    }

    private View createDockTile(final int index) {
        final String[] labels = {"Teléfono", "Mensajes", "Cámara", "Chrome"};
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(labels[index]);

        tile.addView(new DockIconView(index), new LinearLayout.LayoutParams(dp(46), dp(46)));

        TextView label = new TextView(this);
        label.setText(labels[index]);
        label.setTextColor(WHITE);
        label.setTextSize(9);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        tile.addView(label, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(20)));

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                launchDockApp(index, findDockApp(index));
            }
        });
        return tile;
    }

    private final class DockIconView extends View {
        private final int index;
        private final android.graphics.Paint paint =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF bounds = new android.graphics.RectF();

        DockIconView(int index) {
            super(MainActivity.this);
            this.index = index;
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float scale = Math.min(getWidth(), getHeight()) / 100f;
            canvas.save();
            canvas.scale(scale, scale);
            switch (index) {
                case 0:
                    drawPhoneIcon(canvas);
                    break;
                case 1:
                    drawMessagesIcon(canvas);
                    break;
                case 2:
                    drawCameraIcon(canvas);
                    break;
                default:
                    drawChromeIcon(canvas);
                    break;
            }
            canvas.restore();
        }

        private void drawPhoneIcon(android.graphics.Canvas canvas) {
            drawBackground(canvas, Color.rgb(26, 115, 232));
            paint.setColor(WHITE);
            android.graphics.Path handset = new android.graphics.Path();
            handset.moveTo(29, 21);
            handset.quadTo(24, 19, 21, 25);
            handset.lineTo(17, 33);
            handset.quadTo(15, 37, 18, 43);
            handset.quadTo(31, 67, 57, 81);
            handset.quadTo(63, 84, 67, 81);
            handset.lineTo(75, 76);
            handset.quadTo(80, 72, 76, 67);
            handset.lineTo(65, 56);
            handset.quadTo(62, 53, 58, 56);
            handset.lineTo(51, 61);
            handset.quadTo(40, 55, 35, 44);
            handset.lineTo(40, 37);
            handset.quadTo(43, 33, 39, 29);
            handset.close();
            canvas.drawPath(handset, paint);
        }

        private void drawMessagesIcon(android.graphics.Canvas canvas) {
            drawBackground(canvas, Color.rgb(11, 87, 208));
            paint.setColor(WHITE);
            bounds.set(16, 22, 84, 69);
            canvas.drawRoundRect(bounds, 15, 15, paint);
            android.graphics.Path tail = new android.graphics.Path();
            tail.moveTo(25, 62);
            tail.lineTo(18, 82);
            tail.lineTo(42, 67);
            tail.close();
            canvas.drawPath(tail, paint);
            paint.setColor(Color.rgb(11, 87, 208));
            for (int x : new int[]{36, 50, 64}) {
                canvas.drawCircle(x, 45, 3.2f, paint);
            }
        }

        private void drawCameraIcon(android.graphics.Canvas canvas) {
            drawBackground(canvas, Color.rgb(232, 240, 254));
            paint.setColor(Color.rgb(60, 64, 67));
            bounds.set(13, 30, 87, 78);
            canvas.drawRoundRect(bounds, 10, 10, paint);
            bounds.set(31, 23, 55, 34);
            canvas.drawRoundRect(bounds, 4, 4, paint);
            paint.setColor(Color.rgb(154, 160, 166));
            canvas.drawCircle(51, 55, 20, paint);
            paint.setColor(Color.rgb(26, 115, 232));
            canvas.drawCircle(51, 55, 15, paint);
            paint.setColor(Color.rgb(210, 227, 252));
            canvas.drawCircle(51, 55, 7, paint);
            paint.setColor(Color.rgb(251, 188, 4));
            canvas.drawCircle(24, 40, 3, paint);
        }

        private void drawChromeIcon(android.graphics.Canvas canvas) {
            drawBackground(canvas, WHITE);
            bounds.set(8, 8, 92, 92);
            paint.setColor(Color.rgb(52, 168, 83));
            canvas.drawArc(bounds, -30, 120, true, paint);
            paint.setColor(Color.rgb(251, 188, 4));
            canvas.drawArc(bounds, 90, 120, true, paint);
            paint.setColor(Color.rgb(234, 67, 53));
            canvas.drawArc(bounds, 210, 120, true, paint);
            paint.setColor(WHITE);
            canvas.drawCircle(50, 50, 22, paint);
            paint.setColor(Color.rgb(66, 133, 244));
            canvas.drawCircle(50, 50, 18, paint);
        }

        private void drawBackground(android.graphics.Canvas canvas, int color) {
            paint.setColor(color);
            bounds.set(4, 4, 96, 96);
            canvas.drawRoundRect(bounds, 27, 27, paint);
        }
    }

    private LauncherApp findDockApp(int index) {
        if (index >= 0 && index < dockApps.size()) {
            return dockApps.get(index);
        }
        return null;
    }

    private boolean isDockApp(LauncherApp app) {
        for (LauncherApp dockApp : dockApps) {
            if (dockApp != null && dockApp.packageName.equals(app.packageName)) {
                return true;
            }
        }
        return false;
    }

    private boolean isLauncherPackage(String packageName) {
        if (packageName.equals(getPackageName())) {
            return true;
        }
        for (String previousPackage : PREVIOUS_PACKAGES) {
            if (packageName.equals(previousPackage)) {
                return true;
            }
        }
        return false;
    }

    private void launchDockApp(int index, LauncherApp app) {
        if (app != null && launchApp(app)) {
            return;
        }

        switch (index) {
            case 0:
                if (tryLaunch(new Intent(Intent.ACTION_DIAL))) {
                    return;
                }
                break;
            case 1:
                Intent messaging = new Intent(Intent.ACTION_MAIN);
                messaging.addCategory("android.intent.category.APP_MESSAGING");
                if (tryLaunch(messaging) || tryLaunch(new Intent(Intent.ACTION_SENDTO,
                        Uri.parse("smsto:")))) {
                    return;
                }
                break;
            case 2:
                Intent camera = new Intent(Intent.ACTION_MAIN);
                camera.addCategory("android.intent.category.APP_CAMERA");
                if (tryLaunch(camera)
                        || tryLaunch(new Intent("android.media.action.IMAGE_CAPTURE"))) {
                    return;
                }
                break;
            case 3: {
                String[] browserPackages = {"com.android.chrome",
                        "com.google.android.apps.chrome", "com.chrome.beta"};
                for (String packageName : browserPackages) {
                    Intent browser = getPackageManager().getLaunchIntentForPackage(packageName);
                    if (tryLaunch(browser)) {
                        return;
                    }
                }
                if (tryLaunch(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))) {
                    return;
                }
                break;
            }
            default:
                return;
        }
        String[] labels = {"Teléfono", "Mensajes", "Cámara", "Chrome"};
        Toast.makeText(this, labels[index] + " no está disponible en Android", Toast.LENGTH_LONG).show();
    }

    private boolean tryLaunch(Intent intent) {
        if (intent == null) {
            return false;
        }
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException ignored) {
            return false;
        }
    }

    private boolean matchesAny(String value, String[] candidates) {
        for (String candidate : candidates) {
            if (value.contains(normalizeSearchText(candidate))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesSearch(LauncherApp app, String normalizedFilter) {
        return normalizeSearchText(app.label).contains(normalizedFilter)
                || normalizeSearchText(app.packageName).contains(normalizedFilter);
    }

    private String normalizeSearchText(String value) {
        String decomposed = Normalizer.normalize(value.trim().toLowerCase(Locale.getDefault()),
                Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private LauncherApp createLauncherApp(ResolveInfo result) {
        if (result.activityInfo == null) {
            return null;
        }
        CharSequence label = result.loadLabel(getPackageManager());
        return new LauncherApp(
                label == null ? result.activityInfo.packageName : label.toString(),
                result.activityInfo.packageName,
                result.activityInfo.name,
                result.loadIcon(getPackageManager()));
    }

    private boolean launchApp(LauncherApp app) {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (tryLaunch(launchIntent)) {
            return true;
        }
        if (app.activityName != null) {
            launchIntent = new Intent(Intent.ACTION_MAIN);
            launchIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            launchIntent.setClassName(app.packageName, app.activityName);
        }
        if (tryLaunch(launchIntent)) {
            return true;
        }
        Toast.makeText(this, "No se puede abrir " + app.label, Toast.LENGTH_SHORT).show();
        return false;
    }

    private void focusSearchField() {
        searchField.requestFocus();
        showSearchKeyboard();
    }

    private void showSearchKeyboard() {
        searchField.post(new Runnable() {
            @Override
            public void run() {
                if (!searchField.hasFocus()) {
                    return;
                }
                InputMethodManager inputMethodManager =
                        (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (inputMethodManager != null) {
                    inputMethodManager.showSoftInput(searchField,
                            InputMethodManager.SHOW_IMPLICIT);
                }
            }
        });
    }

    private void hideSearchKeyboard() {
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
        }
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        return shape;
    }

    private void updateBatteryLevel() {
        if (batteryLevel == null) {
            return;
        }
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery != null) {
            int level = battery.getIntExtra("level", -1);
            int scale = battery.getIntExtra("scale", -1);
            if (level >= 0 && scale > 0) {
                batteryLevel.setText("▰ " + (level * 100 / scale) + "%");
            }
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class LauncherApp {
        final String label;
        final String packageName;
        final String activityName;
        final android.graphics.drawable.Drawable icon;

        LauncherApp(String label, String packageName, String activityName,
                    android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.activityName = activityName;
            this.icon = icon;
        }
    }
}
