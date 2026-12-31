package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ProjectSummary
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudioTemplateSpec(
    val id: String,
    val title: String,
    val bpm: Int,
    val badge: String,
    val imageRes: Int,
    val tag: String
)

val QUICK_STUDIO_TEMPLATES = listOf(
    StudioTemplateSpec("vocal_booth", "Vocal Booth", 116, "VOC", R.drawable.tpl_vocal_booth, "tpl_vocal_booth"),
    StudioTemplateSpec("bongo_afrobeat", "Bongo Afrobeat", 104, "HOT", R.drawable.tpl_bongo_afrobeat, "tpl_bongo_afrobeat"),
    StudioTemplateSpec("trap_hiphop", "Trap Hip-Hop", 140, "PRO", R.drawable.tpl_trap_hiphop, "tpl_trap_hiphop"),
    StudioTemplateSpec("live_acoustic", "Live Acoustic", 92, "WARM", R.drawable.tpl_live_acoustic, "tpl_live_acoustic"),
    StudioTemplateSpec("podcast", "Podcast", 100, "TALK", R.drawable.tpl_podcast, "tpl_podcast")
)

/**
 * Best Classic Music Pro — Project Hub (dark matte charcoal #1A1E24 + vivid orange #F57518 + gold crown).
 */
@Composable
fun LauncherHubView(
    recentProjects: List<ProjectSummary>,
    lastProjectName: String,
    onNewProject: (String, Int) -> Unit,
    onOpenRecent: () -> Unit,
    onOpenProjectById: (String) -> Unit,
    onDeleteProjectById: (String) -> Unit,
    onDuplicateProjectById: (String) -> Unit = {},
    onRenameProjectById: (String, String) -> Unit = { _, _ -> },
    onDismissToCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBrowse by remember { mutableStateOf(false) }
    var renameProjectTarget by remember { mutableStateOf<ProjectSummary?>(null) }
    var renameProjectInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1E24))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF171A1F))
                .border(1.dp, Color(0xFF363D47), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CrownGlyph(
                    color = Color(0xFFF5A623),
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Best Classic ", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                        Text("Music Pro", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AccentAmber)
                    }
                    Text("PROJECT HUB  •  $lastProjectName", fontFamily = JetBrainsMonoFont, fontSize = 7.5.sp, color = TextMuted)
                }
            }

            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFE65D0E), Color(0xFFF57518))))
                    .border(0.8.dp, Color(0xFFFFA54F), RoundedCornerShape(6.dp))
                    .clickable(onClick = onDismissToCurrent)
                    .padding(horizontal = 14.dp)
                    .testTag("hub_resume_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Open Studio", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // Action Row: New | Open Recent | Saved Projects
        Row(
            modifier = Modifier
                .weight(0.40f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubActionCard("New Project", "Start empty multitrack session", Icons.Filled.Add, true, "hub_new_btn", Modifier.weight(1f).fillMaxHeight()) {
                onNewProject("Untitled", 120)
            }
            HubActionCard("Open Recent", recentProjects.firstOrNull()?.name ?: "Continue last session", Icons.Filled.History, false, "hub_recent_btn", Modifier.weight(1f).fillMaxHeight()) {
                onOpenRecent()
            }
            HubActionCard("Saved (${recentProjects.size})", "Browse & manage saved projects", Icons.Filled.FolderOpen, false, "hub_browse_btn", Modifier.weight(1f).fillMaxHeight()) {
                showBrowse = true
            }
        }

        // Templates Section
        Column(
            modifier = Modifier
                .weight(0.60f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF22272E))
                .border(1.dp, Color(0xFF363D47), RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(AccentAmber))
                Text("PROJECT TEMPLATES", fontFamily = SpaceGroteskFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 0.7.sp)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_STUDIO_TEMPLATES.forEach { tpl ->
                    Column(
                        modifier = Modifier
                            .width(150.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF252A31))
                            .border(0.9.dp, Color(0xFF363D47), RoundedCornerShape(6.dp))
                            .clickable { onNewProject(tpl.title, tpl.bpm) }
                            .testTag(tpl.tag)
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Image(
                                painter = painterResource(tpl.imageRes),
                                contentDescription = tpl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = tpl.badge,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AccentAmber)
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1A1E24))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.title, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tpl.bpm} BPM", fontFamily = JetBrainsMonoFont, fontSize = 7.4.sp, color = AccentAmber)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }

    if (showBrowse) {
        AlertDialog(
            onDismissRequest = { showBrowse = false },
            containerColor = Color(0xFF22272E),
            titleContentColor = AccentAmber,
            title = { Text("Saved Projects (${recentProjects.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                if (recentProjects.isEmpty()) {
                    Text("No saved projects yet. Start a new project or pick a template.", color = TextSecondary, fontSize = 11.sp)
                } else {
                    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        recentProjects.take(10).forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF2B3139))
                                    .border(0.8.dp, Color(0xFF3A424D), RoundedCornerShape(5.dp))
                                    .clickable { showBrowse = false; onOpenProjectById(proj.id) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${proj.trackCount} tracks • ${proj.bpm} BPM • ${fmt.format(Date(proj.updatedAtMs))}", color = TextMuted, fontSize = 8.5.sp)
                                }
                                IconButton(
                                    onClick = {
                                        renameProjectTarget = proj
                                        renameProjectInput = proj.name
                                    }
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename", tint = AccentCyan, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDuplicateProjectById(proj.id) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", tint = AccentGoldBright, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteProjectById(proj.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = AccentRed, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBrowse = false }) { Text("Close", color = AccentAmber, fontWeight = FontWeight.Bold) }
            }
        )
    }

    renameProjectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameProjectTarget = null },
            containerColor = Color(0xFF22272E),
            titleContentColor = AccentGoldBright,
            title = { Text("Rename Project", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameProjectInput,
                    onValueChange = { if (it.length <= 26) renameProjectInput = it },
                    singleLine = true,
                    label = { Text("Project name", fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentAmber,
                        unfocusedBorderColor = Color(0xFF4C5566),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("rename_project_input")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProjectById(target.id, renameProjectInput)
                    renameProjectTarget = null
                }) {
                    Text("Save", color = AccentAmber, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameProjectTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun HubActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted) Brush.verticalGradient(listOf(Color(0xFF2E2219), Color(0xFF241B14)))
                else Brush.verticalGradient(listOf(Color(0xFF2B3139), Color(0xFF23282F)))
            )
            .border(
                width = if (highlighted) 1.2.dp else 1.dp,
                color = if (highlighted) AccentAmber else Color(0xFF363D47),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (highlighted) AccentAmber else Color(0xFF1A1E24))
                .border(0.9.dp, if (highlighted) Color(0xFFFFA54F) else Color(0xFF424A56), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = if (highlighted) Color.White else AccentAmber,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = SpaceGroteskFont, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
            Text(subtitle, fontSize = 8.5.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
