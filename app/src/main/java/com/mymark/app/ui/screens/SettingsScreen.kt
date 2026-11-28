package com.mymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mymark.app.editor.EditorState
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkSurface
import com.mymark.app.ui.theme.fluidClickable

/** Settings — mirrors the reference app's list, wired to real state where MyMark has some. */
@Composable
fun SettingsScreen(editorState: EditorState) {
    Column(
        Modifier.fillMaxSize().background(Color.Black)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        Text("Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp)
        Spacer(Modifier.height(4.dp))

        SettingRow(Icons.Filled.CameraAlt, "Camera settings", null)
        SettingRow(Icons.Filled.Tune, "Custom Parameters", null)
        SettingRow(Icons.Filled.Photo, "Photo settings", "4000px · JPG 90% · Exif data On")
        SettingRow(Icons.Filled.Lightbulb, "Usage Tips", null)
        SettingRow(Icons.Filled.Shield, "Permissions", "Photo picker only — no broad storage access")
        SettingRow(Icons.Filled.Language, "Language", "English")
        SettingRow(
            Icons.Filled.PrivacyTip, "Signature",
            "© ${editorState.signature.ifBlank { "not set" }} — edit it in Editor → Text"
        )
        SettingRow(Icons.Filled.Info, "About", "MyMark 1.1.0 · Fluid-motion watermark studio")
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MyMarkSurface)
            .fluidClickable { /* Detail screens are roadmap; rows press fluidly today */ }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MyMarkGold)
        Spacer(Modifier.padding(horizontal = 7.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp)
            if (subtitle != null) Text(subtitle, color = Color(0xFFA79E8E), fontSize = 12.5.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFFA79E8E))
    }
}
