package de.danoeh.antennapod.ui.screen.drawer;

import android.content.Context;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import androidx.annotation.IdRes;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;
import de.danoeh.antennapod.R;
import de.danoeh.antennapod.event.FeedItemEvent;
import de.danoeh.antennapod.event.FeedListUpdateEvent;
import de.danoeh.antennapod.model.feed.FeedItemFilter;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.preferences.UserPreferences;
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

    public NavigationRail(NavigationRailView navigationRailView) {
        this.navigationRailView = navigationRailView;
        this.context = navigationRailView.getContext();
        View header = navigationRailView.getHeaderView();
        if (header != null) {
            header.findViewById(R.id.navigationRailMenuButton).setOnClickListener(v -> onMenuButtonClicked());
        }
    }

    public void buildMenu() {
        List<String> drawerItems = UserPreferences.getVisibleDrawerItemOrder();
        drawerItems.remove(NavListAdapter.SUBSCRIPTION_LIST_TAG);

        Menu menu = navigationRailView.getMenu();
        menu.clear();
        for (String tag : drawerItems) {
            MenuItem item = menu.add(0, NavigationNames.getBottomNavigationItemId(tag),
                    0, context.getString(NavigationNames.getLabel(tag)));
            item.setIcon(NavigationNames.getDrawable(tag));
        }
        MenuItem settingsItem = menu.add(0, R.id.bottom_navigation_settings,
                0, context.getString(R.string.settings_label));
        settingsItem.setIcon(R.drawable.ic_settings);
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
