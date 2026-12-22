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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
private val OnbRightBg = Color(0xFF0F131E)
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
 * Responsive for compact phone landscape heights so nothing ever clips.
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SplashBg)
            .clickable(onClick = onFinished)
            .testTag("studio_splash_view")
    ) {
        val compact = maxHeight < 400.dp

        // Top hero artwork: vinyl + crown + golden musical waves with soft bottom fade
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(if (compact) 0.54f else 0.62f)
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
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, SplashBg)))
            )
        }

        // Bottom crisp typography + animated gold loading bar (safeDrawing inset aware)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(bottom = if (compact) 8.dp else 14.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BEST CLASSIC MUSIC",
                fontFamily = PlayfairDisplayFont,
                fontSize = if (compact) 23.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (compact) 2.sp else 2.6.sp,
                color = AccentGoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(if (compact) 2.dp else 4.dp))

            // PRO badge with delicate crown icon flanked by tapering gold hairlines
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .width(if (compact) 48.dp else 64.dp)
                        .height(1.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, AccentAmber)))
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF131722))
                        .border(1.dp, AccentAmber, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CrownGlyph(color = AccentGoldBright, modifier = Modifier.size(13.dp))
                    Text(
                        text = "PRO",
                        fontFamily = PlayfairDisplayFont,
                        fontSize = if (compact) 12.sp else 14.sp,
                        letterSpacing = 2.8.sp,
                        color = AccentGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    Modifier
                        .width(if (compact) 48.dp else 64.dp)
                        .height(1.dp)
                        .background(Brush.horizontalGradient(listOf(AccentAmber, Color.Transparent)))
                )
            }

            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))

            Text(
                text = "Elegant Music. Timeless Creation.",
                fontSize = if (compact) 11.sp else 12.5.sp,
                fontStyle = FontStyle.Italic,
                color = Color(0xFF7CA9E8),
                letterSpacing = 0.5.sp
            )

            Spacer(Modifier.height(if (compact) 9.dp else 16.dp))

            // Animated gold progress bar
            Box(
                modifier = Modifier
                    .width(if (compact) 220.dp else 260.dp)
                    .height(6.dp)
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

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Loading Studio...",
                fontSize = 9.5.sp,
                color = TextSecondary,
                letterSpacing = 0.4.sp
            )
            Text(
                text = "v$versionName",
                fontSize = 8.5.sp,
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
 * 3-Page Onboarding experience styled directly from the user's mockups.
 * Bottom action buttons (Next / Back / Skip / START CREATING + dots) are ALWAYS pinned
 * visibly inside safeDrawing insets so they NEVER clip off-screen on compact phones or large fonts.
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(OnbRightBg)
            .testTag("studio_onboarding_view")
    ) {
        val compact = maxHeight < 420.dp
        Crossfade(
            targetState = page,
            animationSpec = tween(220),
            label = "onboarding_page"
        ) { idx ->
            when (idx) {
                0 -> OnboardingPageOne(
                    compact = compact,
                    onNext = { page = 1 },
                    onSkip = onSkip
                )
                1 -> OnboardingPageTwo(
                    compact = compact,
                    totalFxCount = totalFxCount,
                    onBack = { page = 0 },
                    onNext = { page = 2 },
                    onSkip = onSkip
                )
                else -> OnboardingPageThree(
                    compact = compact,
                    selected = selectedTemplate,
                    onSelect = { selectedTemplate = it },
                    onBack = { page = 1 },
                    onSkip = onSkip,
                    onStart = { onStartWithTemplate(selectedTemplate.title, selectedTemplate.bpm) }
                )
            }
        }
    }
}

