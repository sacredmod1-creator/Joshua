package com.example.exomotion.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.exomotion.R
import com.example.exomotion.data.LocalMcpServerState
import com.example.exomotion.data.TunnelConnectionState
import com.example.exomotion.model.AppPage
import com.example.exomotion.model.ExoMotionContent
import com.example.exomotion.model.LibrarySection
import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.RgbaColor
import com.example.exomotion.model.ThemeMode
import com.example.exomotion.ui.components.ColorSwatchRow
import com.example.exomotion.ui.components.EmptyStatePanel
import com.example.exomotion.ui.components.ExoCard
import com.example.exomotion.ui.components.ExoPillButton
import com.example.exomotion.ui.components.MotionWavePreview
import com.example.exomotion.ui.components.ProjectThumbnail
import com.example.exomotion.ui.theme.JetBrainsMonoFontFamily
import com.example.exomotion.ui.theme.LocalExoPalette
import com.example.exomotion.ui.theme.LoraFontFamily
import com.example.exomotion.ui.viewmodel.ExoMotionUiState

private const val OFFICIAL_SITE_URL = "https://emomotion-rho.vercel.app/"

private data class SocialLink(val label: String, val url: String, val drawableRes: Int)

private val SOCIAL_LINKS = listOf(
    SocialLink("Facebook", "https://www.facebook.com/share/1CdhZpRXpw/", R.drawable.social_facebook),
)

@Composable
fun LibraryTopBar(
    tunnelConnected: Boolean = false,
    onOpenSettings: () -> Unit,
    onOpenTunnel: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Surface(
        color = palette.panel,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = palette.text,
                    )
                }
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.drawable.brand_exomotion),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpenTunnel,
                    modifier = Modifier.testTag("home_tunnel_button"),
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (tunnelConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = stringResource(R.string.cd_tunnel_button),
                            tint = if (tunnelConnected) palette.mint else palette.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        if (tunnelConnected) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.mint),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("workspace_profile_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(94, 99, 118)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = stringResource(R.string.cd_workspace_menu),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)
        }
    }
}

