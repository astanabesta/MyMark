package com.mymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkSurface
import com.mymark.app.ui.theme.fluidClickable

/**
 * Create — custom frames live here (mirrors the reference app).
 * "New frame" currently opens the editor with the Classic template;
 * the drag-to-design custom frame builder is the next milestone
 * (see docs/TEMPLATES.md roadmap).
 */
@Composable
fun CreateScreen(onNewFrame: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color.Black).padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 120.dp)) {
        Text("Create", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp)
        Spacer(Modifier.height(20.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MyMarkSurface)
                .fluidClickable { onNewFrame() }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(MyMarkGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.Black)
            }
            Spacer(Modifier.padding(horizontal = 8.dp))
            Column(Modifier.weight(1f)) {
                Text("New frame", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Design your own frame with live photo details.", color = Color(0xFFA79E8E), fontSize = 13.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFFA79E8E))
        }

        Spacer(Modifier.height(28.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Your custom frames will appear here.", color = Color(0xFFA79E8E), fontSize = 14.sp)
        }
    }
}
