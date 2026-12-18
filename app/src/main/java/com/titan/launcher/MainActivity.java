package com.titan.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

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
    private static final String PREVIOUS_PACKAGE = "com.titan.launcher";
    private static final String[][] PINNED_ALIASES = {
            {"phone", "telephone", "teléfono", "telefono", "dialer", "calls",
                    "com.android.dialer", "com.android.phone"},
            {"messages", "message", "mensaj", "sms", "bbm", "com.android.mms",
                    "com.google.android.apps.messaging"},
            {"camera", "cámara", "camara", "com.android.camera"},
            {"chrome", "com.android.chrome"}
    };
    private final List<LauncherApp> allApps = new ArrayList<>();
    private LinearLayout appGrid;
    private LinearLayout pageControls;
    private TextView pageIndicator;
    private TextView emptyMessage;
    private EditText searchField;
    private TextView clock;
    private TextView batteryLevel;
    private int currentPage;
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
        searchField.setInputType(InputType.TYPE_CLASS_TEXT);
        searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchField.setTextSize(14);
        searchField.setHint("Buscar aplicaciones");
        searchField.setHintTextColor(Color.rgb(100, 105, 110));
        searchField.setTextColor(Color.rgb(32, 36, 40));
        searchField.setPadding(dp(10), 0, dp(6), 0);
        searchField.setBackgroundColor(Color.TRANSPARENT);
        searchBar.addView(searchField, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1));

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

        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        searchParams.topMargin = dp(18);
        page.addView(searchBar, searchParams);

        LinearLayout appArea = new LinearLayout(this);
        appArea.setOrientation(LinearLayout.VERTICAL);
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

        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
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
                return false;
            }
        });

        screen.addView(page, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(screen);
    }

    private void loadApps() {
        PackageManager packageManager = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> results = packageManager.queryIntentActivities(query, 0);
        Map<String, LauncherApp> uniqueApps = new LinkedHashMap<>();

        for (ResolveInfo result : results) {
            if (result.activityInfo == null) {
                continue;
            }
            CharSequence label = result.loadLabel(packageManager);
            LauncherApp app = new LauncherApp(
                    label == null ? result.activityInfo.packageName : label.toString(),
                    result.activityInfo.packageName,
                    result.loadIcon(packageManager));
            if (!app.packageName.equals(getPackageName())
                    && !app.packageName.equals(PREVIOUS_PACKAGE)
                    && !uniqueApps.containsKey(app.packageName)) {
                uniqueApps.put(app.packageName, app);
            }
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
        List<LauncherApp> pinnedApps = new ArrayList<>();
        for (int index = 0; index < PINNED_ALIASES.length; index++) {
            for (LauncherApp app : discoveredApps) {
                if (matchesAny(app.label.toLowerCase(Locale.getDefault()), PINNED_ALIASES[index])
                        || matchesAny(app.packageName.toLowerCase(Locale.getDefault()),
                        PINNED_ALIASES[index])) {
                    if (!pinnedApps.contains(app)) {
                        pinnedApps.add(app);
                    }
                    break;
                }
            }
        }
        allApps.addAll(pinnedApps);
        for (LauncherApp app : discoveredApps) {
            if (!allApps.contains(app)) {
                allApps.add(app);
            }
        }
        currentPage = 0;
        renderApps(searchField == null ? "" : searchField.getText().toString());
    }

    private void renderApps(String filter) {
        if (appGrid == null) {
            return;
        }
        appGrid.removeAllViews();
        String normalizedFilter = filter.trim().toLowerCase(Locale.getDefault());
        List<LauncherApp> filteredApps = new ArrayList<>();
        for (LauncherApp app : allApps) {
            if (app.label.toLowerCase(Locale.getDefault()).contains(normalizedFilter)
                    || app.packageName.toLowerCase(Locale.getDefault()).contains(normalizedFilter)) {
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
        emptyMessage.setText(normalizedFilter.length() > 0
                ? "No se encontraron aplicaciones"
                : "No hay aplicaciones disponibles");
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
        String normalizedFilter = filter.trim().toLowerCase(Locale.getDefault());
        List<LauncherApp> filteredApps = new ArrayList<>();
        for (LauncherApp app : allApps) {
            if (app.label.toLowerCase(Locale.getDefault()).contains(normalizedFilter)
                    || app.packageName.toLowerCase(Locale.getDefault()).contains(normalizedFilter)) {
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

    private boolean matchesAny(String value, String[] candidates) {
        for (String candidate : candidates) {
            if (value.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private void launchApp(LauncherApp app) {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (launchIntent != null) {
            startActivity(launchIntent);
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
        final android.graphics.drawable.Drawable icon;

        LauncherApp(String label, String packageName, android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }
}
