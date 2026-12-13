package com.appshare.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appshare.AppInfo
import com.appshare.MainViewModel
import com.appshare.ShareTarget
import com.appshare.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppShareScreen(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let(vm::offerInstall)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(scheme.primaryContainer.copy(alpha = 0.55f), scheme.background, scheme.background))),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { Header(state, vm, onInstallClick = { picker.launch(arrayOf("*/*")) }) },
            bottomBar = {
                AnimatedVisibility(
                    visible = state.selected.isNotEmpty(),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    ShareBar(state, onShare = { target -> (context as? Activity)?.let { vm.share(it, target) } })
                }
            },
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                SearchField(state.query, vm::setQuery)
                Segmented(
                    options = listOf("Your apps", "System apps"),
                    selectedIndex = if (state.showSystem) 1 else 0,
                    onSelect = { vm.setShowSystem(it == 1) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                when {
                    state.loading -> Centered { CircularProgressIndicator() }
                    state.visibleApps.isEmpty() -> Centered {
                        Text("No apps found", color = scheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.visibleApps, key = { it.packageName }) { app ->
                            AppCard(app, selected = app.packageName in state.selected, onToggle = { vm.toggle(app.packageName) })
                        }
                    }
                }
            }
        }
    }

    Dialogs(state, vm, context)
}

// ---------- Header ----------

@Composable
private fun Header(state: UiState, vm: MainViewModel, onInstallClick: () -> Unit) {
    val selecting = state.selected.isNotEmpty()
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = selecting,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "header",
        ) { isSelecting ->
            if (!isSelecting) {
                Column {
                    Text("AppShare", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (state.loading) "Loading apps…" else "${state.visibleApps.size} apps ready to share",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button3D(
                        onClick = vm::clearSelection,
                        palette = Palettes.Light,
                        shape = CircleShape,
                        depth = 4.dp,
                        contentPadding = PaddingValues(10.dp),
                    ) { Icon(Icons.Filled.Close, contentDescription = "Clear selection", modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Text("${state.selected.size} selected", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        if (selecting) {
            val allSelected = state.visibleApps.isNotEmpty() && state.visibleApps.all { it.packageName in state.selected }
            Button3D(
                onClick = if (allSelected) vm::clearSelection else vm::selectAllVisible,
                palette = if (allSelected) Palettes.Light else Palettes.Brand,
                shape = RoundedCornerShape(50),
                depth = 4.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (allSelected) Icons.Filled.Clear else AppIcons.SelectAll,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (allSelected) "Unselect all" else "Select all", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        } else {
            Button3D(
                onClick = onInstallClick,
                palette = Palettes.Brand,
                shape = CircleShape,
                depth = 4.dp,
                contentPadding = PaddingValues(12.dp),
            ) { Icon(AppIcons.Install, contentDescription = "Install a received app", modifier = Modifier.size(24.dp)) }
        }
    }
}

// ---------- Search and filter ----------

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(6.dp, CircleShape, ambientColor = scheme.primary.copy(alpha = 0.25f), spotColor = scheme.primary.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(scheme.surfaceContainerLowest)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = scheme.primary)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search apps", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Filled.Clear,
                contentDescription = "Clear search",
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable { onChange("") }.padding(2.dp),
            )
        }
    }
}

/** A pill-shaped two-way switch; the chosen side is raised like a button. */
@Composable
private fun Segmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val selected = i == selectedIndex
            val bg by animateColorAsState(if (selected) scheme.surfaceContainerLowest else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .then(if (selected) Modifier.shadow(3.dp, CircleShape) else Modifier)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------- App list ----------

@Composable
private fun AppCard(app: AppInfo, selected: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) scheme.primaryContainer else scheme.surfaceContainerLowest, label = "card")
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        shadowElevation = if (selected) 1.dp else 3.dp,
        border = if (selected) BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.6f)) else null,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.packageName, Modifier.size(48.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val details = buildList {
                        if (app.versionName.isNotBlank()) add("v${app.versionName}")
                        add(Formatter.formatShortFileSize(context, app.sizeBytes))
                    }.joinToString(" · ")
                    Text(
                        details,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (app.isSplit) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "SPLIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(scheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            CheckBubble(selected)
        }
    }
}

