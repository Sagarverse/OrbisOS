package com.sagar.orbis.ui.screens

import android.content.Context
import android.content.Intent
import android.util.Log
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagar.orbis.util.AppManager
import com.sagar.orbis.util.InstalledApp
import com.sagar.orbis.ui.theme.*
import com.sagar.orbis.ui.components.SevenSegmentClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DisplayMode { CLOCK, STOPWATCH }

@Composable
fun OrbisHomeScreen(
    onAssistantTrigger: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    var allApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isDrawerOpen by remember { mutableStateOf(false) }
    
    var displayMode by remember { mutableStateOf(DisplayMode.CLOCK) }
    var timeDigits by remember { mutableStateOf("00:00") }
    var amPmString by remember { mutableStateOf("") }
    var dateString by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableStateOf("") }

    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchMillis by remember { mutableStateOf(0L) }
    
    var lastTapTime by remember { mutableStateOf(0L) }
    var tapCount by remember { mutableStateOf(0) }

    var appToUnpinHome by remember { mutableStateOf<InstalledApp?>(null) }
    var appToUnpinEssential by remember { mutableStateOf<InstalledApp?>(null) }
    var notificationMessage by remember { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState(initialPage = 0) { 2 }

    val filteredApps = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) allApps else allApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val pinnedApps = remember(allApps) { allApps.filter { it.isPinned } }
    val essentialApps = remember(allApps) { allApps.filter { it.isEssential } }

    fun loadApps(force: Boolean = false) {
        if (isLoadingApps && !force) return
        isLoadingApps = true
        coroutineScope.launch { 
            try {
                val apps = AppManager.getInstalledApps(context, force)
                allApps = apps
            } finally {
                isLoadingApps = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadApps()
        val digitsFormat = SimpleDateFormat("hh:mm", Locale.getDefault())
        val amPmFormat = SimpleDateFormat("a", Locale.getDefault())
        val dateFormat = SimpleDateFormat("MMMM d", Locale.getDefault())
        val dayFormat = SimpleDateFormat("EEEE", Locale.getDefault())
        while (true) {
            val now = Date()
            if (displayMode == DisplayMode.CLOCK) {
                timeDigits = digitsFormat.format(now)
                amPmString = amPmFormat.format(now).uppercase()
                dateString = dateFormat.format(now).uppercase()
                dayOfWeek = dayFormat.format(now).uppercase()
                delay(1000)
            } else {
                if (stopwatchRunning) { delay(100); stopwatchMillis += 100 } else { delay(500) }
                val minutes = (stopwatchMillis / 60000).toInt()
                val seconds = ((stopwatchMillis % 60000) / 1000).toInt()
                timeDigits = String.format("%02d:%02d", minutes, seconds)
                amPmString = "STOPWATCH"
            }
        }
    }

    LaunchedEffect(isDrawerOpen) {
        if (isDrawerOpen && allApps.isEmpty()) loadApps(true)
    }

    BackHandler(enabled = isDrawerOpen || pagerState.currentPage != 0) {
        if (isDrawerOpen) isDrawerOpen = false 
        else if (pagerState.currentPage != 0) coroutineScope.launch { pagerState.animateScrollToPage(0) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !isDrawerOpen
        ) { pageIndex ->
            when (pageIndex) {
                0 -> {
                    // HOME SCREEN
                    Box(modifier = Modifier
                        .fillMaxSize()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                if (delta < -30 && !isDrawerOpen) {
                                    isDrawerOpen = true
                                }
                            }
                        )
                        .pointerInput(Unit) {
                            // High-precision gesture handling
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                var totalDrag = Offset.Zero
                                var assistantTriggered = false
                                
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.first()
                                    val dragChange = change.position - change.previousPosition
                                    totalDrag += dragChange
                                    
                                    // Swipe RIGHT (Positive X) -> Trigger Assistant and CONSUME
                                    if (totalDrag.x > 20 && Math.abs(totalDrag.x) > Math.abs(totalDrag.y) && !isDrawerOpen && !assistantTriggered) {
                                        change.consume()
                                        assistantTriggered = true
                                        onAssistantTrigger()
                                    } 
                                    
                                    // Swipe LEFT (Negative X) -> DON'T consume, allowing the parent Pager to see it
                                    // We only consume if it's clearly a right-swipe
                                    if (totalDrag.x > 0) {
                                        change.consume() // Consume all right-drags to keep screen still
                                    }
                                    
                                } while (event.changes.any { it.pressed })
                            }
                        }
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 60.dp, start = 24.dp, end = 24.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Neural Core Trigger (Top Left)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(OrbisGraphite.copy(alpha = 0.4f))
                                        .border(1.dp, OrbisMatrixGreen.copy(alpha = 0.3f), CircleShape)
                                        .clickable { 
                                            Log.d("OrbisHome", "Neural Core Clicked")
                                            onAssistantTrigger() 
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Pulsing Core
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(OrbisMatrixGreen)
                                    )
                                    // Inner Ring
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .border(1.dp, OrbisMatrixGreen.copy(alpha = 0.4f), CircleShape)
                                    )
                                    // Outer Glow
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(OrbisMatrixGreen.copy(alpha = 0.15f), Color.Transparent)
                                                )
                                            )
                                    )
                                }

                                IconButton(onClick = onOpenSettings, modifier = Modifier.clip(CircleShape).background(OrbisGraphite.copy(alpha = 0.4f))) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
                                }
                            }
                            Spacer(modifier = Modifier.height(40.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pointerInput(displayMode) {
                                detectTapGestures(onTap = {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTime < 500) tapCount++ else tapCount = 1
                                    lastTapTime = now
                                    when {
                                        tapCount == 3 && displayMode == DisplayMode.CLOCK -> { displayMode = DisplayMode.STOPWATCH; stopwatchRunning = true; tapCount = 0 }
                                        tapCount == 2 && displayMode == DisplayMode.STOPWATCH -> { displayMode = DisplayMode.CLOCK; stopwatchRunning = false; stopwatchMillis = 0; tapCount = 0 }
                                        tapCount == 1 && displayMode == DisplayMode.STOPWATCH -> { coroutineScope.launch { delay(300); if (tapCount == 1) { stopwatchRunning = !stopwatchRunning; tapCount = 0 } } }
                                    }
                                })
                            }) {
                                SevenSegmentClock(time = timeDigits, activeColors = listOf(Color.Red, Color.White, Color.White, Color.White), digitWidth = 36.dp, digitHeight = 64.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(text = amPmString, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (displayMode == DisplayMode.STOPWATCH) OrbisMatrixGreen else Color.White.copy(alpha = 0.6f), letterSpacing = 1.sp)
                                    if (displayMode == DisplayMode.CLOCK) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(text = "$dayOfWeek, $dateString", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OrbisMatrixGreen.copy(alpha = 0.8f), letterSpacing = 2.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(60.dp))
                            if (pinnedApps.isNotEmpty()) {
                                Text(text = "FAVORITES", color = OrbisTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 20.dp)) {
                                    items(pinnedApps, key = { it.packageName }) { app -> AppRowItem(app = app, context = context, onLongClick = { appToUnpinHome = app }) }
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { Text("Swipe up to add favorites", color = OrbisTextSecondary, fontWeight = FontWeight.Light) }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 32.dp).clickable { isDrawerOpen = true }) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = Color.White.copy(alpha = 0.5f))
                                Text("ALL APPS", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            }
                        }
                    }
                }
                1 -> {
                    EssentialsScreen(
                        essentialApps = essentialApps,
                        onAppLongClick = { appToUnpinEssential = it },
                        onAddRequest = { isDrawerOpen = true }
                    )
                }
            }
        }

        // App Drawer
        AnimatedVisibility(visible = isDrawerOpen, enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(400, easing = FastOutSlowInEasing)) + fadeIn(), exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(400, easing = FastOutSlowInEasing)) + fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(OrbisBlack).draggable(orientation = Orientation.Vertical, state = rememberDraggableState { delta -> if (delta > 20) isDrawerOpen = false })) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.Center) {
                        Box(modifier = Modifier.size(40.dp, 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).clickable { isDrawerOpen = false })
                    }
                    OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 24.dp), placeholder = { Text("Search apps...", color = OrbisTextSecondary) }, leadingIcon = { Icon(Icons.Default.Search, tint = OrbisMatrixGreen, contentDescription = null) }, colors = TextFieldDefaults.colors(focusedContainerColor = OrbisGraphite, unfocusedContainerColor = OrbisGraphite, focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedIndicatorColor = OrbisMatrixGreen.copy(alpha = 0.5f), unfocusedIndicatorColor = Color.Transparent), shape = RoundedCornerShape(20.dp), singleLine = true)
                    if (isLoadingApps && allApps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(color = OrbisMatrixGreen, modifier = Modifier.size(24.dp)); Spacer(modifier = Modifier.height(16.dp)); Text("Loading apps...", color = OrbisTextSecondary) }
                        }
                    } else if (allApps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Info, contentDescription = null, tint = OrbisTextSecondary, modifier = Modifier.size(48.dp)); Spacer(modifier = Modifier.height(16.dp)); Text("No apps found. Try reloading.", color = OrbisTextSecondary, textAlign = TextAlign.Center); Button(onClick = { loadApps(true) }, colors = ButtonDefaults.buttonColors(containerColor = OrbisGraphite)) { Text("Reload Apps") } }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 100.dp)) {
                            items(filteredApps, key = { it.packageName }) { app -> AppRowItem(app = app, context = context, holdDurationMs = 3000, showEssentialIcon = true, onLongClick = { if (!app.isPinned) { AppManager.togglePin(context, app.packageName, true); loadApps(); notificationMessage = "${app.name} pinned to home" } }, onEssentialToggle = { val newState = !app.isEssential; AppManager.toggleEssential(context, app.packageName, newState); loadApps(); notificationMessage = if (newState) "${app.name} added to essentials" else "${app.name} removed from essentials" }) }
                        }
                    }
                }
            }
        }

        // Popups and Notifiers
        AnimatedVisibility(visible = notificationMessage != null, enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(), exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(), modifier = Modifier.align(Alignment.TopCenter).padding(top = 50.dp)) {
            Row(modifier = Modifier.clip(CircleShape).background(OrbisGraphite).border(1.dp, OrbisMatrixGreen.copy(alpha = 0.5f), CircleShape).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OrbisMatrixGreen, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(10.dp)); Text(text = notificationMessage ?: "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        if (appToUnpinHome != null) { ConfirmationPopup(title = "Remove Favorite", message = "Remove ${appToUnpinHome?.name} from home screen?", onConfirm = { appToUnpinHome?.let { AppManager.togglePin(context, it.packageName, false); loadApps() }; appToUnpinHome = null }, onCancel = { appToUnpinHome = null }) }
        if (appToUnpinEssential != null) { ConfirmationPopup(title = "Remove Essential", message = "Remove ${appToUnpinEssential?.name} from essential apps?", onConfirm = { appToUnpinEssential?.let { AppManager.toggleEssential(context, it.packageName, false); loadApps() }; appToUnpinEssential = null }, onCancel = { appToUnpinEssential = null }) }
    }
}

