/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.homepage;

import static com.android.settings.search.actionbar.SearchMenuController.NEED_SEARCH_ICON_IN_ACTION_BAR;
import static com.android.settingslib.search.SearchIndexable.MOBILE;

import android.app.Activity;
import android.app.Application;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.provider.SearchIndexableResource;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;
import androidx.window.embedding.ActivityEmbeddingController;

import com.android.settings.R;
import com.android.settings.SettingsActivity;
import com.android.settings.activityembedding.ActivityEmbeddingRulesController;
import com.android.settings.activityembedding.ActivityEmbeddingUtils;
import com.android.settings.core.RoundCornerPreferenceAdapter;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.overlay.SupportFeatureProvider;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.support.SupportPreferenceController;
import com.android.settings.utils.ContextUtilsKt;
import com.android.settings.utils.DesktopSettingsUtils;
import com.android.settings.widget.HomepagePreference;
import com.android.settings.widget.HomepagePreferenceLayoutHelper.HomepagePreferenceLayout;
import com.android.settingslib.core.instrumentation.Instrumentable;
import com.android.settingslib.drawer.Tile;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.AdaptiveIcon;
import com.android.settingslib.widget.SettingsThemeHelper;

import java.util.List;
import java.util.Random;

@SearchIndexable(forTarget = MOBILE)
public class TopLevelSettings extends DashboardFragment implements SplitLayoutListener,
        PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    private static final String TAG = "TopLevelSettings";
    private static final String KEY_ZEROONE = "top_level_zeroone";
    private static final String SAVED_HIGHLIGHT_MIXIN = "highlight_mixin";

    @VisibleForTesting
    static final String PREF_KEY_SUPPORT = "top_level_support";

    private boolean mIsEmbeddingActivityEnabled;
    private TopLevelHighlightMixin mHighlightMixin;
    private int mPaddingHorizontal;
    private boolean mScrollNeeded = true;
    private boolean mFirstStarted = true;
    private ActivityEmbeddingController mActivityEmbeddingController;

    @Nullable
    private Activity mCurrentSecondaryPaneActivity;

    private final Application.ActivityLifecycleCallbacks mActivityLifecycleCallbacks =
            new Application.ActivityLifecycleCallbacks() {
                @Override
                public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                    if (activity == getActivity() || activity == null) {
                        return;
                    }

                    // In a multi-window environment, multiple Settings instances can exist.
                    // We only want to track secondary pane activities that belong to the same
                    // task (taskId) as this TopLevelSettings fragment, avoiding cross-talk.
                    if (activity.getTaskId() == getActivity().getTaskId()) {
                        mCurrentSecondaryPaneActivity = activity;
                    }
                }

                @Override
                public void onActivityStarted(Activity activity) {}

                @Override
                public void onActivityResumed(Activity activity) {}

                @Override
                public void onActivityPaused(Activity activity) {}

                @Override
                public void onActivityStopped(Activity activity) {}

                @Override
                public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}

                @Override
                public void onActivityDestroyed(Activity activity) {
                    if (mCurrentSecondaryPaneActivity == activity) {
                        mCurrentSecondaryPaneActivity = null;
                    }
                }
            };

    private int mIconStyle;
    private int mNormalColor;
    private int mAccentColor;

    public TopLevelSettings() {
        final Bundle args = new Bundle();
        // Disable the search icon because this page uses a full search view in actionbar.
        args.putBoolean(NEED_SEARCH_ICON_IN_ACTION_BAR, false);
        setArguments(args);
    }

    /** Dependency injection ctor only for testing. */
    @VisibleForTesting
    public TopLevelSettings(TopLevelHighlightMixin highlightMixin) {
        this();
        mHighlightMixin = highlightMixin;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return getPreferenceLayoutResId(getContext());
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DASHBOARD_SUMMARY;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        HighlightableMenu.fromXml(context, getPreferenceScreenResId());
        use(SupportPreferenceController.class).setActivity(getActivity());

        // We register the lifecycle callback here in onAttach() rather than onCreate()
        // to securely grab the application context before any early returns. Unregistering
        // in onDetach() (instead of onDestroy()) ensures complete cleanup, avoiding a known
        // issue where getActivity() might return null if the fragment is already detached
        // during fragment destruction.
        if (ActivityEmbeddingUtils.isSearchInPrimaryPaneEnabled(context)) {
            Context appContext = context.getApplicationContext();
            if (appContext instanceof Application) {
                ((Application) appContext)
                        .registerActivityLifecycleCallbacks(mActivityLifecycleCallbacks);
            }
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        if (ActivityEmbeddingUtils.isSearchInPrimaryPaneEnabled(getContext())) {
            Context appContext = getContext().getApplicationContext();
            if (appContext instanceof Application) {
                ((Application) appContext)
                        .unregisterActivityLifecycleCallbacks(mActivityLifecycleCallbacks);
            }
        }
        updateZeroSummary();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateTheme();
        updateZeroSummary();
        notifyHomepageSnapshotChanged();
    }

    @Override
    public void onCategoriesChanged(java.util.Set<String> categories) {
        super.onCategoriesChanged(categories);
        notifyHomepageSnapshotChanged();
    }

    /** Collects every visible non-category preference (including injected dashboard tiles). */
    public java.util.List<Preference> collectVisibleHomepagePreferences() {
        final java.util.ArrayList<Preference> result = new java.util.ArrayList<>();
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return result;
        }
        collectVisibleRecursive(screen, result);
        return result;
    }

    private void collectVisibleRecursive(PreferenceGroup group, java.util.List<Preference> out) {
        final int count = group.getPreferenceCount();
        for (int i = 0; i < count; i++) {
            final Preference pref = group.getPreference(i);
            if (!pref.isVisible()) {
                continue;
            }
            if (pref instanceof PreferenceCategory) {
                collectVisibleRecursive((PreferenceCategory) pref, out);
            } else {
                out.add(pref);
            }
        }
    }

    /** Triggers the exact click/fragment/intent path of a live homepage preference by key. */
    public boolean triggerHomepagePreferenceClick(String key) {
        if (TextUtils.isEmpty(key)) {
            return false;
        }
        final Preference pref = findPreference(key);
        if (pref == null || !pref.isVisible() || !pref.isEnabled() || !pref.isSelectable()) {
            return false;
        }
        pref.performClick();
        return true;
    }

    private final Runnable mNotifySnapshotRunnable = () -> {
        if (!isAdded()) return;
        if (getActivity() instanceof SettingsHomepageActivity) {
            org.zeroone.settings.ZeroOneHomepageEnhancer.onPreferencesChanged(
                    (SettingsHomepageActivity) getActivity(), this);
        }
    };

    private void notifyHomepageSnapshotChanged() {
        final View view = getView();
        if (view != null) {
            view.removeCallbacks(mNotifySnapshotRunnable);
            view.post(mNotifySnapshotRunnable);
        } else if (getActivity() instanceof SettingsHomepageActivity) {
            org.zeroone.settings.ZeroOneHomepageEnhancer.onPreferencesChanged(
                    (SettingsHomepageActivity) getActivity(), this);
        }
    }

    @Override
    public int getHelpResource() {
        // Disable the help icon because this page uses a full search view in actionbar.
        return 0;
    }

    @Override
    public Fragment getCallbackFragment() {
        return this;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (isDuplicateClick(preference)) {
            return true;
        }

        // Register SplitPairRule for SubSettings.
        ActivityEmbeddingRulesController.registerSubSettingsPairRule(getContext(),
                true /* clearTop */);

        setHighlightPreferenceKey(preference.getKey());
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, Preference pref) {
        new SubSettingLauncher(getActivity())
                .setDestination(pref.getFragment())
                .setArguments(pref.getExtras())
                .setSourceMetricsCategory(caller instanceof Instrumentable
                        ? ((Instrumentable) caller).getMetricsCategory()
                        : Instrumentable.METRICS_CATEGORY_UNKNOWN)
                .setTitleRes(-1)
                .setIsSecondLayerPage(true)
                .launch();
        return true;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        mIsEmbeddingActivityEnabled =
                ActivityEmbeddingUtils.isEmbeddingActivityEnabled(getContext());
        if (!mIsEmbeddingActivityEnabled) {
            return;
        }

        if (icicle != null) {
            mHighlightMixin = icicle.getParcelable(SAVED_HIGHLIGHT_MIXIN);
            if (mHighlightMixin != null) {
                mScrollNeeded = !mHighlightMixin.isActivityEmbedded() && isActivityEmbedded();
            }
        }
        if (mHighlightMixin == null) {
            mHighlightMixin = new TopLevelHighlightMixin();
        }
    }

    /** Wrap ActivityEmbeddingController#isActivityEmbedded for testing. */
    @VisibleForTesting
    public boolean isActivityEmbedded() {
        if (mActivityEmbeddingController == null) {
            mActivityEmbeddingController = ActivityEmbeddingController.getInstance(getActivity());
        }
        return mActivityEmbeddingController.isActivityEmbedded(getActivity());
    }

    @Override
    public void onStart() {
        if (mFirstStarted) {
            mFirstStarted = false;
            FeatureFactory.getFeatureFactory().getSearchFeatureProvider().sendPreIndexIntent(
                    getContext());
        }
        super.onStart();
    }

    void setDefaultHighlightIfNeeded() {
        if (isOnlyOneActivityInTask() && !isActivityEmbedded()) {
            // Set default highlight menu key for 1-pane homepage since it will show the placeholder
            // page once changing back to 2-pane.
            Log.i(TAG, "Set default menu key");
            setHighlightMenuKey(getString(SettingsHomepageActivity.DEFAULT_HIGHLIGHT_MENU_KEY),
                    /* scrollNeeded= */ false);
        }
    }

    private boolean isOnlyOneActivityInTask() {
        return ContextUtilsKt.isOnlyOneActivityInTask(getContext());
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mHighlightMixin != null) {
            mHighlightMixin.setActivityEmbedded(isActivityEmbedded());
            outState.putParcelable(SAVED_HIGHLIGHT_MIXIN, mHighlightMixin);
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        // Hide the injected Digital Wellbeing tile. The homepage uses the integrated
        // top_level_wb preference instead. homepageRevamp is always on in this tree.
        iteratePreferences(preference -> {
            if (TextUtils.equals(preference.getKey(), "top_level_wellbeing")) {
                preference.setVisible(false);
            }
        });
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        highlightPreferenceIfNeeded();
    }

    @Override
    public void onSplitLayoutChanged(boolean isRegularLayout) {
        iteratePreferences(preference -> {
            if (preference instanceof HomepagePreferenceLayout) {
                Context context = getContext();
                boolean isLargeScreen = SettingsThemeHelper.isTablet(context) ||
                        (context != null && context.getApplicationContext()
                                .getResources().getConfiguration().smallestScreenWidthDp >=
                                WindowManager.LARGE_SCREEN_SMALLEST_SCREEN_WIDTH_DP);
                boolean visible = isRegularLayout || isLargeScreen;

                ((HomepagePreferenceLayout) preference).getHelper().setIconVisible(visible);
            }
        });
    }

    @Override
    public void highlightPreferenceIfNeeded() {
        if (mHighlightMixin != null) {
            mHighlightMixin.highlightPreferenceIfNeeded();
        }
    }

    @Override
    public RecyclerView onCreateRecyclerView(LayoutInflater inflater, ViewGroup parent,
            Bundle savedInstanceState) {
        RecyclerView recyclerView = super.onCreateRecyclerView(inflater, parent,
                savedInstanceState);
        recyclerView.setVerticalScrollBarEnabled(false);
        recyclerView.setHorizontalScrollBarEnabled(false);

        recyclerView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                setPaddingHorizontal(mPaddingHorizontal);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
        return recyclerView;
    }

    /** Sets the horizontal padding */
    public void setPaddingHorizontal(int padding) {
        mPaddingHorizontal = padding;
        RecyclerView recyclerView = getListView();
        if (recyclerView != null) {
            int paddingBottom = 0;
            if (isRunningInFreeformWindow(recyclerView)) {
                paddingBottom = getResources().getDimensionPixelSize(
                    R.dimen.dashboard_padding_bottom);
            }
            recyclerView.setPadding(padding, 0, padding, paddingBottom);
        }
    }

    /**
     * Returns true if the view is running in a freeform window.
     */
    @VisibleForTesting
    boolean isRunningInFreeformWindow(View view) {
        WindowInsets insets = view.getRootWindowInsets();
        if (insets != null) {
            return insets.isVisible(WindowInsets.Type.captionBar());
        }
        return false;
    }

    /** Returns a {@link TopLevelHighlightMixin} that performs highlighting */
    public TopLevelHighlightMixin getHighlightMixin() {
        return mHighlightMixin;
    }

    /** Highlight a preference with specified preference key */
    public void setHighlightPreferenceKey(@Nullable String prefKey) {
        SupportFeatureProvider supportFeatureProvider =
                FeatureFactory.getFeatureFactory().getSupportFeatureProvider();
        if (mHighlightMixin != null) {
            // Skip Support unless it is two-pane.
            boolean shouldClearHighlight = TextUtils.equals(prefKey, PREF_KEY_SUPPORT)
                    && (supportFeatureProvider == null
                            || !supportFeatureProvider.isSupportTwoPane(getContext()));

            mHighlightMixin.setHighlightPreferenceKey(shouldClearHighlight ? null : prefKey);
        }
    }

    /** Returns whether clicking the specified preference is considered as a duplicate click. */
    public boolean isDuplicateClick(Preference pref) {
        /*
         * A click is considered a "duplicate" and will be ignored (returning true) IF:
         * 1. The device supports Activity Embedding (two-pane layout), AND
         * 2. The newly clicked preference is already the globally marked
         *    highlighted preference, AND
         * 3. The current activity is currently embedded, AND
         * 4. (If the search in primary pane flag is enabled) The secondary pane is actively
         *    displaying the exact Fragment or Intent targeted by this preference. If the user
         *    navigated deeper into the secondary pane (e.g. from an L2 page to an L3 page), this
         *    returns false so the click is treated as a new action that relaunches the base L2
         *    page.
         */
        boolean isAlreadyHighlighted = mHighlightMixin != null
                && TextUtils.equals(pref.getKey(), mHighlightMixin.getHighlightPreferenceKey())
                && isActivityEmbedded();

        if (isAlreadyHighlighted
                && ActivityEmbeddingUtils.isSearchInPrimaryPaneEnabled(getContext())) {
            return isSecondaryPaneCurrent(pref);
        }

        return isAlreadyHighlighted;
    }

    /**
     * Returns whether the secondary pane is currently showing the page that the preference would
     * launch.
     */
    @VisibleForTesting
    public boolean isSecondaryPaneCurrent(Preference pref) {
        // Liveness check: if there is no secondary pane, it isn't "current"
        if (mCurrentSecondaryPaneActivity == null || mCurrentSecondaryPaneActivity.isFinishing()
                || mCurrentSecondaryPaneActivity.isDestroyed()) {
            return false;
        }

        Intent secondaryPaneIntent = mCurrentSecondaryPaneActivity.getIntent();
        if (secondaryPaneIntent == null) {
            return false;
        }

        // Internal Settings pages are defined as Fragments. When launched, the Fragment class name
        // is wrapped inside a SubSettings Intent as an extra. Thus, to determine if the
        // secondary pane is displaying the user's clicked preference, we check if the fragment
        // names match.
        if (pref.getFragment() != null) {
            if (secondaryPaneIntent.hasExtra(SettingsActivity.EXTRA_SHOW_FRAGMENT)) {
                return TextUtils.equals(pref.getFragment(),
                        secondaryPaneIntent.getStringExtra(SettingsActivity.EXTRA_SHOW_FRAGMENT));
            }
            return false;
        }

        // External or special Settings pages are defined as explicit Intents rather than Fragments.
        // For these, we rigorously compare the clicked intent against the secondary pane's Intent.
        if (pref.getIntent() != null) {
            return pref.getIntent().filterEquals(secondaryPaneIntent);
        }

        return false;
    }

    /** Show/hide the highlight on the menu entry for the search page presence */
    public void setMenuHighlightShowed(boolean show) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setMenuHighlightShowed(show);
        }
    }

    /** Highlight and scroll to a preference with specified menu key */
    public void setHighlightMenuKey(String menuKey, boolean scrollNeeded) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setHighlightMenuKey(menuKey, scrollNeeded);
        }
    }

    @Override
    protected boolean displayTile(Tile tile) {
        if (tile.hasKey() && TextUtils.equals(tile.getKey(getContext()), "top_level_wellbeing")) {
            return false;
        }
        return super.displayTile(tile);
    }

    @Override
    protected boolean shouldForceRoundedIcon() {
        return getContext().getResources()
                .getBoolean(R.bool.config_force_rounded_icon_TopLevelSettings);
    }

    private void updateTheme() {
        int[] attrs = new int[] {
            android.R.attr.colorControlNormal,
            android.R.attr.colorAccent,
        };
        TypedArray ta = getContext().getTheme().obtainStyledAttributes(attrs);
        mNormalColor = ta.getColor(0, 0xff808080);
        mAccentColor = ta.getColor(1, 0xff808080);
        ta.recycle();

        mIconStyle = Settings.System.getInt(getContext().getContentResolver(),
                Settings.System.THEMING_SETTINGS_DASHBOARD_ICONS, 0);
        themePreferences(getPreferenceScreen());
    }

    private void themePreferences(PreferenceGroup prefGroup) {
        themePreference(prefGroup);
        for (int i = 0; i < prefGroup.getPreferenceCount(); i++) {
            Preference pref = prefGroup.getPreference(i);
            if (pref instanceof PreferenceGroup) {
                themePreferences((PreferenceGroup) pref);
            } else {
                themePreference(pref);
            }
        }
    }

    private void themePreference(Preference pref) {
        // Skip theming entirely for case 0 (AOSP default)
        if (mIconStyle == 0) {
            return;
        }
        
        Drawable icon = pref.getIcon();
        if (icon != null) {
            if (icon instanceof AdaptiveIcon) {
                AdaptiveIcon aIcon = (AdaptiveIcon) icon;
                // Clear colors from previous calls
                aIcon.resetCustomColors();
                switch (mIconStyle) {
                    case 1:
                        aIcon.setCustomForegroundColor(getResources().getColor(android.R.color.white));
                        break;
                    case 2:
                        aIcon.setCustomBackgroundColor(mAccentColor);
                        break;
                    case 3:
                        aIcon.setCustomForegroundColor(mNormalColor);
                        aIcon.setCustomBackgroundColor(0);
                        break;
                    case 4:
                        aIcon.setCustomForegroundColor(mAccentColor);
                        aIcon.setCustomBackgroundColor(0);
                        break;
                }
            } else if (icon instanceof LayerDrawable) {
                LayerDrawable lIcon = (LayerDrawable) icon;
                if (lIcon.getNumberOfLayers() == 2) {
                    Drawable fg = lIcon.getDrawable(1);
                    Drawable bg = lIcon.getDrawable(0);
                    // Clear tints from previous calls
                    bg.setTintList(null);
                    fg.setTintList(null);
                    switch (mIconStyle) {
                        case 1:
                            fg.setTint(getResources().getColor(android.R.color.white));
                            break;
                        case 2:
                            bg.setTint(mAccentColor);
                            break;
                        case 3:
                            fg.setTint(mNormalColor);
                            bg.setTint(0);
                            break;
                        case 4:
                            fg.setTint(mAccentColor);
                            bg.setTint(0);
                            break;
                    }
                }
            }
        }
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(PreferenceScreen preferenceScreen) {
        final RecyclerView.Adapter adapter =
                (mIsEmbeddingActivityEnabled && (getActivity() instanceof SettingsHomepageActivity))
                        ? mHighlightMixin.onCreateAdapter(this, preferenceScreen, mScrollNeeded)
                        : new RoundCornerPreferenceAdapter(preferenceScreen);
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                notifyHomepageSnapshotChanged();
            }

            @Override
            public void onItemRangeChanged(int positionStart, int itemCount) {
                notifyHomepageSnapshotChanged();
            }

            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                notifyHomepageSnapshotChanged();
            }

            @Override
            public void onItemRangeRemoved(int positionStart, int itemCount) {
                notifyHomepageSnapshotChanged();
            }
        });
        notifyHomepageSnapshotChanged();
        return adapter;
    }

    @Override
    protected Preference createPreference(Tile tile) {
        return new HomepagePreference(getPrefContext());
    }

    void reloadHighlightMenuKey() {
        if (mHighlightMixin != null) {
            mHighlightMixin.reloadHighlightMenuKey(getArguments());
        }
    }

    private void iteratePreferences(PreferenceJob job) {
        if (job == null || getPreferenceManager() == null) {
            return;
        }
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }

        job.init();
        iteratePreferences(screen, job);
    }

    private void iteratePreferences(PreferenceGroup group, PreferenceJob job) {
        int count = group.getPreferenceCount();
        for (int i = 0; i < count; i++) {
            Preference preference = group.getPreference(i);
            job.doForEach(preference);
            if (preference instanceof PreferenceCategory) {
                iteratePreferences((PreferenceCategory) preference, job);
            }
        }
    }

    private interface PreferenceJob {
        default void init() {
        }

        void doForEach(Preference preference);
    }

    private static int getPreferenceLayoutResId(Context context) {
        if (DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context)) {
            return R.xml.top_level_settings_expressive_desktop;
        }

        return SettingsThemeHelper.isExpressiveTheme(context)
                ? R.xml.zeroone_top_level_settings
                : R.xml.top_level_settings;
    }

    private void updateZeroSummary() {
        Preference zeroone = findPreference(KEY_ZEROONE);
        if (zeroone != null) {
            String[] summaries = getContext().getResources().getStringArray(
                    R.array.zeroone_summaries);
            Random rnd = new Random();
            int summNO = rnd.nextInt(summaries.length);
            zeroone.setSummary(summaries[summNO]);
        }
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {

                @Override
                @NonNull
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        @NonNull Context context, boolean enabled) {
                    SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = getPreferenceLayoutResId(context);
                    return List.of(sir);
                }

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    // Never searchable, all entries in this page are already indexed elsewhere.
                    return false;
                }
            };
}
