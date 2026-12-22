package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.delay

private val SplashBg = Color(0xFF0D1017)
private val GoldGradient = Brush.horizontalGradient(
    listOf(Color(0xFFC49A52), Color(0xFFF3D9A6), Color(0xFFD5AB64))
)
private val GoldButtonGradient = Brush.horizontalGradient(
    listOf(Color(0xFFE7C78C), Color(0xFFD1A45E))
)

/**
 * Official launch splash screen matching the user's design:
 * Glowing vinyl + crown + gold musical waves, serif title, PRO crown badge,
 * italic slate-blue tagline, live animated gold progress bar, and version footer.
 */
@Composable
fun StudioSplashView(
    versionName: String = "2.8",
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetProgress by remember { mutableFloatStateOf(0.08f) }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        delay(80)
        targetProgress = 1f
        delay(1750)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashBg)
            .clickable(onClick = onFinished)
            .testTag("studio_splash_view")
    ) {
        // Top hero artwork: vinyl + crown + golden musical waves with soft bottom fade
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.62f)
                .align(Alignment.TopCenter)
        ) {
            Image(
                painter = painterResource(R.drawable.splash_vinyl_hero),
                contentDescription = "Best Classic Music Pro Vinyl Emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, SplashBg))
                    )
            )
        }

        // Bottom crisp typography + animated gold loading bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BEST CLASSIC MUSIC",
                fontFamily = PlayfairDisplayFont,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.6.sp,
                color = AccentGoldBright,
                maxLines = 1
            )

            Spacer(Modifier.height(4.dp))

            // PRO badge with delicate crown icon flanked by tapering gold hairlines
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .width(64.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Color.Transparent, AccentAmber))
                        )
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF131722))
                        .border(1.dp, AccentAmber, RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrownGlyph(color = AccentGoldBright, modifier = Modifier.size(15.dp))
                    Text(
                        text = "PRO",
                        fontFamily = PlayfairDisplayFont,
                        fontSize = 14.sp,
                        letterSpacing = 3.sp,
                        color = AccentGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    Modifier
                        .width(64.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(listOf(AccentAmber, Color.Transparent))
                        )
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Elegant Music. Timeless Creation.",
                fontSize = 12.5.sp,
                fontStyle = FontStyle.Italic,
                color = Color(0xFF7CA9E8),
                letterSpacing = 0.6.sp
            )

            Spacer(Modifier.height(16.dp))

            // Animated gold progress bar
            Box(
                modifier = Modifier
                    .width(260.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF141822))
                    .border(1.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(GoldGradient)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Loading Studio...",
                fontSize = 10.sp,
                color = TextSecondary,
                letterSpacing = 0.4.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "v$versionName",
                fontSize = 9.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun CrownGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.1f, h * 0.8f)
            lineTo(w * 0.05f, h * 0.3f)
            lineTo(w * 0.3f, h * 0.56f)
            lineTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.7f, h * 0.56f)
            lineTo(w * 0.95f, h * 0.3f)
            lineTo(w * 0.9f, h * 0.8f)
            close()
        }
        drawPath(p, color = color)
        drawLine(color, Offset(w * 0.12f, h * 0.92f), Offset(w * 0.88f, h * 0.92f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
    }
}

data class OnboardingTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val bpm: Int,
    val imageRes: Int
)

private val OnboardingTemplates = listOf(
    OnboardingTemplate("vocal", "Vocal Booth", "Podcast • Voice • Demos", 100, R.drawable.tpl_vocal_booth),
    OnboardingTemplate("bongo", "Bongo Afrobeat", "Afrobeat • Groove • Percussion", 108, R.drawable.tpl_bongo_afrobeat),
    OnboardingTemplate("trap", "Trap Hip-Hop", "Trap • Hip-Hop • Beats", 132, R.drawable.tpl_trap_hiphop),
    OnboardingTemplate("acoustic", "Live Acoustic", "Guitar • Piano • Live Takes", 92, R.drawable.tpl_live_acoustic)
)

/**
 * 3-Page Onboarding experience styled directly from the user's mockups:
 * Page 1: Record Your Classic
 * Page 2: Mix With Pro Effects
 * Page 3: Start With Templates
 */
