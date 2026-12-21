package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ProjectSummary
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cubasis-inspired studio launcher hub (matches user's Screenshot_20261222-011316.png):
 * Three centered large square icon tiles: NEW, OPEN RECENT, BROWSE
 * plus a bottom horizontal strip of quick studio templates.
 */
@Composable
fun LauncherHubView(
    recentProjects: List<ProjectSummary>,
    lastProjectName: String,
    onNewProject: (String, Int) -> Unit,
    onOpenRecent: () -> Unit,
    onOpenProjectById: (String) -> Unit,
    onDeleteProjectById: (String) -> Unit,
    onDismissToCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBrowse by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF28202F), Color(0xFF1A1820), Color(0xFF141414))
                )
            )
    ) {
        // Subtle top brand bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.GraphicEq, contentDescription = "Best Classic Music Pro", tint = AccentAmber, modifier = Modifier.size(20.dp))
                Text(
                    "BEST CLASSIC MUSIC PRO",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
            }
            TextButton(onClick = onDismissToCurrent) {
                Text("Resume Studio ▸", color = AccentAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Center 3 Big Square Cards: NEW | OPEN RECENT | BROWSE
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-26).dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HubActionCard(
                title = "NEW",
                subtitle = "Empty Session",
                icon = Icons.Filled.Add,
                accent = AccentAmber,
                tag = "hub_new_btn",
                onClick = { onNewProject("New Project", 116) }
            )
            HubActionCard(
                title = "OPEN RECENT",
                subtitle = recentProjects.firstOrNull()?.name ?: lastProjectName,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                accent = AccentGreen,
                tag = "hub_recent_btn",
                onClick = onOpenRecent
            )
            HubActionCard(
                title = "BROWSE",
                subtitle = "${recentProjects.size} Saved",
                icon = Icons.Filled.Menu,
                accent = AccentCyan,
                tag = "hub_browse_btn",
                onClick = { showBrowse = true }
            )
        }

        // Bottom Studio Templates Strip matching Screenshot bottom row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color(0xDD1A1A1D))
                .border(1.dp, Color(0xFF333338))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "QUICK STUDIO TEMPLATES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubTemplateTile("VOCAL BOOTH", "116 BPM • Auto Tune", Color(0xFF2B6CB0), "NEW") {
                    onNewProject("Vocal Booth", 116)
                }
                HubTemplateTile("BONGO / AFROBEAT", "104 BPM • Full Kit", Color(0xFFC53030), "HOT") {
                    onNewProject("Afrobeat Session", 104)
                }
                HubTemplateTile("TRAP / HIP-HOP", "140 BPM • Heavy Sub", Color(0xFF6B46C1), "PRO") {
                    onNewProject("Trap Session", 140)
                }
                HubTemplateTile("LIVE ACOUSTIC", "92 BPM • Warm Tape", Color(0xFFD97706), "WARM") {
                    onNewProject("Acoustic Session", 92)
                }
                HubTemplateTile("PODCAST / VOICE", "100 BPM • Denoise", Color(0xFF047857), "CLEAN") {
                    onNewProject("Podcast Edit", 100)
                }
            }
        }
    }

    if (showBrowse) {
        AlertDialog(
            onDismissRequest = { showBrowse = false },
            containerColor = Color(0xFF242424),
            titleContentColor = AccentAmber,
            title = { Text("Saved Projects (${recentProjects.size})", fontWeight = FontWeight.Bold) },
            text = {
                if (recentProjects.isEmpty()) {
                    Text("No saved projects yet. Tap NEW to start recording your first session!", color = TextSecondary)
                } else {
                    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentProjects.take(10).forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF303030))
                                    .border(1.dp, Color(0xFF454545), RoundedCornerShape(4.dp))
                                    .clickable {
                                        showBrowse = false
                                        onOpenProjectById(proj.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${proj.trackCount} tracks • ${proj.bpm} BPM • ${fmt.format(Date(proj.updatedAtMs))}", color = TextMuted, fontSize = 9.5.sp)
                                }
                                IconButton(
                                    onClick = { onDeleteProjectById(proj.id) }
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete project", tint = AccentRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBrowse = false }) { Text("Close", color = AccentAmber) }
            }
        )
    }
}

@Composable
private fun HubActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .size(width = 136.dp, height = 130.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xCC2C2B33))
            .border(1.2.dp, Color(0xFF565363), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(2.5.dp, accent, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(subtitle, color = TextMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HubTemplateTile(
    title: String,
    subtitle: String,
    color: Color,
    badge: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 148.dp, height = 66.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.72f), Color(0xFF202024))))
            .border(1.dp, color.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 8.sp, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(3.dp))
                .background(AccentGreen)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(badge, color = ChassisDeep, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}