@Composable
fun ExoBottomNavigationBar(
    currentPage: AppPage,
    onNavigate: (AppPage) -> Unit,
    onCreateClick: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Surface(
        color = palette.panel,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = palette.border, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(66.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                BottomNavItem(
                    label = stringResource(R.string.nav_home),
                    selected = currentPage == AppPage.Home,
                    selectedIcon = { Icon(Icons.Filled.Home, null, tint = palette.text) },
                    unselectedIcon = { Icon(Icons.Outlined.Home, null, tint = palette.textMuted) },
                    onClick = { onNavigate(AppPage.Home) },
                    modifier = Modifier.weight(1f).testTag("nav_home"),
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_tutorials),
                    selected = currentPage == AppPage.Tutorials,
                    selectedIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = palette.text) },
                    unselectedIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = palette.textMuted) },
                    onClick = { onNavigate(AppPage.Tutorials) },
                    modifier = Modifier.weight(1f).testTag("nav_tutorials"),
                )
                // Central mint create button matching ExoMotion home.rs
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = onCreateClick,
                        shape = CircleShape,
                        color = palette.mint,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("home_create_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.action_create_project),
                                tint = palette.ink,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
                BottomNavItem(
                    label = stringResource(R.string.nav_projects),
                    selected = currentPage == AppPage.Projects,
                    selectedIcon = { Icon(Icons.Filled.Folder, null, tint = palette.text) },
                    unselectedIcon = { Icon(Icons.Outlined.Folder, null, tint = palette.textMuted) },
                    onClick = { onNavigate(AppPage.Projects) },
                    modifier = Modifier.weight(1f).testTag("nav_projects"),
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_templates),
                    selected = currentPage == AppPage.Templates,
                    selectedIcon = { Icon(Icons.Filled.GridView, null, tint = palette.text) },
                    unselectedIcon = { Icon(Icons.Outlined.GridView, null, tint = palette.textMuted) },
                    onClick = { onNavigate(AppPage.Templates) },
                    modifier = Modifier.weight(1f).testTag("nav_templates"),
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: @Composable () -> Unit,
    unselectedIcon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (selected) selectedIcon() else unselectedIcon()
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.text else palette.textMuted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HomeFeedScreen(
    state: ExoMotionUiState,
    onOpenTunnel: () -> Unit,
    onOpenSample: () -> Unit,
    onOpenLesson: (Int) -> Unit,
    onExploreTutorials: () -> Unit,
    onViewAllProjects: () -> Unit,
    onOpenProject: (MotionProject) -> Unit,
    onDuplicateProject: (MotionProject) -> Unit,
    onToggleTemplate: (MotionProject) -> Unit,
    onTrashProject: (MotionProject) -> Unit,
) {
    val palette = LocalExoPalette.current
    val context = LocalContext.current
    val floatOffset = if (state.prefs.reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "brand_float")
        val y by transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "float_y",
        )
        y
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Official links card (from home.rs)
        item {
            ExoCard(cornerRadius = 14.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.home_official_kicker),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_official_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text,
                )
                Text(
                    text = stringResource(R.string.home_official_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(12.dp))
                val isLive = state.anyMcpLive
                val statusSubtitle = when {
                    state.tunnelState == TunnelConnectionState.Connected && state.localMcpState == LocalMcpServerState.Running ->
                        "Vercel + Local MCP live"
                    state.tunnelState == TunnelConnectionState.Connected ->
                        "Vercel live · ${state.prefs.tunnelServerUrl.removePrefix("https://")}"
                    state.localMcpState == LocalMcpServerState.Running ->
                        "Local live · ${state.localMcpEndpoint}"
                    else -> stringResource(R.string.home_official_site_host) + " · Local MCP"
                }
                Surface(
                    onClick = onOpenTunnel,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.officialBg,
                    border = BorderStroke(1.dp, if (isLive) palette.mint else palette.officialGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("official_site_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.brand_exomotion),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_official_site),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text,
                            )
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLive) palette.mint else palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = if (isLive) Icons.Filled.CloudDone else Icons.Filled.NorthEast,
                            contentDescription = null,
                            tint = if (isLive) palette.mint else palette.officialGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SOCIAL_LINKS.firstOrNull()?.let { fb ->
                    Surface(
                        onClick = { openExternalUrl(context, fb.url) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("official_facebook_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(fb.drawableRes),
                                contentDescription = fb.label,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fb.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Follow EmoMotion updates & community",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.NorthEast,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Welcome & Kinetic Brand Hero Card (from home.rs)
        item {
            ExoCard(cornerRadius = 12.dp, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.brand_exomotion),
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .offset(y = floatOffset.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = palette.text,
                    )
                }
                Text(
                    text = stringResource(R.string.home_start_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.text,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_start_meta),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "New to EmoMotion? Start here. Make a circle glide across the screen, move keyframes, adjust easing curves, and save your first animation.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(18.dp))
                ExoPillButton(
                    label = stringResource(R.string.action_watch_tutorial),
                    onClick = { onOpenLesson(0) },
                    testTag = "watch_tutorial_button",
                )
                Spacer(Modifier.height(10.dp))
                ExoPillButton(
                    label = stringResource(R.string.action_open_sample),
                    onClick = onOpenSample,
                    primary = true,
                    testTag = "open_sample_button",
                )
            }
        }

        // Feature Card ("Make it move")
        item {
            ExoCard(cornerRadius = 12.dp, contentPadding = PaddingValues(0.dp)) {
                MotionWavePreview(
                    variant = 1,
                    reducedMotion = state.prefs.reducedMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                )
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.home_feature_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.text,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.home_feature_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    Spacer(Modifier.height(14.dp))
                    ExoPillButton(
                        label = stringResource(R.string.action_explore_tutorials),
                        onClick = onExploreTutorials,
                        testTag = "explore_tutorials_button",
                    )
                }
            }
        }

        // Latest Projects Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_latest_projects),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onViewAllProjects) {
                    Text("See all", color = palette.accent)
                }
            }
        }

        val recent = state.activeProjects.take(3)
        if (recent.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = { Icon(Icons.Outlined.Folder, null, tint = palette.textMuted) },
                    title = stringResource(R.string.projects_empty),
                    subtitle = stringResource(R.string.projects_empty_hint),
                )
            }
        } else {
            items(recent, key = { it.id }) { project ->
                ProjectCardRow(
                    project = project,
                    selecting = false,
                    selected = false,
                    inTrash = false,
                    onOpen = { onOpenProject(project) },
                    onToggleSelect = {},
                    onDuplicate = { onDuplicateProject(project) },
                    onToggleTemplate = { onToggleTemplate(project) },
                    onTrash = { onTrashProject(project) },
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun TutorialsScreen(
    state: ExoMotionUiState,
    onOpenLesson: (Int) -> Unit,
) {
    val palette = LocalExoPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tutorials",
                        fontFamily = LoraFontFamily,
                        fontSize = 26.sp,
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onOpenLesson(0) }) {
                        Text("User guide ›", color = palette.accent)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(ExoMotionContent.TUTORIALS) { idx, item ->
                    val targetLesson = listOf(0, 3, 6)[idx]
                    ExoCard(
                        modifier = Modifier
                            .width(268.dp)
                            .clickable { onOpenLesson(targetLesson) },
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            MotionWavePreview(
                                variant = idx,
                                reducedMotion = state.prefs.reducedMotion,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Open lesson",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = item.title,
                                fontFamily = LoraFontFamily,
                                fontSize = 15.sp,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        // Getting Started / Next Steps split cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = { onOpenLesson(0) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.startedIce,
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Getting Started",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.startedIceDesc,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Steps 1 – 4",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.startedIceDesc.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
                Surface(
                    onClick = { onOpenLesson(4) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.startedLavender,
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Next Steps",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.startedLavenderDesc,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Steps 5 – 8",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.startedLavenderDesc.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Learn more",
                fontFamily = LoraFontFamily,
                fontSize = 24.sp,
                color = palette.text,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        itemsIndexed(ExoMotionContent.LESSONS) { index, lesson ->
            Surface(
                onClick = { onOpenLesson(index) },
                shape = RoundedCornerShape(12.dp),
                color = palette.panel,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                        )
                        Text(
                            text = lesson.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 2,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectsScreen(
    state: ExoMotionUiState,
    onSearchChange: (String) -> Unit,
    onSectionChange: (LibrarySection) -> Unit,
    onToggleSelectMode: () -> Unit,
    onSelectAll: () -> Unit,
    onToggleProjectSelect: (String) -> Unit,
    onRequestTrashSelected: () -> Unit,
    onRestoreSelected: () -> Unit,
    onDeleteSelectedPermanently: () -> Unit,
    onOpenProject: (MotionProject) -> Unit,
    onDuplicateProject: (MotionProject) -> Unit,
    onToggleTemplate: (MotionProject) -> Unit,
    onTrashProject: (MotionProject) -> Unit,
) {
    val palette = LocalExoPalette.current
    val items = if (state.librarySection == LibrarySection.Projects) {
        state.activeProjects
    } else {
        state.trashedProjects
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search + section tabs
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search projects") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = palette.textMuted) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, "Clear search", tint = palette.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.inputBg,
                    unfocusedContainerColor = palette.inputBg,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("projects_search_input"),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.librarySection == LibrarySection.Projects,
                    onClick = { onSectionChange(LibrarySection.Projects) },
                    label = { Text("${stringResource(R.string.projects_your_projects)} (${state.projects.count { !it.inTrash }})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                    ),
                )
                FilterChip(
                    selected = state.librarySection == LibrarySection.Trash,
                    onClick = { onSectionChange(LibrarySection.Trash) },
                    label = { Text("${stringResource(R.string.projects_trash)} (${state.projects.count { it.inTrash }})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.dangerSoft,
                        selectedLabelColor = palette.danger,
                    ),
                )
                Spacer(Modifier.weight(1f))
                if (items.isNotEmpty()) {
                    TextButton(onClick = onToggleSelectMode) {
                        Text(
                            text = if (state.selectingProjects) "Cancel" else stringResource(R.string.action_select),
                            color = palette.accent,
                        )
                    }
                }
            }
            if (state.selectingProjects) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onSelectAll) {
                        Text(stringResource(R.string.action_select_all), color = palette.text)
                    }
                    Spacer(Modifier.weight(1f))
                    if (state.librarySection == LibrarySection.Trash) {
                        TextButton(
                            onClick = onRestoreSelected,
                            enabled = state.selectedProjectIds.isNotEmpty(),
                        ) {
                            Icon(Icons.Filled.RestoreFromTrash, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_restore))
                        }
                        TextButton(
                            onClick = onDeleteSelectedPermanently,
                            enabled = state.selectedProjectIds.isNotEmpty(),
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.danger),
                        ) {
                            Text("Delete")
                        }
                    } else {
                        Button(
                            onClick = onRequestTrashSelected,
                            enabled = state.selectedProjectIds.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.dangerSoft,
                                contentColor = palette.danger,
                            ),
                        ) {
                            Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete (${state.selectedProjectIds.size})")
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                EmptyStatePanel(
                    icon = {
                        Icon(
                            imageVector = if (state.librarySection == LibrarySection.Trash) Icons.Filled.Delete else Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = palette.textMuted,
                        )
                    },
                    title = if (state.librarySection == LibrarySection.Trash) {
                        stringResource(R.string.trash_empty)
                    } else {
                        stringResource(R.string.projects_empty)
                    },
                    subtitle = if (state.librarySection == LibrarySection.Trash) {
                        stringResource(R.string.trash_empty_hint)
                    } else {
                        stringResource(R.string.projects_empty_hint)
                    },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { project ->
                    ProjectCardRow(
                        project = project,
                        selecting = state.selectingProjects,
                        selected = project.id in state.selectedProjectIds,
                        inTrash = state.librarySection == LibrarySection.Trash,
                        onOpen = { onOpenProject(project) },
                        onToggleSelect = { onToggleProjectSelect(project.id) },
                        onDuplicate = { onDuplicateProject(project) },
                        onToggleTemplate = { onToggleTemplate(project) },
                        onTrash = { onTrashProject(project) },
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ProjectCardRow(
    project: MotionProject,
    selecting: Boolean,
    selected: Boolean,
    inTrash: Boolean,
    onOpen: () -> Unit,
    onToggleSelect: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleTemplate: () -> Unit,
    onTrash: () -> Unit,
) {
    val palette = LocalExoPalette.current
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = if (selecting) onToggleSelect else if (!inTrash) onOpen else onToggleSelect,
        shape = RoundedCornerShape(12.dp),
        color = palette.panel,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.accent else palette.border,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selecting) {
                Icon(
                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (selected) "Selected" else "Unselected",
                    tint = if (selected) palette.accent else palette.textMuted,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            ProjectThumbnail(
                project = project,
                modifier = Modifier.size(width = 76.dp, height = 56.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (project.isTemplate) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Template",
                            tint = palette.folderIcon,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${project.width} × ${project.height}  ·  ${project.frameRate.numerator} fps  ·  ${String.format("%.1fs", project.durationSec)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                )
                Text(
                    text = "${project.layers.size} layers",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textDim,
                )
            }
            if (!selecting && !inTrash) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Project actions", tint = palette.textMuted)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Filled.FileCopy, null) },
                            onClick = {
                                menuOpen = false
                                onDuplicate()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (project.isTemplate) "Remove template mark" else "Save as template") },
                            leadingIcon = { Icon(Icons.Filled.Star, null) },
                            onClick = {
                                menuOpen = false
                                onToggleTemplate()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Move to Trash", color = palette.danger) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = palette.danger) },
                            onClick = {
                                menuOpen = false
                                onTrash()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TemplatesScreen(
    state: ExoMotionUiState,
    onImportFile: () -> Unit,
    onOpenProject: (MotionProject) -> Unit,
    onDuplicateProject: (MotionProject) -> Unit,
    onToggleTemplate: (MotionProject) -> Unit,
    onTrashProject: (MotionProject) -> Unit,
) {
    val palette = LocalExoPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ExoCard(cornerRadius = 14.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.UploadFile, null, tint = palette.text)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.templates_project_zip),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onImportFile,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.uploadBg,
                            contentColor = palette.uploadFg,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("templates_upload_button"),
                    ) {
                        Text(stringResource(R.string.action_upload))
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.templates_your_templates),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
        }
        val templates = state.templateProjects
        if (templates.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = { Icon(Icons.Outlined.GridView, null, tint = palette.textMuted) },
                    title = stringResource(R.string.templates_empty),
                    subtitle = stringResource(R.string.templates_empty_hint),
                )
            }
        } else {
            items(templates, key = { it.id }) { project ->
                ProjectCardRow(
                    project = project,
                    selecting = false,
                    selected = false,
                    inTrash = false,
                    onOpen = { onOpenProject(project) },
                    onToggleSelect = {},
                    onDuplicate = { onDuplicateProject(project) },
                    onToggleTemplate = { onToggleTemplate(project) },
                    onTrash = { onTrashProject(project) },
                )
            }
        }
    }
}

@Composable
fun CreateOrEditProjectDialog(
    initialTitle: String = "New Project",
    initialWidth: Int = 1080,
    initialHeight: Int = 1920,
    initialFps: Int = 30,
    initialDurationSec: Float = 8f,
    initialBackground: RgbaColor = RgbaColor.DeepNavy,
    isEdit: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (title: String, width: Int, height: Int, fps: Int, durationSec: Float, bg: RgbaColor) -> Unit,
) {
    val palette = LocalExoPalette.current
    var title by remember { mutableStateOf(initialTitle) }
    var selectedRatioIndex by remember { mutableIntStateOf(1) } // 9:16 default matching composition.rs
    var selectedRes by remember { mutableIntStateOf(1080) }
    var fps by remember { mutableIntStateOf(initialFps) }
    var durationSec by remember { mutableStateOf(initialDurationSec) }
    var bg by remember { mutableStateOf(initialBackground) }

    val (rw, rh) = ExoMotionContent.ASPECT_RATIOS[selectedRatioIndex].second
    val base = minOf(rw, rh)
    val computedW = if (isEdit && selectedRatioIndex == 1 && initialWidth != 1080) {
        ((rw * selectedRes.toFloat()) / base).toInt()
    } else {
        ((rw * selectedRes.toFloat()) / base).toInt()
    }
    val computedH = ((rh * selectedRes.toFloat()) / base).toInt()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isEdit) "Project Settings" else "Create Project",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, stringResource(R.string.action_close), tint = palette.textMuted)
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("project_title_input"),
                )
                Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(ExoMotionContent.ASPECT_RATIOS) { idx, (label, _) ->
                        FilterChip(
                            selected = selectedRatioIndex == idx,
                            onClick = { selectedRatioIndex = idx },
                            label = { Text(label) },
                        )
                    }
                }
                Text("Resolution  ($computedW × $computedH)", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExoMotionContent.RESOLUTIONS) { (value, label) ->
                        FilterChip(
                            selected = selectedRes == value,
                            onClick = { selectedRes = value },
                            label = { Text(label) },
                        )
                    }
                }
                Text("Frame Rate ($fps fps)", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(24, 25, 30, 60, 120)) { rate ->
                        FilterChip(
                            selected = fps == rate,
                            onClick = { fps = rate },
                            label = { Text("${rate}p") },
                        )
                    }
                }
                Text(
                    text = "Duration: ${String.format("%.0f s", durationSec)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textMuted,
                )
                Slider(
                    value = durationSec,
                    onValueChange = { durationSec = it },
                    valueRange = 2f..30f,
                    colors = SliderDefaults.colors(thumbColor = palette.mint, activeTrackColor = palette.mint),
                )
                Text("Background", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
                ColorSwatchRow(
                    selected = bg,
                    swatches = ExoMotionContent.BACKGROUND_SWATCHES.map { it.second },
                    onSelect = { bg = it },
                )
                Spacer(Modifier.height(6.dp))
                ExoPillButton(
                    label = if (isEdit) "APPLY CHANGES" else "CREATE PROJECT",
                    primary = true,
                    onClick = { onConfirm(title, computedW, computedH, fps, durationSec, bg) },
                    testTag = "confirm_create_project_button",
                )
            }
        }
    }
}

@Composable
fun GuidedLessonModal(
    lessonIndex: Int,
    reducedMotion: Boolean,
    onSelectLesson: (Int) -> Unit,
    onOpenSample: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    val lesson = ExoMotionContent.LESSONS[lessonIndex.coerceIn(0, ExoMotionContent.LESSONS.lastIndex)]
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = "${lessonIndex + 1} of ${ExoMotionContent.LESSONS.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(10.dp))
                MotionWavePreview(
                    variant = lessonIndex,
                    reducedMotion = reducedMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = lesson.title,
                    fontFamily = LoraFontFamily,
                    fontSize = 22.sp,
                    color = palette.text,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lesson.body,
                    fontFamily = LoraFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(18.dp))
                ExoPillButton(
                    label = if (lessonIndex == ExoMotionContent.LESSONS.lastIndex) "Open sample" else "Next step  →",
                    primary = true,
                    onClick = {
                        if (lessonIndex == ExoMotionContent.LESSONS.lastIndex) onOpenSample()
                        else onSelectLesson(lessonIndex + 1)
                    },
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (lessonIndex > 0) {
                        TextButton(onClick = { onSelectLesson(lessonIndex - 1) }) {
                            Text("Previous", color = palette.text)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(onClick = onOpenSample) {
                        Text("Open sample", color = palette.accent)
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = palette.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSheetDialog(
    state: ExoMotionUiState,
    onThemeChange: (ThemeMode) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onSnappingChange: (Boolean) -> Unit,
    onLoopingChange: (Boolean) -> Unit,
    onOpenTunnel: () -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenInfo: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, stringResource(R.string.action_close), tint = palette.textMuted)
                    }
                }
                Text("Appearance", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.name) },
                        )
                    }
                }
                HorizontalDivider(color = palette.border)
                SettingsSwitchRow("Reduce motion", state.prefs.reducedMotion, onReducedMotionChange)
                SettingsSwitchRow("Timeline snapping", state.prefs.snapping, onSnappingChange)
                SettingsSwitchRow("Loop playback", state.prefs.looping, onLoopingChange)
                HorizontalDivider(color = palette.border)
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenTunnel()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.officialBg,
                    border = BorderStroke(1.dp, palette.officialGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_tunnel_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (state.anyMcpLive) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = palette.mint,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MCP Server & Local", style = MaterialTheme.typography.titleSmall, color = palette.text)
                            Text(
                                text = when {
                                    state.localMcpState == LocalMcpServerState.Running && state.tunnelState == TunnelConnectionState.Connected ->
                                        "Local + Vercel tunnel active"
                                    state.localMcpState == LocalMcpServerState.Running ->
                                        "Local: ${state.localMcpEndpoint}"
                                    else -> state.tunnelStatusText
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = palette.mint, modifier = Modifier.size(16.dp))
                    }
                }
                Surface(
                    onClick = {
                        onDismiss()
                        onCheckUpdate()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_check_update_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Check for Updates", style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
                        Text(
                            text = "emomotion-rho.vercel.app",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = palette.accent,
                        )
                    }
                }
                listOf("About", "Privacy Settings", "Open Source Libraries", "Get Support").forEach { title ->
                    Surface(
                        onClick = { onOpenInfo(title) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surface,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalExoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.accent),
        )
    }
}

@Composable
fun ProfileWorkspaceDialog(
    projectCount: Int,
    onOpenProjects: () -> Unit,
    onImportProject: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Local workspace", style = MaterialTheme.typography.headlineSmall, color = palette.text)
                Text("$projectCount saved projects", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                Spacer(Modifier.height(4.dp))
                ExoPillButton("OPEN PROJECTS", onClick = onOpenProjects)
                ExoPillButton("IMPORT PROJECT", onClick = onImportProject)
                ExoPillButton("SETTINGS", onClick = onOpenSettings)
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.action_close), color = palette.textMuted)
                }
            }
        }
    }
}