@Composable
private fun CheckBubble(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(28.dp)
            .then(if (selected) Modifier.shadow(4.dp, CircleShape, spotColor = Palettes.Brand.side) else Modifier)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.background(Brush.verticalGradient(listOf(Palettes.Brand.top, Palettes.Brand.bottom)))
                else Modifier.border(2.dp, scheme.outlineVariant, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

private val iconCache = LruCache<String, ImageBitmap>(200)

@Composable
private fun AppIcon(packageName: String, modifier: Modifier) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = iconCache.get(packageName), packageName) {
        if (value == null) value = withContext(Dispatchers.IO) { loadIcon(context, packageName) }
    }
    val current = icon
    if (current != null) {
        Image(current, contentDescription = null, modifier = modifier)
    } else {
        Box(modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest))
    }
}

private fun loadIcon(context: Context, packageName: String): ImageBitmap? = runCatching {
    context.packageManager.getApplicationIcon(packageName).toBitmap(144, 144).asImageBitmap()
        .also { iconCache.put(packageName, it) }
}.getOrNull()

// ---------- Share bar ----------

@Composable
private fun ShareBar(state: UiState, onShare: (ShareTarget) -> Unit) {
    val context = LocalContext.current
    val apps = state.selectedApps
    val total = Formatter.formatShortFileSize(context, apps.sumOf { it.sizeBytes })
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
        ) {
            Text(
                "Send ${apps.size} ${if (apps.size == 1) "app" else "apps"} · $total",
                style = MaterialTheme.typography.titleMedium,
            )
            if (apps.any { it.isSplit }) {
                Text(
                    "Split apps go as .apks files. Install them with AppShare on the other phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShareButton("WhatsApp", AppIcons.Chat, Palettes.WhatsApp, Modifier.weight(1f)) { onShare(ShareTarget.WhatsApp) }
                ShareButton("Bluetooth", AppIcons.Bluetooth, Palettes.Bluetooth, Modifier.weight(1f)) { onShare(ShareTarget.Bluetooth) }
                ShareButton("More", Icons.Filled.Share, Palettes.More, Modifier.weight(1f)) { onShare(ShareTarget.Other) }
            }
        }
    }
}

@Composable
private fun ShareButton(label: String, icon: ImageVector, palette: Palette3D, modifier: Modifier, onClick: () -> Unit) {
    Button3D(
        onClick = onClick,
        palette = palette,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------- Dialogs ----------

@Composable
private fun Dialogs(state: UiState, vm: MainViewModel, context: Context) {
    state.busyText?.let { text ->
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(20.dp))
                    Text(text)
                }
            },
        )
    }

    state.pendingInstall?.let { pending ->
        if (state.needsInstallPermission) {
            AlertDialog(
                onDismissRequest = vm::dismissInstall,
                title = { Text("Allow installing apps") },
                text = { Text("To install apps you receive, turn on \"Allow from this source\" for AppShare, then come back and tap Install again.") },
                confirmButton = {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
                        )
                        vm.confirmInstallLater()
                    }) { Text("Open settings") }
                },
                dismissButton = { TextButton(onClick = vm::dismissInstall) { Text("Cancel") } },
            )
        } else {
            AlertDialog(
                onDismissRequest = vm::dismissInstall,
                icon = { Icon(AppIcons.Install, contentDescription = null) },
                title = { Text("Install app?") },
                text = { Text("Install ${pending.name}? Only install apps from people you trust.") },
                confirmButton = { TextButton(onClick = vm::confirmInstall) { Text("Install") } },
                dismissButton = { TextButton(onClick = vm::dismissInstall) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
