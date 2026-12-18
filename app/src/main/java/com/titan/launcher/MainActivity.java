package com.titan.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(17, 24, 32);
    private static final int WHITE = Color.WHITE;

    private final List<LauncherApp> homeApps = new ArrayList<>();
    private GridLayout appGrid;
    private TextView emptyMessage;
    private EditText searchField;
    private TextView clock;
    private TextView batteryLevel;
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
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(BACKGROUND);
            getWindow().setNavigationBarColor(BACKGROUND);
        }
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
        searchMark.setText("G");
        searchMark.setTextColor(Color.rgb(66, 133, 244));
        searchMark.setTextSize(18);
        searchMark.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        searchBar.addView(searchMark);

        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(14);
        searchField.setHint("Buscar aplicaciones");
        searchField.setHintTextColor(Color.rgb(100, 105, 110));
        searchField.setTextColor(Color.rgb(32, 36, 40));
        searchField.setPadding(dp(10), 0, dp(6), 0);
        searchField.setBackgroundColor(Color.TRANSPARENT);
        searchBar.addView(searchField, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1));

        TextView microphone = new TextView(this);
        microphone.setText("●");
        microphone.setTextColor(Color.rgb(55, 60, 65));
        microphone.setTextSize(13);
        searchBar.addView(microphone);

        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        searchParams.topMargin = dp(34);
        page.addView(searchBar, searchParams);

        FrameLayout appArea = new FrameLayout(this);
        appGrid = new GridLayout(this);
        appGrid.setColumnCount(4);
        FrameLayout.LayoutParams gridParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        appArea.addView(appGrid, gridParams);

        emptyMessage = new TextView(this);
        emptyMessage.setTextColor(WHITE);
        emptyMessage.setTextSize(13);
        emptyMessage.setGravity(Gravity.CENTER);
        emptyMessage.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        emptyMessage.setVisibility(View.GONE);
        appArea.addView(emptyMessage, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        page.addView(appArea, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                renderApps(value.toString());
            }

            @Override
            public void afterTextChanged(Editable value) { }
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
        List<LauncherApp> discoveredApps = new ArrayList<>();

        for (ResolveInfo result : results) {
            CharSequence label = result.loadLabel(packageManager);
            discoveredApps.add(new LauncherApp(
                    label == null ? result.activityInfo.packageName : label.toString(),
                    result.activityInfo.packageName,
                    result.loadIcon(packageManager)));
        }
        Collections.sort(discoveredApps, new Comparator<LauncherApp>() {
            @Override
            public int compare(LauncherApp first, LauncherApp second) {
                return first.label.toLowerCase(Locale.getDefault())
                        .compareTo(second.label.toLowerCase(Locale.getDefault()));
            }
        });

        homeApps.clear();
        String[][] requestedApps = {
                {"phone", "telephone", "teléfono", "telefono", "dialer", "calls",
                        "com.android.dialer", "com.android.phone"},
                {"messages", "message", "mensaj", "sms", "bbm", "com.android.mms",
                        "com.google.android.apps.messaging"},
                {"camera", "cámara", "camara", "com.android.camera"},
                {"chrome", "com.android.chrome"}
        };
        int[] requestedIconIds = {
                R.drawable.android17_phone,
                R.drawable.android17_messages,
                R.drawable.android17_camera,
                R.drawable.android17_chrome
        };
        for (int index = 0; index < requestedApps.length; index++) {
            String[] aliases = requestedApps[index];
            for (LauncherApp app : discoveredApps) {
                if (matchesAny(app.label.toLowerCase(Locale.getDefault()), aliases)
                        || matchesAny(app.packageName.toLowerCase(Locale.getDefault()), aliases)) {
                    homeApps.add(new LauncherApp(app.label, app.packageName,
                            getResources().getDrawable(requestedIconIds[index])));
                    break;
                }
            }
        }
        renderApps(searchField == null ? "" : searchField.getText().toString());
    }

    private void renderApps(String filter) {
        if (appGrid == null) {
            return;
        }
        appGrid.removeAllViews();
        String normalizedFilter = filter.trim().toLowerCase(Locale.getDefault());
        int shown = 0;
        for (LauncherApp app : homeApps) {
            if (!app.label.toLowerCase(Locale.getDefault()).contains(normalizedFilter)) {
                continue;
            }
            appGrid.addView(createAppTile(app), createTileParams());
            shown++;
        }
        emptyMessage.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
        emptyMessage.setText(homeApps.isEmpty()
                ? "Instala las apps de llamada, mensajes, cámara y Chrome"
                : "Sin resultados");
    }

    private View createAppTile(LauncherApp app) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(3), dp(4), dp(3), dp(5));
        tile.setBackground(selectableBackground());
        tile.setFocusable(true);
        tile.setContentDescription(app.label);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(42), dp(42));
        tile.addView(icon, iconParams);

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

        tile.setOnClickListener(view -> launchApp(app));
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
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launchIntent);
        }
    }

    private GridLayout.LayoutParams createTileParams() {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = GridLayout.LayoutParams.WRAP_CONTENT;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        return params;
    }

    private android.graphics.drawable.Drawable selectableBackground() {
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        return getResources().getDrawable(value.resourceId);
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