@Composable
private fun OnboardingBrandMark(compact: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_brand_icon),
            contentDescription = "Brand Logo",
            modifier = Modifier
                .size(if (compact) 22.dp else 26.dp)
                .clip(RoundedCornerShape(5.dp))
                .border(0.75.dp, AccentAmberSoft, RoundedCornerShape(5.dp))
        )
        Text(
            text = "Best Classic Music",
            fontFamily = PlayfairDisplayFont,
            fontSize = if (compact) 11.sp else 13.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Pro",
            fontFamily = PlayfairDisplayFont,
            fontSize = if (compact) 11.sp else 13.sp,
            color = AccentAmber,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun OnboardingStepBadge(text: String, compact: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF141925))
            .border(1.dp, AccentAmberSoft.copy(alpha = 0.72f), RoundedCornerShape(50))
            .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 2.dp else 4.dp)
    ) {
        Text(
            text = text,
            fontSize = if (compact) 8.5.sp else 9.5.sp,
            letterSpacing = 1.2.sp,
            color = AccentGoldBright,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun GoldCurveUnderline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(6.dp).fillMaxWidth(0.65f)) {
        val p = Path().apply {
            moveTo(0f, size.height * 0.7f)
            quadraticTo(size.width * 0.45f, -size.height * 0.3f, size.width, size.height * 0.65f)
        }
        drawPath(
            path = p,
            brush = Brush.horizontalGradient(listOf(AccentAmber, AccentGoldBright, Color.Transparent)),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun GoldPillButton(
    label: String,
    showArrow: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(if (compact) 36.dp else 42.dp)
            .clip(RoundedCornerShape(50))
            .background(GoldButtonGradient)
            .border(1.dp, Color(0xFFFFE5B8), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 18.dp else 22.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF151820),
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
        if (showArrow) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF151820),
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
    }
}

@Composable
private fun OnboardingDots(current: Int, total: Int = 3, showCounter: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 0 until total) {
            val active = i == current
            Box(
                modifier = Modifier
                    .width(if (active) 20.dp else 6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) AccentGoldBright else Color(0xFF394154))
            )
        }
        if (showCounter) {
            Spacer(Modifier.width(5.dp))
            Text("${current + 1} of $total", fontSize = 9.5.sp, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun OnboardingPageOne(
    compact: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left hero visual with seamless feathered fade into OnbRightBg
        Box(
            modifier = Modifier
                .weight(0.52f)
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
                    .width(68.dp)
                    .align(Alignment.CenterEnd)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, OnbRightBg)))
            )
        }

        // Right column: pinned top brand mark, scrollable copy, PINNED bottom Next/Skip/Dots
        Column(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .background(OnbRightBg)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                .padding(horizontal = if (compact) 14.dp else 22.dp, vertical = if (compact) 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            OnboardingBrandMark(compact = compact, modifier = Modifier.align(Alignment.End))

            // Middle content (scrolls gracefully on extreme font scales — never pushes Next off-screen!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingStepBadge("• 01  RECORD & CREATE", compact = compact)
                Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                Text(
                    text = "Record Your",
                    fontFamily = PlayfairDisplayFont,
                    fontSize = if (compact) 23.sp else 30.sp,
                    color = TextPrimary,
                    lineHeight = if (compact) 26.sp else 34.sp
                )
                Text(
                    text = "Classic",
                    fontFamily = PlayfairDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (compact) 25.sp else 32.sp,
                    color = AccentAmber,
                    lineHeight = if (compact) 27.sp else 34.sp
                )
                GoldCurveUnderline()
                Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
                Text(
                    text = "Record vocals, instruments and beats in multitrack studio with unlimited tracks.",
                    fontSize = if (compact) 11.sp else 12.sp,
                    color = TextSecondary,
                    lineHeight = if (compact) 15.sp else 17.sp
                )
            }

            // ALWAYS-VISIBLE pinned bottom action row: Next -> | Skip + Dots
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GoldPillButton(
                        label = "Next",
                        onClick = onNext,
                        testTag = "onb_next_1",
                        compact = compact
                    )
                    Text(
                        text = "Skip",
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        color = TextSecondary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("onb_skip_1")
                    )
                }
                OnboardingDots(current = 0)
            }
        }
    }
}

@Composable
private fun OnboardingPageTwo(
    compact: Boolean,
    totalFxCount: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(0.49f)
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
                    .width(68.dp)
                    .align(Alignment.CenterEnd)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, OnbRightBg)))
            )
        }

        Column(
            modifier = Modifier
                .weight(0.51f)
                .fillMaxHeight()
                .background(OnbRightBg)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = if (compact) 8.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            OnboardingBrandMark(compact = compact, modifier = Modifier.align(Alignment.End))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingStepBadge("02 — MIX LIKE A PRO", compact = compact)
                Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
                Text(
                    text = "Mix With",
                    fontFamily = PlayfairDisplayFont,
                    fontSize = if (compact) 21.sp else 27.sp,
                    color = TextPrimary,
                    lineHeight = if (compact) 23.sp else 29.sp
                )
                Text(
                    text = "Pro Effects",
                    fontFamily = PlayfairDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (compact) 22.sp else 28.sp,
                    color = AccentAmber,
                    lineHeight = if (compact) 24.sp else 30.sp
                )
                Text(
                    text = "$totalFxCount pro effects — Grand Tune Pro, Grand Reverb, EQ Pro, Compressor",
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    color = TextSecondary,
                    lineHeight = 13.sp
                )

                Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
                FxHighlightRow(Icons.Filled.Mic, "Grand Tune Pro", "Perfect pitch & auto key detection", Color(0xFF6BA6FF), compact)
                FxHighlightRow(Icons.Filled.GraphicEq, "Grand Reverb", "Lush 8-line concert hall & shimmer", AccentAmber, compact)
                FxHighlightRow(Icons.Filled.Equalizer, "Grand EQ Pro", "Precision control for every frequency", Color(0xFF6BA6FF), compact)
                FxHighlightRow(Icons.Filled.Speed, "Grand Compressor", "Punchy, polished and balanced mixes", AccentAmber, compact)
            }

            // ALWAYS-VISIBLE pinned bottom row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OnboardingDots(current = 1, showCounter = false)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onBack)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("onb_back_2"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Text("Back", fontSize = if (compact) 11.sp else 12.sp, color = TextSecondary)
                    }
                    GoldPillButton("Next", onClick = onNext, testTag = "onb_next_2", compact = compact)
                    Text(
                        text = "Skip",
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        color = TextSecondary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 4.dp)
                            .testTag("onb_skip_2")
                    )
                }
            }
        }
    }
}