@Composable
fun InfoModalDialog(
    title: String,
    projectCount: Int,
    effectCount: Int,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = { Text(title, color = palette.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (title) {
                    "About" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.brand_exomotion),
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("EmoMotion", style = MaterialTheme.typography.titleLarge, color = palette.text)
                                Text("Version 1.1.6 · Android Kotlin", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                        Text(
                            "Motion editor with keyframes, easing curves, 250+ bundled effects, and a Vercel MCP server tunnel hosted at emomotion-rho.vercel.app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                        Text(
                            "Library: $projectCount projects  ·  $effectCount bundled effects",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = palette.accent,
                        )
                    }
                    "Privacy Settings" -> {
                        Text(
                            "Projects and imported images are stored locally on this device. Deleted items remain in Trash until restored or permanently deleted. No analytics or advertising profiles are sent.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                    "Open Source Libraries" -> {
                        Text(
                            "Built with Jetpack Compose, Material 3, Kotlinx Serialization, DataStore, and Coil. Bundled fonts: Inter, Lora, and JetBrains Mono (SIL Open Font License 1.1).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                    else -> {
                        Text(
                            "Tap + on Home to create a blank project or tap Open Sample Project to explore keyframes and easing curves. Tap the timestamp badge on the timeline ruler to add or remove beat markers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done), color = palette.accent)
            }
        },
    )
}

@Composable
fun AppUpdateDialog(
    checking: Boolean,
    updateInfo: com.example.exomotion.data.AppUpdateInfo?,
    serverUrl: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Text(
                text = when {
                    checking -> "Checking for updates..."
                    updateInfo?.ok == true && updateInfo.updateAvailable -> "Update available"
                    updateInfo?.ok == true -> "You're up to date"
                    else -> "Update check"
                },
                color = palette.text,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Server: ${serverUrl.removePrefix("https://")}/api/update",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = palette.accent,
                )
                when {
                    checking -> {
                        Text(
                            text = "Contacting EmoMotion Vercel server...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                    updateInfo == null || !updateInfo.ok -> {
                        Text(
                            text = updateInfo?.error ?: "Could not reach the update server yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.danger,
                        )
                        Text(
                            text = "Make sure your Vercel server is deployed to emomotion-rho.vercel.app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }
                    else -> {
                        Text(
                            text = "Installed: v${updateInfo.currentVersionName} (${updateInfo.currentVersionCode})\n" +
                                "Latest: v${updateInfo.latestVersionName} (${updateInfo.latestVersionCode})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = palette.text,
                        )
                        if (updateInfo.releaseNotes.isNotEmpty()) {
                            HorizontalDivider(color = palette.border)
                            Text("What's new:", style = MaterialTheme.typography.titleSmall, color = palette.text)
                            updateInfo.releaseNotes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (updateInfo?.ok == true && updateInfo.updateAvailable) {
                Button(
                    onClick = {
                        if (updateInfo.downloadUrl.startsWith("https://", ignoreCase = true)) {
                            openExternalUrl(context, updateInfo.downloadUrl)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.mint, contentColor = palette.ink),
                    modifier = Modifier.testTag("update_download_button"),
                ) {
                    Text("Download Update")
                }
            } else {
                TextButton(onClick = onRetry, enabled = !checking) {
                    Text("Check Again", color = palette.accent)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = palette.textMuted)
            }
        },
    )
}

private fun openExternalUrl(context: android.content.Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore missing browser
    }
}
