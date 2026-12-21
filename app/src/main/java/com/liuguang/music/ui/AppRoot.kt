package com.liuguang.music.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.updateTransition
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liuguang.music.AppViewModel
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.components.MiniPlayer
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.screens.DetailScreen
import com.liuguang.music.ui.screens.FoldersScreen
import com.liuguang.music.ui.screens.HomeScreen
import com.liuguang.music.ui.screens.LibraryScreen
import com.liuguang.music.ui.screens.NowPlayingScreen
import com.liuguang.music.ui.screens.SettingsScreen
import com.liuguang.music.ui.theme.LiuguangTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed
import com.liuguang.music.ui.motion.sharedAxisXEnter
import com.liuguang.music.ui.motion.sharedAxisXExit
import com.liuguang.music.ui.motion.sharedAxisYEnter
import com.liuguang.music.ui.motion.sharedAxisYExit
import com.liuguang.music.ui.Detail

@Composable
fun AppRoot(vm: AppViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    LiuguangTheme(settings) {
        val scheme = MaterialTheme.colorScheme
        val motion = LocalMotionScale.current
        val songs by vm.songs.collectAsStateWithLifecycle()
        val folders by vm.folders.collectAsStateWithLifecycle()
        val playlists by vm.playlists.collectAsStateWithLifecycle()
        val favorites by vm.favorites.collectAsStateWithLifecycle()
        val playCounts by vm.playCounts.collectAsStateWithLifecycle()
        val sortOrder by vm.sortOrder.collectAsStateWithLifecycle()
        val busy by vm.busy.collectAsStateWithLifecycle()
        val message by vm.message.collectAsStateWithLifecycle()
        val pState by vm.player.state.collectAsStateWithLifecycle()

        var tab by rememberSaveable { mutableIntStateOf(0) }
        var detail by remember { mutableStateOf<Detail?>(null) }
        var searchOpen by remember { mutableStateOf(false) }
        var playerOpen by remember { mutableStateOf(false) }
        val modal = remember { ModalController() }
        val dragOffset = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()

        // ---------- 系统文件选择器 / 权限 ----------
        val pickSongs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach { u ->
                runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            vm.importSongs(uris)
        }
        val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) vm.addFolder(uri)
        }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) vm.scanMediaStore() else vm.toast("没有拿到音频读取权限，无法扫描本机音乐")
        }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val scanLocal: () -> Unit = {
            val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                vm.scanMediaStore()
            } else {
                permissionLauncher.launch(perm)
            }
        }
        val requestImportSongs: () -> Unit = { pickSongs.launch(arrayOf("audio/*")) }
        val requestAddFolder: () -> Unit = { pickFolder.launch(null) }

        // 第一次开始播放时再申请通知权限（用于锁屏 / 通知栏控制）
        LaunchedEffect(pState.isPlaying) {
            if (pState.isPlaying && Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }

        // 播放几秒后自动收起顶部提示
        LaunchedEffect(message) {
            if (message != null) {
                delay(2800)
                vm.consumeMessage()
            }
        }

        val openPlayer: () -> Unit = { playerOpen = true }
        val playAndOpen: (com.liuguang.music.data.Song, List<com.liuguang.music.data.Song>) -> Unit = { song, list ->
            vm.playSong(song, list)
            playerOpen = true
        }
        val playAllAndClearDetail: (List<com.liuguang.music.data.Song>, Boolean) -> Unit = { list, shuffle ->
            vm.playAll(list, shuffle)
            if (list.isNotEmpty()) playerOpen = true
        }

        var lastDetail by remember { mutableStateOf<Detail?>(null) }
        if (detail != null) lastDetail = detail

        Box(Modifier.fillMaxSize().background(scheme.background)) {

            // ================= 主界面（四个标签页） =================
            val mainScale by animateFloatAsState(
                if (detail != null || playerOpen) 0.94f else 1f,
                M3.spatial(MotionSpeed.Default, MotionBounce.None, motion), label = "mainScale",
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { scaleX = mainScale; scaleY = mainScale },
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        sharedAxisXEnter(dir, motion) togetherWith sharedAxisXExit(dir, motion)
                    },
                    label = "tabs",
                    modifier = Modifier.fillMaxSize(),
                ) { t ->
                    when (t) {
                        0 -> HomeScreen(
                            songs = songs, playlists = playlists, favorites = favorites, playCounts = playCounts,
                            playerState = pState,
                            onOpenPlayer = openPlayer,
                            onOpenSearch = { searchOpen = true },
                            onPlaySong = playAndOpen,
                            onPlayAll = playAllAndClearDetail,
                            onTogglePlay = { vm.player.togglePlayPause() },
                            onSongMenu = { modal.show(Modal.SongMenu(it)) },
                            onOpenDetail = { detail = it },
                            onOpenSettings = { tab = 3 },
                            onViewAllSongs = { tab = 1 },
                            onImportSongs = requestImportSongs, onAddFolder = requestAddFolder, onScanLocal = scanLocal,
                        )
                        1 -> LibraryScreen(
                            songs = songs, playlists = playlists, sortOrder = sortOrder, playerState = pState,
                            onOpenSearch = { searchOpen = true },
                            onPlaySong = playAndOpen,
                            onSongMenu = { modal.show(Modal.SongMenu(it)) },
                            onOpenDetail = { detail = it },
                            onSortClick = { modal.show(Modal.SortSheet) },
                            onNewPlaylist = { modal.show(Modal.NewPlaylist()) },
                            onPlaylistMenu = { modal.show(Modal.PlaylistMenu(it.id, it.name)) },
                            onImportSongs = requestImportSongs, onAddFolder = requestAddFolder, onScanLocal = scanLocal,
                        )
                        2 -> FoldersScreen(
                            songs = songs, folders = folders,
                            onAddFolder = requestAddFolder, onImportSongs = requestImportSongs, onScanLocal = scanLocal,
                            onOpenDetail = { detail = it },
                            onFolderMenu = { modal.show(Modal.FolderMenu(it)) },
                        )
                        else -> SettingsScreen(
                            settings = settings, playerState = pState, songCount = songs.size,
                            onUpdateSettings = { vm.updateSettings(it) },
                            onOpenSleep = { modal.show(Modal.SleepTimer) },
                            onOpenQueue = { modal.show(Modal.Queue()) },
                            onScanLocal = scanLocal,
                            onClearLibrary = {
                                modal.show(
                                    Modal.Confirm("清空曲库", "将移除曲库里的全部 ${songs.size} 首歌曲、收藏和歌单，只清空播放器记录，不会删除手机里的原始文件。", "清空") { vm.clearLibrary() }
                                )
                            },
                            onOpenAbout = { modal.show(Modal.About) },
                            onOpenContributors = { detail = Detail.Contributors },
                        )
                    }
                }
            }

            // ================= 底部：迷你播放条 + 胶囊导航栏 =================
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = pState.current != null,
                    enter = sharedAxisYEnter(motion, fraction = 5) + scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.Subtle, motion), initialScale = 0.92f),
                    exit = sharedAxisYExit(fraction = 6) + scaleOut(tween(160, easing = M3.StandardAccelerate), targetScale = 0.94f),
                ) {
                    MiniPlayer(
                        state = pState, onExpand = openPlayer,
                        onToggle = { vm.player.togglePlayPause() }, onNext = { vm.player.next() },
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                FloatingNavBar(selected = tab, onSelect = { tab = it }, modifier = Modifier.fillMaxWidth())
            }

            // ================= 二级页面（专辑/艺术家/文件夹/歌单/收藏） =================
            AnimatedVisibility(
                visible = detail != null,
                enter = fadeIn(tween(200, easing = M3.StandardDecelerate)) +
                    slideInHorizontally(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, motion)) { it / 5 } +
                    scaleIn(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, motion), initialScale = 0.94f),
                exit = fadeOut(tween(150, easing = M3.StandardAccelerate)) +
                    slideOutHorizontally(tween(220, easing = M3.StandardAccelerate)) { it / 8 } +
                    scaleOut(tween(200, easing = M3.StandardAccelerate), targetScale = 0.96f),
            ) {
                val d = lastDetail
                if (d != null) {
                    DetailScreen(
                        detail = d, songs = songs, playlists = playlists, favorites = favorites, playerState = pState,
                        onBack = { detail = null },
                        onPlaySong = playAndOpen,
                        onPlayAll = playAllAndClearDetail,
                        onSongMenu = { s, plId -> modal.show(Modal.SongMenu(s, plId)) },
                    )
                }
            }
            if (detail != null) {
                BackHandler { detail = null }
            }

            // ================= 搜索页 =================
            AnimatedVisibility(
                visible = searchOpen,
                enter = sharedAxisYEnter(motion, fraction = 10) +
                    scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.Subtle, motion), initialScale = 0.96f),
                exit = sharedAxisYExit(fraction = 14) + scaleOut(tween(180, easing = M3.StandardAccelerate), targetScale = 0.97f),
            ) {
                SearchOverlay(
                    songs = songs,
                    onClose = { searchOpen = false },
                    onPlaySong = playAndOpen,
                    onSongMenu = { modal.show(Modal.SongMenu(it)) },
                    onOpenDetail = { detail = it },
                )
            }

            // ================= 全屏播放页 =================
            PlayerLayer(
                playerOpen = playerOpen,
                dragOffset = dragOffset,
                state = pState,
                isFavorite = pState.current?.id in favorites,
                onClose = { playerOpen = false },
                onToggleFavorite = { pState.current?.let { vm.toggleFavorite(it.id) } },
                onOpenLyrics = { modal.show(Modal.Lyrics) },
                onOpenQueue = { modal.show(Modal.Queue()) },
                onOpenSleep = { modal.show(Modal.SleepTimer) },
                onOpenMore = { modal.show(Modal.PlayerMore) },
                onTogglePlay = { vm.player.togglePlayPause() },
                onNext = { vm.player.next() },
                onPrevious = { vm.player.previous() },
                onSeek = { vm.player.seekTo(it) },
                onToggleShuffle = { vm.player.toggleShuffle() },
                onCycleRepeat = { vm.player.cycleRepeat() },
            )

            // ================= 弹窗与底部面板 =================
            ModalLayer(
                controller = modal, vm = vm, state = pState, songs = songs,
                playlists = playlists, favorites = favorites, sortOrder = sortOrder,
                onOpenPlayer = { playerOpen = true },
            )

            // ================= 顶部：操作进度 & 消息提示 =================
            Column(
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp).padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = busy != null,
                    enter = fadeIn(tween(160, easing = M3.StandardDecelerate)) +
                        slideInVertically(M3.spatial(MotionSpeed.Fast, MotionBounce.Bouncy, motion)) { -it } +
                        scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.Bouncy, motion), initialScale = 0.9f),
                    exit = fadeOut(tween(140, easing = M3.StandardAccelerate)) +
                        slideOutVertically(tween(180, easing = M3.StandardAccelerate)) { -it } +
                        scaleOut(tween(160, easing = M3.StandardAccelerate), targetScale = 0.92f),
                ) {
                    Surface(shape = RoundedCornerShape(24.dp), color = scheme.surfaceContainerHighest, tonalElevation = 3.dp, shadowElevation = 10.dp) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = scheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(busy ?: "", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                AnimatedVisibility(
                    visible = message != null,
                    enter = fadeIn(tween(160, easing = M3.StandardDecelerate)) +
                        slideInVertically(M3.spatial(MotionSpeed.Fast, MotionBounce.Bouncy, motion)) { -it } +
                        scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.Bouncy, motion), initialScale = 0.88f),
                    exit = fadeOut(tween(140, easing = M3.StandardAccelerate)) +
                        slideOutVertically(tween(180, easing = M3.StandardAccelerate)) { -it } +
                        scaleOut(tween(160, easing = M3.StandardAccelerate), targetScale = 0.92f),
                ) {
                    Surface(shape = RoundedCornerShape(22.dp), color = scheme.inverseSurface, contentColor = scheme.inverseOnSurface, shadowElevation = 10.dp) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.inversePrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(message ?: "", style = MaterialTheme.typography.bodyMedium, color = scheme.inverseOnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLayer(
    playerOpen: Boolean,
    dragOffset: Animatable<Float, AnimationVector1D>,
    state: PlayerUiState,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenMore: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val motion = LocalMotionScale.current
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.toFloat()
        val transition = updateTransition(playerOpen, label = "playerLayer")
        val p by transition.animateFloat(
            transitionSpec = {
                if (targetState) M3.spatial(MotionSpeed.Slow, MotionBounce.Subtle, motion)
                else M3.spatial(MotionSpeed.Default, MotionBounce.None, motion)
            },
            label = "playerP",
        ) { if (it) 1f else 0f }

        if (playerOpen || p > 0.0005f) {
            BackHandler(enabled = playerOpen) { onClose() }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = ((1f - p) * heightPx + dragOffset.value).coerceAtLeast(0f)
                        alpha = (p * 2.2f).coerceIn(0f, 1f)
                    },
            ) {
                NowPlayingScreen(
                    state = state, isFavorite = isFavorite, dragOffset = dragOffset,
                    onDragDismiss = {
                        onClose()
                        scope.launch { dragOffset.animateTo(0f, tween(170)) }
                    },
                    onCollapse = onClose,
                    onToggleFavorite = onToggleFavorite,
                    onOpenLyrics = onOpenLyrics, onOpenQueue = onOpenQueue, onOpenSleep = onOpenSleep, onOpenMore = onOpenMore,
                    onTogglePlay = onTogglePlay, onNext = onNext, onPrevious = onPrevious, onSeek = onSeek,
                    onToggleShuffle = onToggleShuffle, onCycleRepeat = onCycleRepeat,
                )
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun FloatingNavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val motion = LocalMotionScale.current
    val tabs = remember {
        listOf(
            NavTab("首页", Icons.Rounded.Home),
            NavTab("曲库", Icons.Rounded.LibraryMusic),
            NavTab("文件夹", Icons.Rounded.FolderOpen),
            NavTab("设置", Icons.Rounded.Tune),
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(34.dp),
        color = scheme.surfaceContainerHigh.copy(alpha = 0.97f),
        tonalElevation = 3.dp,
        shadowElevation = 16.dp,
    ) {
        Row(Modifier.fillMaxWidth().padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { i, t ->
                val sel = i == selected
                val bg by animateColorAsState(
                    if (sel) scheme.primaryContainer else Color.Transparent,
                    spring(dampingRatio = 0.72f, stiffness = 340f * motion), label = "navBg",
                )
                val fg by animateColorAsState(
                    if (sel) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    spring(dampingRatio = 0.72f, stiffness = 340f * motion), label = "navFg",
                )
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val press by animateFloatAsState(if (pressed) 0.82f else 1f, spring(dampingRatio = 0.38f, stiffness = 640f * motion), label = "navPress")
                val iconScale by animateFloatAsState(if (sel) 1.1f else 1f, spring(dampingRatio = 0.34f, stiffness = 480f * motion), label = "navIcon")
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .graphicsLayer { scaleX = press; scaleY = press }
                        .clip(RoundedCornerShape(26.dp))
                        .background(bg)
                        .clickable(interactionSource = interaction, indication = ripple(color = fg), role = Role.Tab, onClick = { onSelect(i) })
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = t.icon, contentDescription = t.label, tint = fg,
                        modifier = Modifier.size(22.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                    )
                    AnimatedVisibility(
                        visible = sel,
                        enter = expandHorizontally(spring(dampingRatio = 0.74f, stiffness = 360f * motion), expandFrom = Alignment.Start) + fadeIn(tween(200)),
                        exit = shrinkHorizontally(tween(150), shrinkTowards = Alignment.Start) + fadeOut(tween(90)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(5.dp))
                            Text(t.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}