@Composable
private fun FxHighlightRow(icon: ImageVector, title: String, subtitle: String, tint: Color, compact: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 1.5.dp else 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 25.dp else 30.dp)
                .clip(CircleShape)
                .background(Color(0xFF171C28))
                .border(1.dp, tint.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(if (compact) 13.dp else 15.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = if (compact) 10.5.sp else 11.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
            Text(subtitle, fontSize = if (compact) 8.5.sp else 9.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.Check, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun OnboardingPageThree(
    compact: Boolean,
    selected: OnboardingTemplate,
    onSelect: (OnboardingTemplate) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnbRightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = if (compact) 8.dp else 12.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingBrandMark(compact = compact)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onBack)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("onb_back_3"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text("Back", fontSize = 11.sp, color = TextSecondary)
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("onb_skip_3"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Skip", fontSize = 11.5.sp, color = TextSecondary)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Skip", tint = TextSecondary, modifier = Modifier.size(13.dp))
                }
            }
        }

        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left 2x2 Template Photography Cards
            Column(
                modifier = Modifier.weight(0.53f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                ) {
                    TemplatePhotoCard(OnboardingTemplates[0], selected.id == "vocal", compact, { onSelect(OnboardingTemplates[0]) }, Modifier.weight(1f).fillMaxHeight())
                    TemplatePhotoCard(OnboardingTemplates[1], selected.id == "bongo", compact, { onSelect(OnboardingTemplates[1]) }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                ) {
                    TemplatePhotoCard(OnboardingTemplates[2], selected.id == "trap", compact, { onSelect(OnboardingTemplates[2]) }, Modifier.weight(1f).fillMaxHeight())
                    TemplatePhotoCard(OnboardingTemplates[3], selected.id == "acoustic", compact, { onSelect(OnboardingTemplates[3]) }, Modifier.weight(1f).fillMaxHeight())
                }
            }

            // Right copy (scrollable) + PINNED Start Creating CTA
            Column(
                modifier = Modifier.weight(0.47f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    OnboardingStepBadge("03  |  START FAST", compact = compact)
                    Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
                    Text(
                        text = "Start With",
                        fontFamily = PlayfairDisplayFont,
                        fontSize = if (compact) 22.sp else 29.sp,
                        color = TextPrimary,
                        lineHeight = if (compact) 24.sp else 32.sp
                    )
                    Text(
                        text = "Templates",
                        fontFamily = PlayfairDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (compact) 24.sp else 31.sp,
                        color = AccentAmber,
                        lineHeight = if (compact) 26.sp else 33.sp
                    )
                    GoldCurveUnderline()
                    Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
                    Text(
                        text = "Choose Vocal Booth, Bongo Afrobeat, Trap or Live Acoustic and start creating in seconds.",
                        fontSize = if (compact) 10.sp else 11.5.sp,
                        color = TextSecondary,
                        lineHeight = if (compact) 14.sp else 16.sp
                    )
                    Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TemplateBenefit(Icons.Filled.Bolt, "Instant Setup")
                        TemplateBenefit(Icons.Filled.AccessTime, "Ready to Use")
                        TemplateBenefit(Icons.Filled.Tune, "Customizable")
                    }
                }

                // ALWAYS-VISIBLE Start Creating button + dots
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
                ) {
                    GoldPillButton(
                        label = "START CREATING",
                        onClick = onStart,
                        testTag = "onb_start_creating",
                        compact = compact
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
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF151924))
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = if (isSelected) AccentGoldBright else Color(0xFF2D3548),
                shape = RoundedCornerShape(9.dp)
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
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(AccentGoldBright),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color(0xFF151820), modifier = Modifier.size(12.dp))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141822))
                .padding(horizontal = 7.dp, vertical = if (compact) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    template.title,
                    fontFamily = PlayfairDisplayFont,
                    fontSize = if (compact) 10.5.sp else 12.sp,
                    color = if (isSelected) AccentGoldBright else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    template.subtitle,
                    fontSize = if (compact) 7.5.sp else 8.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.dp, if (isSelected) AccentGoldBright else Color(0xFF454E63), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isSelected) AccentGoldBright else TextSecondary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
private fun TemplateBenefit(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, contentDescription = label, tint = AccentAmber, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 8.5.sp, color = TextSecondary, maxLines = 1)
    }
}
