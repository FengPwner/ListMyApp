package com.feng.listmyapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ListMyApp 主界面：
 * 1. 首次打开弹出授权说明，同意后自动加载；之后每次启动也自动加载；
 * 2. 顶栏刷新按钮 + 下拉刷新，随时重新读取已安装应用；
 * 3. 「全部 / 系统 / 用户」三个分类页签，支持搜索、全选、多选；
 * 4. 分享格式（纯文本/Java，默认纯文本）与详略（基本/详细，默认基本）；
 * 5. 作者 FengPwner，入口链接 https://github.com/FengPwner。
 */
public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "listmyapp_prefs";
    private static final String KEY_CONSENT = "list_consent";
    private static final String AUTHOR_URL = "https://github.com/FengPwner";

    private final List<AppInfo> allApps = new ArrayList<>();
    private final List<AppInfo> visibleApps = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AppListAdapter adapter;
    private MaterialToolbar toolbar;
    private TabLayout tabs;
    private EditText searchInput;
    private CheckBox selectAllBox;
    private TextView countText;
    private TextView emptyText;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefresh;
    private ChipGroup formatGroup;
    private ChipGroup detailGroup;
    private MaterialButton shareButton;
    private TextView authorFooter;

    private boolean loaded = false;
    private boolean loading = false;
    private boolean syncingSelectAll = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        tabs = findViewById(R.id.tabs);
        searchInput = findViewById(R.id.search_input);
        selectAllBox = findViewById(R.id.select_all_box);
        countText = findViewById(R.id.count_text);
        emptyText = findViewById(R.id.empty_text);
        recyclerView = findViewById(R.id.app_list);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        formatGroup = findViewById(R.id.format_group);
        detailGroup = findViewById(R.id.detail_group);
        shareButton = findViewById(R.id.share_button);
        authorFooter = findViewById(R.id.author_footer);

        toolbar.inflateMenu(R.menu.main_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_refresh) {
                loadApps(true);
                return true;
            }
            if (id == R.id.action_about) {
                showAbout();
                return true;
            }
            return false;
        });

        tabs.addTab(tabs.newTab().setText(R.string.tab_all));
        tabs.addTab(tabs.newTab().setText(R.string.tab_system));
        tabs.addTab(tabs.newTab().setText(R.string.tab_user));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                applyFilter();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        adapter = new AppListAdapter(this::refreshSelectionUi);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        selectAllBox.setOnCheckedChangeListener((v, checked) -> {
            if (syncingSelectAll) {
                return;
            }
            adapter.setAllVisibleSelected(checked);
            refreshSelectionUi();
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applyFilter();
            }
        });

        swipeRefresh.setOnRefreshListener(() -> loadApps(true));
        shareButton.setOnClickListener(v -> shareSelected());
        authorFooter.setOnClickListener(v -> openGitHub());

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_CONSENT, false)) {
            loadApps(false);
        } else {
            showConsentDialog();
        }
    }

    /** 首次打开时的授权说明弹窗，同意后自动加载。 */
    private void showConsentDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.consent_title)
                .setMessage(R.string.consent_message)
                .setCancelable(false)
                .setPositiveButton(R.string.consent_agree, (d, w) -> {
                    getSharedPreferences(PREFS, MODE_PRIVATE)
                            .edit().putBoolean(KEY_CONSENT, true).apply();
                    loadApps(false);
                })
                .setNegativeButton(R.string.consent_deny, (d, w) -> showAuthEmpty())
                .show();
    }

    /** 拒绝授权后的空态，点击可重新授权。 */
    private void showAuthEmpty() {
        swipeRefresh.setRefreshing(false);
        recyclerView.setVisibility(View.GONE);
        emptyText.setVisibility(View.VISIBLE);
        emptyText.setText(R.string.empty_no_auth);
        emptyText.setClickable(true);
        emptyText.setOnClickListener(v -> showConsentDialog());
        countText.setText(R.string.loading);
    }

    /** 后台重新读取全部已安装应用。manual=true 表示用户手动刷新。 */
    private void loadApps(boolean manual) {
        if (loading) {
            swipeRefresh.setRefreshing(false);
            return;
        }
        loading = true;
        emptyText.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(true);

        executor.execute(() -> {
            List<AppInfo> result = queryInstalledApps();
            mainHandler.post(() -> {
                allApps.clear();
                allApps.addAll(result);
                loaded = true;
                loading = false;
                swipeRefresh.setRefreshing(false);
                recyclerView.setVisibility(View.VISIBLE);
                applyFilter();
                if (manual) {
                    Toast.makeText(this, R.string.toast_refreshed, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private List<AppInfo> queryInstalledApps() {
        PackageManager pm = getPackageManager();
        List<AppInfo> result = new ArrayList<>();
        for (PackageInfo pi : pm.getInstalledPackages(0)) {
            ApplicationInfo ai = pi.applicationInfo;
            if (ai == null) {
                continue;
            }
            String label = ai.loadLabel(pm).toString();
            boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                    || (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            Drawable icon = ai.loadIcon(pm);
            result.add(new AppInfo(label, pi.packageName, system, icon));
        }
        Collator collator = Collator.getInstance(Locale.getDefault());
        result.sort((a, b) -> collator.compare(a.label, b.label));
        return result;
    }

    /** 按当前页签（全部/系统/用户）和搜索词过滤列表。 */
    private void applyFilter() {
        if (!loaded) {
            return;
        }
        String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        int tab = tabs.getSelectedTabPosition();

        visibleApps.clear();
        for (AppInfo app : allApps) {
            if (tab == 1 && !app.system) {
                continue;
            }
            if (tab == 2 && app.system) {
                continue;
            }
            if (!query.isEmpty()
                    && !app.label.toLowerCase(Locale.ROOT).contains(query)
                    && !app.packageName.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            visibleApps.add(app);
        }
        adapter.submit(visibleApps);

        emptyText.setVisibility(visibleApps.isEmpty() ? View.VISIBLE : View.GONE);
        emptyText.setText(R.string.empty_no_match);
        emptyText.setOnClickListener(null);
        emptyText.setClickable(false);

        refreshSelectionUi();
    }

    /** 刷新计数、全选框和分享按钮状态。 */
    private void refreshSelectionUi() {
        countText.setText(getString(R.string.count_format,
                visibleApps.size(), allApps.size(), adapter.getSelectedCount()));
        shareButton.setEnabled(adapter.getSelectedCount() > 0);
        syncingSelectAll = true;
        selectAllBox.setChecked(adapter.areAllVisibleSelected());
        syncingSelectAll = false;
    }

    /** 按所选格式与详略生成文本并调起系统分享。 */
    private void shareSelected() {
        List<AppInfo> chosen = new ArrayList<>();
        for (AppInfo app : allApps) {
            if (adapter.getSelectedPackages().contains(app.packageName)) {
                chosen.add(app);
            }
        }
        if (chosen.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_selection, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean javaMode = formatGroup.getCheckedChipId() == R.id.chip_java;
        boolean detailed = detailGroup.getCheckedChipId() == R.id.chip_full;
        String text = ShareFormatter.format(chosen, javaMode, detailed);

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject));
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser_title)));
    }

    /** 关于弹窗：版本、简介、作者 FengPwner 及 GitHub 入口。 */
    private void showAbout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.about_open_github, (d, w) -> openGitHub())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openGitHub() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(AUTHOR_URL)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.toast_no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}