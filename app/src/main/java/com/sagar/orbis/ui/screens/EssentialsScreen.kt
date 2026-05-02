package com.sagar.orbis.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagar.orbis.ui.theme.*
import com.sagar.orbis.util.InstalledApp

@Composable
fun EssentialsScreen(
    essentialApps: List<InstalledApp>,
    onAppLongClick: (InstalledApp) -> Unit,
    onAddRequest: () -> Unit
) {
    val context = LocalContext.current
    
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Spacer(modifier = Modifier.height(120.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(text = "ESSENTIALS", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(48.dp))
        
        if (essentialApps.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(essentialApps, key = { it.packageName }) { app ->
                    EssentialAppCard(
                        app = app,
                        context = context,
                        onLongClick = { onAppLongClick(app) }
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AddCircle, 
                        contentDescription = null, 
                        tint = OrbisTextSecondary, 
                        modifier = Modifier.size(64.dp).clickable { onAddRequest() }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Add your daily essentials\nfrom the app drawer", 
                        color = OrbisTextSecondary, 
                        textAlign = TextAlign.Center, 
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun EssentialAppCard(app: InstalledApp, context: Context, onLongClick: () -> Unit) {
    val iconBitmap = remember(app.packageName) { app.icon.asImageBitmap() }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(OrbisGraphite.copy(alpha = 0.3f))
            .border(1.dp, OrbisGlassBorder, RoundedCornerShape(24.dp))
            .pointerInput(app.packageName) {
                detectTapGestures(
                    onTap = { 
                        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                        if (intent != null) context.startActivity(intent)
                    },
                    onLongPress = { onLongClick() }
                )
            }
            .padding(16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.name,
                modifier = Modifier.size(56.dp).shadow(12.dp, CircleShape)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = app.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
