package id.zoldy.susui.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.ui.alarm.AlarmScreen
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.SusuiSnackbarHost
import id.zoldy.susui.ui.encyclopedia.ArticleScreen
import id.zoldy.susui.ui.encyclopedia.EncyclopediaScreen
import id.zoldy.susui.ui.history.HistoryScreen
import id.zoldy.susui.ui.home.HomeScreen
import id.zoldy.susui.ui.onboarding.OnboardingScreen
import id.zoldy.susui.ui.record.RecordSheet
import id.zoldy.susui.ui.record.RecordSheetTarget
import id.zoldy.susui.ui.reminder.ReminderScreen
import id.zoldy.susui.ui.settings.AboutScreen
import id.zoldy.susui.ui.settings.AppUpdateScreen
import id.zoldy.susui.ui.settings.SettingsScreen
import id.zoldy.susui.ui.settings.UpdateDialog
import id.zoldy.susui.ui.theme.colors
import id.zoldy.susui.update.UpdatePolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val REMINDER = "reminder"
    const val ENCYCLOPEDIA = "encyclopedia"
    const val ARTICLE = "article/{id}"
    const val SETTINGS = "settings"
    const val APP_UPDATE = "appUpdate"
    const val ABOUT = "about"
    const val ALARM = "alarm"
    const val ONBOARDING = "onboarding"

    fun article(id: String): String = "article/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Beranda", AppIcons.Home),
    Tab(Routes.HISTORY, "Riwayat", AppIcons.Clock),
    Tab(Routes.REMINDER, "Pengingat", AppIcons.Notifications),
    Tab(Routes.ENCYCLOPEDIA, "Ensiklopedia", AppIcons.Book)
)

private val TAB_ROUTES = TABS.map { it.route }.toSet()

@Composable
fun SusuiRoot(vm: SusuiViewModel, events: Flow<AppEvent>) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    var recordTarget by remember { mutableStateOf<RecordSheetTarget?>(null) }
    val appUpdate by vm.appUpdate.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val startDestination = remember { if (settings.onboardingDone) Routes.HOME else Routes.ONBOARDING }
    var shownUpdateMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // While the app stays open in the foreground, re-evaluate the update check every minute so a
    // release published in the meantime is offered without backgrounding/foregrounding the app.
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> foreground = true
                Lifecycle.Event.ON_PAUSE -> foreground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(foreground) {
        if (!foreground) return@LaunchedEffect
        while (true) {
            delay(UpdatePolicy.FOREGROUND_TICK_MS)
            vm.autoCheckAppUpdate()
        }
    }

    val goHome: () -> Unit = {
        nav.navigate(Routes.HOME) {
            popUpTo(Routes.HOME) { inclusive = false }
            launchSingleTop = true
        }
    }

    // One-shot events from notification taps (buffered in a Channel until collected here).
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                AppEvent.OpenAlarm -> {
                    vm.onAlarmOpened()
                    nav.navigate(Routes.ALARM) { launchSingleTop = true }
                }
                AppEvent.OpenRecord -> recordTarget = RecordSheetTarget.New
            }
        }
    }

    // Snackbar messages from the view model. Each message replaces the one on screen.
    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message.text,
                    actionLabel = message.actionLabel,
                    withDismissAction = false,
                    duration = if (message.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) message.action?.invoke()
            }
        }
    }

    // Messages from the app updater (e.g. "Izinkan pemasangan…" after "Unduh & pasang") surface as a
    // snackbar on every route except the update screen, which shows the same message inline.
    LaunchedEffect(appUpdate.message, currentRoute) {
        val message = appUpdate.message
        if (message == null) {
            shownUpdateMessage = null
        } else if (currentRoute != Routes.APP_UPDATE && message != shownUpdateMessage) {
            shownUpdateMessage = message
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = false,
                    duration = SnackbarDuration.Long
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        snackbarHost = { SusuiSnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute in TAB_ROUTES) {
                SusuiBottomBar(currentRoute = currentRoute) { route ->
                    nav.navigate(route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onDone = {
                        nav.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onOpenRecord = { recordTarget = RecordSheetTarget.New },
                    onEditRecord = { recordTarget = RecordSheetTarget.Edit(it) },
                    onOpenReminder = { nav.navigate(Routes.REMINDER) { launchSingleTop = true } },
                    onOpenHistory = { nav.navigate(Routes.HISTORY) { launchSingleTop = true } },
                    onOpenArticle = { nav.navigate(Routes.article(it)) },
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onOpenRecord = { recordTarget = RecordSheetTarget.New },
                    onEditRecord = { recordTarget = RecordSheetTarget.Edit(it) }
                )
            }
            composable(Routes.REMINDER) {
                ReminderScreen(vm = vm, modifier = Modifier.fillMaxSize().padding(innerPadding))
            }
            composable(Routes.ENCYCLOPEDIA) {
                EncyclopediaScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onOpenArticle = { nav.navigate(Routes.article(it)) },
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.ARTICLE) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                ArticleScreen(
                    vm = vm,
                    articleId = id,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onBack = { nav.popBackStack() },
                    onOpenAppUpdate = { nav.navigate(Routes.APP_UPDATE) },
                    onOpenAbout = { nav.navigate(Routes.ABOUT) }
                )
            }
            composable(Routes.APP_UPDATE) {
                AppUpdateScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(modifier = Modifier.fillMaxSize().padding(innerPadding), onBack = { nav.popBackStack() })
            }
            composable(Routes.ALARM) {
                AlarmScreen(
                    vm = vm,
                    modifier = Modifier.fillMaxSize(),
                    onRecord = { recordTarget = RecordSheetTarget.New },
                    onSnooze = { minutes ->
                        vm.snoozeReminderFromAlarm(minutes)
                        goHome()
                    },
                    onClose = goHome
                )
            }
        }
    }

    val target = recordTarget
    if (target != null) {
        key(target) {
            RecordSheet(
                vm = vm,
                target = target,
                onDismiss = { recordTarget = null },
                onSaved = {
                    val fromAlarm = nav.currentBackStackEntry?.destination?.route == Routes.ALARM
                    recordTarget = null
                    if (fromAlarm) goHome()
                },
                onDeleted = {
                    val fromAlarm = nav.currentBackStackEntry?.destination?.route == Routes.ALARM
                    recordTarget = null
                    if (fromAlarm) goHome()
                }
            )
        }
    }

    val release = appUpdate.available
    if (appUpdate.dialogVisible && release != null && !appUpdate.downloading) {
        UpdateDialog(
            release = release,
            onDownload = { vm.downloadAppUpdate() },
            onSnooze = { vm.snoozeAppUpdate() },
            onBrowser = { vm.openReleasePage() },
            onDismiss = { vm.dismissAppUpdate() }
        )
    }
}

@Composable
private fun SusuiBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    Surface(color = colors.background, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .clickable { onSelect(tab.route) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) colors.onPrimaryContainer else colors.muted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (selected) colors.onPrimaryContainer else colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