@Composable
fun StudioOnboardingView(
    totalFxCount: Int = 54,
    onSkip: () -> Unit,
    onStartWithTemplate: (name: String, bpm: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableIntStateOf(0) }
    var selectedTemplate by remember { mutableStateOf(OnboardingTemplates.first()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0C1018), Color(0xFF131826), Color(0xFF0E121B))
                )
            )
            .testTag("studio_onboarding_view")
    ) {
        Crossfade(
            targetState = page,
            animationSpec = tween(220),
            label = "onboarding_page"
        ) { idx ->
            when (idx) {
                0 -> OnboardingPageOne(
                    onNext = { page = 1 },
                    onSkip = onSkip
                )
                1 -> OnboardingPageTwo(
                    totalFxCount = totalFxCount,
                    onBack = { page = 0 },
                    onNext = { page = 2 },
                    onSkip = onSkip
                )
                else -> OnboardingPageThree(
                    selected = selectedTemplate,
                    onSelect = { selectedTemplate = it },
                    onSkip = onSkip,
                    onStart = { onStartWithTemplate(selectedTemplate.title, selectedTemplate.bpm) }
                )
            }
        }
    }
}

@Composable
private fun OnboardingBrandMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_brand_icon),
            contentDescription = "Brand Logo",
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.75.dp, AccentAmberSoft, RoundedCornerShape(6.dp))
        )
        Text(
            text = "Best Classic Music ",
            fontFamily = PlayfairDisplayFont,
            fontSize = 13.sp,
            color = TextPrimary
        )
        Text(
            text = "Pro",
            fontFamily = PlayfairDisplayFont,
            fontSize = 13.sp,
            color = AccentAmber,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun OnboardingStepBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF141925))
            .border(1.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.5.sp,
            letterSpacing = 1.6.sp,
            color = AccentGoldBright,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GoldCurveUnderline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(8.dp).fillMaxWidth(0.68f)) {
        val p = Path().apply {
            moveTo(0f, size.height * 0.7f)
            quadraticTo(size.width * 0.45f, -size.height * 0.3f, size.width, size.height * 0.65f)
        }
        drawPath(
            path = p,
            brush = Brush.horizontalGradient(listOf(AccentAmber, AccentGoldBright, Color.Transparent)),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun GoldPillButton(
    label: String,
    showArrow: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(GoldButtonGradient)
            .border(1.dp, Color(0xFFFFE5B8), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF151820),
            letterSpacing = 0.5.sp
        )
        if (showArrow) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF151820),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun OnboardingDots(current: Int, total: Int = 3, showCounter: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until total) {
            val active = i == current
            Box(
                modifier = Modifier
                    .width(if (active) 22.dp else 7.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) AccentGoldBright else Color(0xFF394154))
            )
        }
        if (showCounter) {
            Spacer(Modifier.width(6.dp))
            Text("${current + 1} of $total", fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun OnboardingPageOne(
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left hero visual (user's exact multitrack DAW + mic + piano graphic)
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
        ) {
            Image(
                painter = painterResource(R.drawable.onb_hero_1),
                contentDescription = "Multitrack Recording Studio",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(56.dp)
                    .align(Alignment.CenterEnd)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF0E121B))))
            )
        }

        // Right content column
        Column(
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OnboardingBrandMark(modifier = Modifier.align(Alignment.End))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OnboardingStepBadge("• 01  RECORD & CREATE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Record Your",
                    fontFamily = PlayfairDisplayFont,
                    fontSize = 32.sp,
                    color = TextPrimary,
                    lineHeight = 36.sp
                )
                Text(
                    text = "Classic",
                    fontFamily = PlayfairDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 34.sp,
                    color = AccentAmber,
                    lineHeight = 36.sp
                )
                GoldCurveUnderline()
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Record vocals, instruments and beats in multitrack studio with unlimited tracks.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    GoldPillButton("Next", onClick = onNext, testTag = "onb_next_1")
                    Text(
                        text = "Skip",
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("onb_skip_1")
                    )
                }
            }

            OnboardingDots(current = 0)
        }
    }
}

