package de.danoeh.antennapod.ui.screen.drawer;

import android.content.Context;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;
import de.danoeh.antennapod.R;
import de.danoeh.antennapod.event.FeedItemEvent;
import de.danoeh.antennapod.event.FeedListUpdateEvent;
import de.danoeh.antennapod.model.feed.FeedItemFilter;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.preferences.UserPreferences;
import de.danoeh.antennapod.ui.screen.AddFeedFragment;
import de.danoeh.antennapod.ui.screen.AllEpisodesFragment;
import de.danoeh.antennapod.ui.screen.FavoritesFragment;
import de.danoeh.antennapod.ui.screen.InboxFragment;
import de.danoeh.antennapod.ui.screen.PlaybackHistoryFragment;
import de.danoeh.antennapod.ui.screen.download.CompletedDownloadsFragment;
import de.danoeh.antennapod.ui.screen.home.HomeFragment;
import de.danoeh.antennapod.ui.screen.queue.QueueFragment;
import de.danoeh.antennapod.ui.screen.subscriptions.SubscriptionFragment;
import de.danoeh.antennapod.ui.statistics.StatisticsFragment;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.List;

public class NavigationRail {
    private static final String TAG = "NavigationRail";

    private final NavigationRailView navigationRailView;
    private final Context context;
    private Disposable badgeLoader = null;

    private final ImageButton menuButton;

