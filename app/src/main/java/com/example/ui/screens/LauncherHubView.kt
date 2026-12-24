package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.components.EmeraldMarbleSurface
import com.example.ui.components.GoldBorderBrush
import com.example.ui.components.GoldButtonBrush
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
    StudioTemplateSpec("vocal_booth", "Vocal Booth", 116, "NEW", R.drawable.tpl_vocal_booth, "tpl_vocal_booth"),
    StudioTemplateSpec("bongo_afrobeat", "Bongo Afrobeat", 104, "HOT", R.drawable.tpl_bongo_afrobeat, "tpl_bongo_afrobeat"),
    StudioTemplateSpec("trap_hiphop", "Trap Hip-Hop", 140, "PRO", R.drawable.tpl_trap_hiphop, "tpl_trap_hiphop"),
    StudioTemplateSpec("live_acoustic", "Live Acoustic", 92, "WARM", R.drawable.tpl_live_acoustic, "tpl_live_acoustic"),
    StudioTemplateSpec("podcast", "Podcast", 100, "NEW", R.drawable.tpl_podcast, "tpl_podcast")
)

/**
 * Emerald Luxury Edition Launcher Hub matching the user's exact layout:
 * - Gold laurel "B" crest header + Resume Studio + PRO badge
 * - 3 prominent cards: NEW | OPEN RECENT | BROWSE
 * - Quick Studio Templates strip with 5 real photo cards & View All dialog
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
    var showAllTemplates by remember { mutableStateOf(false) }

    EmeraldMarbleSurface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Royal-Gold Brand Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.hub_brand_crest),
                        contentDescription = "Best Classic Music Pro Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.4.dp, GoldBorderBrush, CircleShape)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = "BEST CLASSIC",
                            fontFamily = PlayfairDisplayFont,
                            fontSize = 18.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGoldBright,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "MUSIC PRO",
                            fontFamily = PlayfairDisplayFont,
                            fontSize = 16.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentAmber,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "STUDIO  •  COMPOSE  •  CREATE",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 7.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary.copy(alpha = 0.85f),
                            letterSpacing = 1.5.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Resume Studio Pill
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCC062B22))
                            .border(1.dp, GoldBorderBrush, RoundedCornerShape(50))
                            .clickable(onClick = onDismissToCurrent)
                            .padding(horizontal = 12.dp)
                            .testTag("hub_resume_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .border(1.dp, AccentAmber, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = AccentGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "Resume Studio",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // PRO Badge Circle
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0A382C))
                            .border(1.dp, AccentGoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.WorkspacePremium,
                                contentDescription = "Pro Edition",
                                tint = AccentGoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("PRO", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        }
                    }

                    // Browse shortcut icon
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC062B22))
                            .border(1.dp, BevelBorder.copy(alpha = 0.6f), CircleShape)
                            .clickable { showBrowse = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.FolderOpen,
                            contentDescription = "Browse Saved Projects",
                            tint = AccentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Middle 3 Wide Emerald-Gold Glass Action Cards: NEW | OPEN RECENT | BROWSE
            Row(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HubWideActionCard(
                    title = "NEW",
                    subtitle = "Create a new studio project",
                    badge = "NEW",
                    icon = Icons.Filled.Add,
                    showArrow = false,
                    tag = "hub_new_btn",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { onNewProject("New Project", 116) }
                )
                HubWideActionCard(
                    title = "OPEN RECENT",
                    subtitle = recentProjects.firstOrNull()?.name ?: "Continue your recent sessions",
                    badge = null,
                    icon = Icons.Filled.History,
                    showArrow = true,
                    tag = "hub_recent_btn",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenRecent
                )
                HubWideActionCard(
                    title = "BROWSE",
                    subtitle = "Explore templates, sounds & ${recentProjects.size} saved",
                    badge = null,
                    icon = Icons.Filled.SavedSearch,
                    showArrow = true,
                    tag = "hub_browse_btn",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { showBrowse = true }
                )
            }

            // Quick Studio Templates Header + 5 Photo Cards
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = AccentGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "QUICK STUDIO TEMPLATES",
                            fontFamily = PlayfairDisplayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGoldBright,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showAllTemplates = true }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("View All", fontSize = 10.5.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "View All Templates",
                            tint = AccentAmber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // 5 equal-width photo cards on wide landscape screens (scrollable on narrow phones)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    QUICK_STUDIO_TEMPLATES.forEach { tpl ->
                        HubTemplatePhotoCard(
                            template = tpl,
                            modifier = Modifier
                                .width(152.dp)
                                .fillMaxHeight(),
                            onClick = { onNewProject(tpl.title, tpl.bpm) }
                        )
                    }
                }

                // Luxury Footer Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREMIUM SOUND  •  CLASSIC QUALITY  •  ENDLESS CREATIVITY",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 6.8.sp,
                        letterSpacing = 1.1.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "EMERALD LUXURY COLLECTION",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 6.8.sp,
                        letterSpacing = 1.1.sp,
                        color = AccentAmber.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }

    if (showBrowse) {
        AlertDialog(
            onDismissRequest = { showBrowse = false },
            containerColor = ConsoleBase,
            titleContentColor = AccentGoldBright,
            title = {
                Text(
                    "Saved Projects (${recentProjects.size})",
                    fontFamily = PlayfairDisplayFont,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (recentProjects.isEmpty()) {
                    Text(
                        "No saved projects yet. Tap NEW or choose a Quick Studio Template to start recording!",
                        color = TextSecondary
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentProjects.take(10).forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StripSurface)
                                    .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        showBrowse = false
                                        onOpenProjectById(proj.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        proj.name,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${proj.trackCount} tracks • ${proj.bpm} BPM • ${fmt.format(Date(proj.updatedAtMs))}",
                                        color = TextMuted,
                                        fontSize = 9.5.sp
                                    )
                                }
                                IconButton(onClick = { onDeleteProjectById(proj.id) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = AccentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBrowse = false }) {
                    Text("Close", color = AccentGoldBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAllTemplates) {
        AlertDialog(
            onDismissRequest = { showAllTemplates = false },
            containerColor = ConsoleBase,
            titleContentColor = AccentGoldBright,
            title = {
                Text(
                    "Quick Studio Templates",
                    fontFamily = PlayfairDisplayFont,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_STUDIO_TEMPLATES.forEach { tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StripSurface)
                                .border(0.9.dp, BevelBorder.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .clickable {
                                    showAllTemplates = false
                                    onNewProject(tpl.title, tpl.bpm)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(tpl.imageRes),
                                contentDescription = tpl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 58.dp, height = 38.dp).clip(RoundedCornerShape(5.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.title, color = AccentGoldBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("${tpl.bpm} BPM • Ready FX Chain", color = TextSecondary, fontSize = 9.5.sp)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllTemplates = false }) {
                    Text("Close", color = AccentGoldBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HubWideActionCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: ImageVector,
    showArrow: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xD80A4133), Color(0xEC031E17)))
            )
            .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag)
    ) {
        // Subtle bottom decorative waveform bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .align(Alignment.BottomCenter)
        ) {
            val count = 28
            val step = size.width / count
            for (i in 0 until count) {
                val h = ((kotlin.math.sin(i * 0.72) * 0.4 + 0.52) * size.height).toFloat()
                drawRoundRect(
                    color = AccentAmber.copy(alpha = 0.14f),
                    topLeft = Offset(i * step + 1f, size.height - h),
                    size = Size((step * 0.48f).coerceAtLeast(2f), h),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(50))
                    .background(GoldButtonBrush)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(badge, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1A1408))
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF062920))
                    .border(1.6.dp, GoldBorderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = AccentGoldBright, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = PlayfairDisplayFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 9.5.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    lineHeight = 12.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showArrow) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.dp, AccentAmber.copy(alpha = 0.85f), CircleShape)
                    .background(Color(0xFF05241C)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AccentGoldBright,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun HubTemplatePhotoCard(
    template: StudioTemplateSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF04221A))
            .border(1.1.dp, GoldBorderBrush, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(template.tag)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Image(
                painter = painterResource(template.imageRes),
                contentDescription = template.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF04221A))))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GoldButtonBrush)
                    .border(0.75.dp, Color(0xFFFFEBB8), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = template.badge,
                    fontSize = 7.2.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1408)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF062C23), Color(0xFF031A14))))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.title.uppercase(),
                    fontFamily = PlayfairDisplayFont,
                    fontSize = 9.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "${template.bpm} BPM",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 8.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                    MiniGoldWaveform()
                }
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.1.dp, AccentGoldBright, CircleShape)
                    .background(Color(0xFF062B22)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Start ${template.title}",
                    tint = AccentGoldBright,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniGoldWaveform() {
    Canvas(modifier = Modifier.width(24.dp).height(9.dp)) {
        val bars = listOf(0.4f, 0.85f, 0.55f, 1.0f, 0.65f, 0.9f, 0.35f)
        val step = size.width / bars.size
        bars.forEachIndexed { i, amp ->
            val h = amp * size.height
            drawRoundRect(
                color = AccentAmber,
                topLeft = Offset(i * step, (size.height - h) / 2f),
                size = Size((step * 0.55f).coerceAtLeast(1.5f), h),
                cornerRadius = CornerRadius(1f, 1f)
            )
        }
    }
}