@Composable
private fun OnboardingPageTwo(
    totalFxCount: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight()
        ) {
            Image(
                painter = painterResource(R.drawable.onb_hero_2),
                contentDescription = "Pro Mixing Console and Effects",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(56.dp)
                    .align(Alignment.CenterEnd)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF0E121B))))
            )
        }

        Column(
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OnboardingBrandMark(modifier = Modifier.align(Alignment.End))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                OnboardingStepBadge("02 — MIX LIKE A PRO")
                Text(
                    text = "Mix With",
                    fontFamily = PlayfairDisplayFont,
                    fontSize = 27.sp,
                    color = TextPrimary,
                    lineHeight = 29.sp
                )
                Text(
                    text = "Pro Effects",
                    fontFamily = PlayfairDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 28.sp,
                    color = AccentAmber,
                    lineHeight = 30.sp
                )
                Text(
                    text = "$totalFxCount pro effects — Grand Tune Pro, Grand Reverb, EQ Pro, Compressor",
                    fontSize = 10.5.sp,
                    color = TextSecondary
                )

                Spacer(Modifier.height(4.dp))
                FxHighlightRow(Icons.Filled.Mic, "Grand Tune Pro", "Perfect pitch & auto key detection", Color(0xFF6BA6FF))
                FxHighlightRow(Icons.Filled.GraphicEq, "Grand Reverb", "Lush 8-line concert hall & shimmer", AccentAmber)
                FxHighlightRow(Icons.Filled.Equalizer, "Grand EQ Pro", "Precision control for every frequency", Color(0xFF6BA6FF))
                FxHighlightRow(Icons.Filled.Speed, "Grand Compressor", "Punchy, polished and balanced mixes", AccentAmber)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OnboardingDots(current = 1, showCounter = false)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onBack)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("onb_back_2"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextSecondary, modifier = Modifier.size(15.dp))
                        Text("Back", fontSize = 12.sp, color = TextSecondary)
                    }
                    GoldPillButton("Next", onClick = onNext, testTag = "onb_next_2", modifier = Modifier.height(38.dp))
                    Text(
                        text = "Skip",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FxHighlightRow(icon: ImageVector, title: String, subtitle: String, tint: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(0xFF171C28))
                .border(1.dp, tint.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(15.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
            Text(subtitle, fontSize = 9.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.Check, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun OnboardingPageThree(
    selected: OnboardingTemplate,
    onSelect: (OnboardingTemplate) -> Unit,
    onSkip: () -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingBrandMark()
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("onb_skip_3"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Skip", fontSize = 12.sp, color = TextSecondary)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Skip", tint = TextSecondary, modifier = Modifier.size(14.dp))
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left 2x2 Template Photography Cards
            Column(
                modifier = Modifier.weight(0.52f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TemplatePhotoCard(OnboardingTemplates[0], selected.id == "vocal", { onSelect(OnboardingTemplates[0]) }, Modifier.weight(1f).fillMaxHeight())
                    TemplatePhotoCard(OnboardingTemplates[1], selected.id == "bongo", { onSelect(OnboardingTemplates[1]) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TemplatePhotoCard(OnboardingTemplates[2], selected.id == "trap", { onSelect(OnboardingTemplates[2]) }, Modifier.weight(1f).fillMaxHeight())
                    TemplatePhotoCard(OnboardingTemplates[3], selected.id == "acoustic", { onSelect(OnboardingTemplates[3]) }, Modifier.weight(1f).fillMaxHeight())
                }
            }

            // Right copy + Start Creating CTA
            Column(
                modifier = Modifier.weight(0.48f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OnboardingStepBadge("03  |  START FAST")
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Start With",
                        fontFamily = PlayfairDisplayFont,
                        fontSize = 30.sp,
                        color = TextPrimary,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = "Templates",
                        fontFamily = PlayfairDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 32.sp,
                        color = AccentAmber,
                        lineHeight = 34.sp
                    )
                    GoldCurveUnderline()
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Choose Vocal Booth, Bongo Afrobeat, Trap or Live Acoustic and start creating in seconds.",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }

                // 3 feature badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TemplateBenefit(Icons.Filled.Bolt, "Instant Setup")
                    TemplateBenefit(Icons.Filled.AccessTime, "Ready to Use")
                    TemplateBenefit(Icons.Filled.Tune, "Customizable")
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoldPillButton(
                        label = "START CREATING",
                        onClick = onStart,
                        testTag = "onb_start_creating",
                        modifier = Modifier.height(44.dp)
                    )
                    OnboardingDots(current = 2)
                }
            }
        }
    }
}

@Composable
private fun TemplatePhotoCard(
    template: OnboardingTemplate,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF151924))
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = if (isSelected) AccentGoldBright else Color(0xFF2D3548),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag("onb_tpl_${template.id}")
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Image(
                painter = painterResource(template.imageRes),
                contentDescription = template.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AccentGoldBright),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color(0xFF151820), modifier = Modifier.size(13.dp))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141822))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    template.title,
                    fontFamily = PlayfairDisplayFont,
                    fontSize = 12.sp,
                    color = if (isSelected) AccentGoldBright else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    template.subtitle,
                    fontSize = 8.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.dp, if (isSelected) AccentGoldBright else Color(0xFF454E63), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isSelected) AccentGoldBright else TextSecondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun TemplateBenefit(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = label, tint = AccentAmber, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 9.sp, color = TextSecondary)
    }
}