    public NavigationRail(NavigationRailView navigationRailView) {
        this.navigationRailView = navigationRailView;
        this.context = navigationRailView.getContext();
        View header = navigationRailView.getHeaderView();
        menuButton = header != null ? header.findViewById(R.id.navigationRailMenuButton) : null;
        if (menuButton != null) {
            menuButton.setOnClickListener(v -> onMenuButtonClicked());
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) header.getLayoutParams();
            params.gravity = Gravity.TOP | Gravity.START;
            params.setMarginStart((navigationRailView.getMinimumWidth() - menuButton.getMinimumWidth()) / 2);
            header.setLayoutParams(params);
        }
        updateMenuButton();
    }

    public void alignMenuButtonWith(@Nullable Toolbar toolbar) {
        if (menuButton == null) {
            return;
        }
        View anchor = null;
        if (toolbar != null && toolbar.getNavigationIcon() != null) {
            for (int i = 0; i < toolbar.getChildCount(); i++) {
                View child = toolbar.getChildAt(i);
                if (child instanceof ImageButton
                        && ((ImageButton) child).getDrawable() == toolbar.getNavigationIcon()) {
                    anchor = child;
                    break;
                }
            }
        }
        if (anchor == null || !(navigationRailView.getParent() instanceof View)) {
            menuButton.setTranslationX(0);
            menuButton.setTranslationY(0);
            return;
        }
        int[] anchorLocation = new int[2];
        anchor.getLocationInWindow(anchorLocation);
        int[] parentLocation = new int[2];
        ((View) navigationRailView.getParent()).getLocationInWindow(parentLocation);
        int[] buttonLocation = new int[2];
        menuButton.getLocationInWindow(buttonLocation);
        int[] railLocation = new int[2];
        navigationRailView.getLocationInWindow(railLocation);
        float anchorX = anchorLocation[0] - parentLocation[0] + anchor.getWidth() / 2f;
        float anchorY = anchorLocation[1] - parentLocation[1] + anchor.getHeight() / 2f;
        float buttonX = buttonLocation[0] - railLocation[0] + menuButton.getWidth() / 2f;
        float buttonY = buttonLocation[1] - railLocation[1] + menuButton.getHeight() / 2f;
        menuButton.setTranslationX(menuButton.getTranslationX() + anchorX - buttonX);
        menuButton.setTranslationY(menuButton.getTranslationY() + anchorY - buttonY);
    }

    private static @DrawableRes int getRailDrawable(String tag) {
        switch (tag) {
            case HomeFragment.TAG:
                return R.drawable.ic_nav_rail_home;
            case QueueFragment.TAG:
                return R.drawable.ic_nav_rail_queue;
            case InboxFragment.TAG:
                return R.drawable.ic_nav_rail_inbox;
            case AllEpisodesFragment.TAG:
                return R.drawable.ic_nav_rail_episodes;
            case CompletedDownloadsFragment.TAG:
                return R.drawable.ic_nav_rail_downloads;
            case PlaybackHistoryFragment.TAG:
                return R.drawable.ic_nav_rail_history;
            case SubscriptionFragment.TAG:
                return R.drawable.ic_nav_rail_subscriptions;
            case StatisticsFragment.TAG:
                return R.drawable.ic_nav_rail_statistics;
            case AddFeedFragment.TAG:
                return R.drawable.ic_nav_rail_add_feed;
            case FavoritesFragment.TAG:
                return R.drawable.ic_nav_rail_favorites;
            default:
                return NavigationNames.getDrawable(tag);
        }
    }

    protected void updateMenuButton() {
        if (menuButton == null) {
            return;
        }
        boolean expanded = navigationRailView.isExpanded();
        menuButton.setImageResource(expanded ? R.drawable.ic_nav_rail_menu_open : R.drawable.ic_nav_rail_menu);
        menuButton.setContentDescription(context.getString(expanded ? R.string.drawer_close : R.string.drawer_open));
    }

    public void buildMenu() {
        List<String> drawerItems = UserPreferences.getVisibleDrawerItemOrder();
        drawerItems.remove(NavListAdapter.SUBSCRIPTION_LIST_TAG);

        Menu menu = navigationRailView.getMenu();
        menu.clear();
        for (String tag : drawerItems) {
            MenuItem item = menu.add(0, NavigationNames.getBottomNavigationItemId(tag),
                    0, context.getString(NavigationNames.getLabel(tag)));
            item.setIcon(getRailDrawable(tag));
        }
        MenuItem settingsItem = menu.add(0, R.id.bottom_navigation_settings,
                0, context.getString(R.string.settings_label));
        settingsItem.setIcon(R.drawable.ic_nav_rail_settings);
        navigationRailView.setOnItemSelectedListener(itemSelectedListener);
        updateBadge();
    }

    private final NavigationBarView.OnItemSelectedListener itemSelectedListener = item -> {
        onItemSelected(item.getItemId());
        return item.getItemId() != R.id.bottom_navigation_settings;
    };

    public void updateSelectedItem(String tag) {
        int itemId = NavigationNames.getBottomNavigationItemId(tag);
        if (navigationRailView.getMenu().findItem(itemId) == null) {
            return;
        }
        navigationRailView.setOnItemSelectedListener(null);
        navigationRailView.setSelectedItemId(itemId);
        navigationRailView.setOnItemSelectedListener(itemSelectedListener);
    }

    public void onItemSelected(@IdRes int itemId) {
    }

    public void onMenuButtonClicked() {
        if (navigationRailView.isExpanded()) {
            navigationRailView.collapse();
        } else {
            navigationRailView.expand();
        }
        updateMenuButton();
    }

    private void updateBadge() {
        if (navigationRailView.getMenu().findItem(R.id.bottom_navigation_inbox) == null) {
            return;
        }
        if (badgeLoader != null) {
            badgeLoader.dispose();
        }
        badgeLoader = Observable.fromCallable(
                        () -> DBReader.getTotalEpisodeCount(new FeedItemFilter(FeedItemFilter.NEW)))
                .subscribeOn(Schedulers.computation())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(result -> {
                    BadgeDrawable badge = navigationRailView.getOrCreateBadge(R.id.bottom_navigation_inbox);
                    badge.setVisible(result > 0);
                    badge.setNumber(result);
                }, error -> Log.e(TAG, Log.getStackTraceString(error)));
    }

    public void onCreateView() {
        EventBus.getDefault().register(this);
    }

    public void onDestroyView() {
        EventBus.getDefault().unregister(this);
        if (badgeLoader != null) {
            badgeLoader.dispose();
            badgeLoader = null;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onUnreadItemsChanged(FeedItemEvent event) {
        if (event.unreadStatusChanged) {
            updateBadge();
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFeedListChanged(FeedListUpdateEvent event) {
        updateBadge();
    }
}
