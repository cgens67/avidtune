package com.cgens67.avidtune.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.local.LOCAL_LIKED_ROUTE
import com.cgens67.avidtune.playback.AvidTuneEqScreen
import com.cgens67.avidtune.playback.EqScreen
import com.cgens67.avidtune.ui.screens.settings.ChangelogScreen
import com.cgens67.avidtune.ui.screens.artist.ArtistItemsScreen
import com.cgens67.avidtune.ui.screens.artist.ArtistScreen
import com.cgens67.avidtune.ui.screens.artist.ArtistSongsScreen
import com.cgens67.avidtune.ui.screens.library.CachePlaylistScreen
import com.cgens67.avidtune.ui.screens.library.LibraryScreen
import com.cgens67.avidtune.ui.screens.library.LocalAlbumScreen
import com.cgens67.avidtune.ui.screens.library.LocalArtistScreen
import com.cgens67.avidtune.ui.screens.library.LocalLikedScreen
import com.cgens67.avidtune.ui.screens.library.LocalMediaScreen
import com.cgens67.avidtune.ui.screens.playlist.AutoPlaylistScreen
import com.cgens67.avidtune.ui.screens.playlist.LocalPlaylistScreen
import com.cgens67.avidtune.ui.screens.playlist.OnlinePlaylistScreen
import com.cgens67.avidtune.ui.screens.playlist.TopPlaylistScreen
import com.cgens67.avidtune.ui.screens.search.OnlineSearchResult
import com.cgens67.avidtune.ui.screens.search.suggestions.AppleMusicTrendingScreen
import com.cgens67.avidtune.ui.screens.settings.AboutScreen
import com.cgens67.avidtune.ui.screens.settings.AccountSettings
import com.cgens67.avidtune.ui.screens.settings.AppearanceSettings
import com.cgens67.avidtune.ui.screens.settings.BackupAndRestore
import com.cgens67.avidtune.ui.screens.settings.ContentSettings
import com.cgens67.avidtune.ui.screens.settings.DebugLogScreen
import com.cgens67.avidtune.ui.screens.settings.DeveloperSettingsScreen
import com.cgens67.avidtune.ui.screens.settings.DiscordLoginScreen
import com.cgens67.avidtune.ui.screens.settings.DiscordSettings
import com.cgens67.avidtune.ui.screens.settings.IntegrationsSettings
import com.cgens67.avidtune.ui.screens.settings.LastFmSettings
import com.cgens67.avidtune.ui.screens.settings.ListenBrainzSettings
import com.cgens67.avidtune.ui.screens.settings.LyricsSettings
import com.cgens67.avidtune.ui.screens.settings.MultiDeviceSettings
import com.cgens67.avidtune.ui.screens.settings.PalettePickerScreen
import com.cgens67.avidtune.ui.screens.settings.PerformanceSettings
import com.cgens67.avidtune.ui.screens.settings.PlayerSettings
import com.cgens67.avidtune.ui.screens.settings.PrivacySettings
import com.cgens67.avidtune.ui.screens.settings.RepairModeScreen
import com.cgens67.avidtune.ui.screens.settings.SettingsScreen
import com.cgens67.avidtune.ui.screens.settings.StorageSettings
import com.cgens67.avidtune.ui.screens.settings.OngoingDownloadsScreen
import com.cgens67.avidtune.ui.screens.settings.AlarmSettingsScreen
import com.cgens67.avidtune.ui.screens.settings.EditAlarmScreen

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@SuppressLint("UnrememberedMutableState")
@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: String,
) {
    composable(Screens.Home.route) {
        HomeScreen(navController)
    }
    composable(
        Screens.Library.route,
    ) {
        LibraryScreen(navController)
    }
    composable(Screens.Explore.route) {
        ExploreScreen(navController,scrollBehavior)
    }
    composable("history") {
        HistoryScreen(navController)
    }
    composable("stats") {
        StatsScreen(navController)
    }
    composable("account") {
        AccountScreen(navController, scrollBehavior)
    }
    composable("new_release") {
        NewReleaseScreen(navController, scrollBehavior)
    }
    composable("insight") {
        InsightScreen(navController)
    }
    composable("sync_lyrics") {
        SyncLyricsScreen(navController = navController)
    }
    composable("news") {
        NewsScreen(navController)
    }
    composable(
        route = "view_news/{newsId}",
        arguments = listOf(navArgument("newsId") { type = NavType.StringType })
    ) {
        ViewNewsScreen(navController)
    }

    composable("apple_music_trending") {
        AppleMusicTrendingScreen(navController)
    }

    composable("equalizer") {
        EqScreen(navController)
    }
    composable("settings/equalizer") {
        AvidTuneEqScreen(bck = { navController.popBackStack() })
    }

    composable(
        route = "search/{query}",
        arguments =
            listOf(
                navArgument("query") {
                    type = NavType.StringType
                },
            ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            if (targetState.destination.route?.startsWith("search/") == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (initialState.destination.route?.startsWith("search/") == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            fadeOut(tween(200))
        },
    ) {
        OnlineSearchResult(navController)
    }
    composable(
        route = "album/{albumId}",
        arguments =
            listOf(
                navArgument("albumId") {
                    type = NavType.StringType
                },
            ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) { backStackEntry ->
        val artistId = backStackEntry.arguments?.getString("artistId")!!
        if (artistId.startsWith("LA")) {
            ArtistSongsScreen(navController, scrollBehavior)
        } else {
            ArtistScreen(navController, scrollBehavior)
        }
    }
    composable(
        route = "artist/{artistId}/songs",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/items?browseId={browseId}?params={params}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }
    composable(
        route = "online_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "local_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "auto_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
            ),
    ) {
        AutoPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "cache_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
            ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "top_playlist/{top}",
        arguments =
            listOf(
                navArgument("top") {
                    type = NavType.StringType
                },
            ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments =
            listOf(
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) {
        YouTubeBrowseScreen(navController)
    }

    composable("settings") {
        val latestVersion by mutableLongStateOf(BuildConfig.VERSION_CODE.toLong())
        SettingsScreen(latestVersion, navController, scrollBehavior)
    }
    composable(
        route = "settings/appearance?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        AppearanceSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable("settings/appearance/palette") {
        PalettePickerScreen(navController)
    }
    composable(
        route = "settings/account?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        AccountSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/content?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        ContentSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/lyrics?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        LyricsSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/performance?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        PerformanceSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/player?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        PlayerSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/storage?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        StorageSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable("ongoing_downloads") {
        OngoingDownloadsScreen(navController, scrollBehavior)
    }
    composable("repair_mode") {
        RepairModeScreen(navController, scrollBehavior)
    }
    composable("local_media") {
        LocalMediaScreen(navController, scrollBehavior)
    }
    composable(LOCAL_LIKED_ROUTE) {
        LocalLikedScreen(navController, scrollBehavior)
    }
    composable(
        route = "local_album/{albumName}",
        arguments = listOf(
            navArgument("albumName") {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val raw = backStackEntry.arguments?.getString("albumName").orEmpty()
        LocalAlbumScreen(
            albumName = Uri.decode(raw),
            navController = navController,
            scrollBehavior = scrollBehavior,
        )
    }
    composable(
        route = "local_artist/{artistName}",
        arguments = listOf(
            navArgument("artistName") {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val raw = backStackEntry.arguments?.getString("artistName").orEmpty()
        LocalArtistScreen(
            artistName = Uri.decode(raw),
            navController = navController,
            scrollBehavior = scrollBehavior,
        )
    }
    composable(
        route = "settings/privacy?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        PrivacySettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/multi_device?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        MultiDeviceSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/backup_restore?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        BackupAndRestore(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/discord?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        DiscordSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable("settings/discord/login") {
        DiscordLoginScreen(navController)
    }
    composable(
        route = "settings/integrations?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        IntegrationsSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/lastfm?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        LastFmSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable(
        route = "settings/listenbrainz?highlight={highlight}",
        arguments = listOf(
            navArgument("highlight") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        ListenBrainzSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            highlightKey = backStackEntry.arguments?.getString("highlight"),
        )
    }
    composable("settings/changelog") {
        ChangelogScreen(onDismiss = { navController.navigateUp() })
    }
    composable("settings/logs") {
        DebugLogScreen(navController, scrollBehavior)
    }
    composable("settings/developer") {
        DeveloperSettingsScreen(navController, scrollBehavior)
    }
    composable("settings/about") {
        AboutScreen(navController, scrollBehavior)
    }
    composable("login") {
        LoginScreen(navController)
    }
    composable(
        route = "alarm_settings?songId={songId}",
        arguments = listOf(
            navArgument("songId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val songId = backStackEntry.arguments?.getString("songId")
        AlarmSettingsScreen(navController, scrollBehavior, songId)
    }
    composable(
        route = "alarm_edit?alarmId={alarmId}&songId={songId}",
        arguments = listOf(
            navArgument("alarmId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("songId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val alarmId = backStackEntry.arguments?.getString("alarmId")
        val songId = backStackEntry.arguments?.getString("songId")
        EditAlarmScreen(
            navController = navController,
            alarmId = alarmId,
            songIdArg = songId
        )
    }
    composable("music_together") {
        com.cgens67.avidtune.together.MusicTogetherScreen(
            navController = navController,
            scrollBehavior = scrollBehavior,
            onBack = { navController.popBackStack() }
        )
    }
    composable("setup_wizard") {
        com.cgens67.avidtune.ui.screens.setup.SetupWizardScreen(
            onFinished = { navController.popBackStack() }
        )
    }
}