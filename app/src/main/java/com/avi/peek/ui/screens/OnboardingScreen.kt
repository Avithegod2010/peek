package com.avi.peek.ui.screens

import android.app.Activity
import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.avi.peek.R
import com.avi.peek.data.directory.CreatorDirectory
import com.avi.peek.ui.components.LocalReduceMotion
import com.avi.peek.ui.components.colorForUsername
import com.avi.peek.util.LocalPeekHaptics
import kotlin.math.cos
import kotlin.math.sin

/**
 * First-use guide. It explains the four boundaries that matter before someone
 * follows anyone: public reads, local follows, offline copies and optional
 * sign-in. It never asks for a permission and never starts a network request.
 */
@Composable
fun OnboardingScreen(
    onFinish: (destination: String) -> Unit,
) {
    val haptics = LocalPeekHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    var languageTag by remember { mutableStateOf(applicationLanguageTag(context)) }
    val languageLabel = languageLabel(languageTag)
    val languageDescription = stringResource(R.string.onboarding_language_change, languageLabel)
    val transition = rememberInfiniteTransition(label = "onboarding")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(if (reduceMotion) 5000 else 1900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (reduceMotion) 12000 else 6000)),
        label = "orbit",
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        // The guide can be taller than a phone screen; short sections should
        // never be clipped just to keep the old single-page layout.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    // Decorative: the "PEEK" wordmark beside it already names the app.
                    Icon(
                        Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(7.dp).size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.onboarding_brand),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = TextUnit(3f, TextUnitType.Sp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.5f,
                        ),
                        radius = size.minDimension * 0.5f,
                    )
                    repeat(3) { ring ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f - ring * 0.04f),
                            radius = size.minDimension * (0.28f + ring * 0.1f),
                            center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
                        )
                    }
                    repeat(3) { dot ->
                        val angle = Math.toRadians(orbit.toDouble() + dot * 120)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.75f),
                            radius = 4.5f,
                            center = Offset(
                                center.x + cos(angle).toFloat() * size.minDimension * 0.4f,
                                center.y + sin(angle).toFloat() * size.minDimension * 0.4f,
                            ),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Decorative brand artwork, not a control or a status indicator.
                    Icon(
                        Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((40 * pulse).dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.onboarding_headline),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                lineHeight = TextUnit(38f, TextUnitType.Sp),
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.onboarding_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FeatureChip(Icons.Rounded.Lock, stringResource(R.string.onboarding_chip_local))
                FeatureChip(Icons.Rounded.CloudOff, stringResource(R.string.onboarding_chip_offline))
                FeatureChip(Icons.Rounded.AutoAwesome, stringResource(R.string.onboarding_chip_guest))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.onboarding_privacy_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))
            GuideSection(
                title = stringResource(R.string.onboarding_section_what),
                body = stringResource(R.string.onboarding_what_body),
            )
            GuideSection(
                title = stringResource(R.string.onboarding_section_follows),
                body = stringResource(R.string.onboarding_follows_body),
            )
            GuideSection(
                title = stringResource(R.string.onboarding_section_offline),
                body = stringResource(R.string.onboarding_offline_body),
            )
            GuideSection(
                title = stringResource(R.string.onboarding_section_failures),
                body = stringResource(R.string.onboarding_failures_body),
            )
            GuideSection(
                title = stringResource(R.string.onboarding_section_access),
                body = stringResource(R.string.onboarding_access_body),
            )
            GuideSection(
                title = stringResource(R.string.onboarding_section_downloads),
                body = stringResource(R.string.onboarding_downloads_body),
                last = true,
            )

            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreatorDirectory.starter.take(5).forEach { creator ->
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colorForUsername(creator.username).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            creator.name.take(1),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorForUsername(creator.username),
                        )
                    }
                }
                Text(
                    stringResource(R.string.onboarding_creators_more),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(
                onClick = {
                    haptics.tap()
                    languageTag = cycleApplicationLanguage(context)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    // The short visible label is compact; TalkBack gets an
                    // action-oriented name that also says the current language.
                    .semantics { contentDescription = languageDescription },
            ) {
                Text(
                    stringResource(R.string.onboarding_language, languageLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.onboarding_guest_recommended),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            // Recommended default: no account, no sign-in, straight to reading.
            Button(
                onClick = { haptics.confirm(); onFinish("home") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                // Icon repeats the button label, so it is decorative to TalkBack.
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.onboarding_start_browsing), style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { haptics.tap(); onFinish("discover") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                // Decorative: "Find a profile" is the accessible name.
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.onboarding_find_profile))
            }
            TextButton(
                onClick = { haptics.tap(); onFinish("discover") },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(R.string.onboarding_starter_pack),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GuideSection(title: String, body: String, last: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(3.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (!last) {
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    }
}

// Endonyms are proper names and stay in their own language in every locale.
private val onboardingLanguages = listOf(
    "" to "System",
    "en" to "English",
    "hi" to "हिन्दी",
    "es" to "Español",
    "pt" to "Português",
    "ar" to "العربية",
    "ja" to "日本語",
)

@Composable
private fun languageLabel(tag: String): String {
    if (tag.isEmpty()) return stringResource(R.string.onboarding_language_system)
    return onboardingLanguages.firstOrNull { it.first == tag }?.second
        ?: stringResource(R.string.onboarding_language_system)
}

private fun applicationLanguageTag(context: android.content.Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return ""
    val manager = context.getSystemService(LocaleManager::class.java) ?: return ""
    return manager.applicationLocales.get(0)?.language.orEmpty()
}

private fun cycleApplicationLanguage(context: android.content.Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return ""
    val manager = context.getSystemService(LocaleManager::class.java) ?: return ""
    val current = manager.applicationLocales.get(0)?.language.orEmpty()
    val index = onboardingLanguages.indexOfFirst { it.first == current }
        .let { if (it < 0) 0 else it }
    val next = onboardingLanguages[(index + 1) % onboardingLanguages.size]
    manager.applicationLocales = if (next.first.isBlank()) {
        LocaleList.getEmptyLocaleList()
    } else {
        LocaleList.forLanguageTags(next.first)
    }
    (context as? Activity)?.recreate()
    return next.first
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Decorative: the chip's text carries the meaning.
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
        }
    }
}