@Composable
fun ConfirmationPopup(title: String, message: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickable { onCancel() }, contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth(0.85f).clip(RoundedCornerShape(32.dp)).background(OrbisGraphite).border(1.dp, OrbisGlassBorder, RoundedCornerShape(32.dp)).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium); Spacer(modifier = Modifier.height(12.dp)); Text(text = message, color = OrbisTextSecondary, fontSize = 15.sp, textAlign = TextAlign.Center); Spacer(modifier = Modifier.height(32.dp)); Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.6f)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Remove", color = Color.White) }; Spacer(modifier = Modifier.height(8.dp)); TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = Color.White) }
        }
    }
}

@Composable
fun AppRowItem(
    app: InstalledApp,
    context: Context,
    holdDurationMs: Long = 500,
    showEssentialIcon: Boolean = false,
    onLongClick: () -> Unit = {},
    onEssentialToggle: () -> Unit = {}
) {
    val iconBitmap = remember(app.packageName) { app.icon.asImageBitmap() }
    val coroutineScope = rememberCoroutineScope()
    var isBeingHeld by remember { mutableStateOf(false) }
    var holdCompleted by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (isBeingHeld) OrbisMatrixGreen.copy(alpha = 0.15f) else OrbisGraphite.copy(alpha = 0.5f)).border(width = 1.dp, color = if (isBeingHeld) OrbisMatrixGreen.copy(alpha = 0.3f) else Color.Transparent, shape = RoundedCornerShape(20.dp))
            .pointerInput(app.packageName) {
                detectTapGestures(
                    onTap = { if (!holdCompleted) { val intent = context.packageManager.getLaunchIntentForPackage(app.packageName); if (intent != null) context.startActivity(intent) } },
                    onPress = {
                        isBeingHeld = true
                        holdCompleted = false
                        val job = coroutineScope.launch { delay(holdDurationMs); onLongClick(); holdCompleted = true; isBeingHeld = false }
                        try { awaitRelease() } finally { job.cancel(); isBeingHeld = false; coroutineScope.launch { delay(100); holdCompleted = false } }
                    }
                )
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(bitmap = iconBitmap, contentDescription = app.name, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(modifier = Modifier.width(20.dp))
        Text(text = app.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
        
        if (showEssentialIcon) {
            IconButton(onClick = onEssentialToggle) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (app.isEssential) OrbisMatrixGreen else Color.White.copy(alpha = 0.2f)
                )
            }
        }
    }
}
