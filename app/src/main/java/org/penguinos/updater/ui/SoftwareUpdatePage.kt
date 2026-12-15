/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package org.penguinos.updater.ui

import android.content.Context
import android.os.SystemProperties
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.penguinos.updater.R
import java.net.HttpURLConnection
import java.net.URL

/** Page text colour: white over the night sky, near black over the light one. */
@Composable
fun pageContentColor(): Color =
    if (isSystemInDarkTheme()) Color.White else Color(0xFF1C1B24)

/** A night sky with warm and cool glows, the backdrop of the software update page. */
@Composable
fun Modifier.softwareUpdateBackground(): Modifier {
    val dark = isSystemInDarkTheme()
    val base =
        if (dark) listOf(Color(0xFF14132B), Color(0xFF231C45), Color(0xFF1A1630))
        else listOf(Color(0xFFF3F0FF), Color(0xFFFBEFF5), Color(0xFFF7F2FA))
    val warm = if (dark) Color(0xFFFF6A2B).copy(alpha = 0.55f) else Color(0xFFFFA36B).copy(alpha = 0.45f)
    val rose = if (dark) Color(0xFFB9407A).copy(alpha = 0.5f) else Color(0xFFF08CB8).copy(alpha = 0.35f)
    val cool = if (dark) Color(0xFF4F63FF).copy(alpha = 0.35f) else Color(0xFF8FA2FF).copy(alpha = 0.3f)
    return this
        .background(Brush.verticalGradient(base))
        .drawBehind {
            val w = size.width
            val h = size.height
            val r = maxOf(w, h)
            drawRect(Brush.radialGradient(listOf(cool, Color.Transparent), Offset(w * 0.45f, h * 0.12f), r * 0.45f))
            drawRect(Brush.radialGradient(listOf(rose, Color.Transparent), Offset(w * 0.1f, h * 0.5f), r * 0.4f))
            drawRect(Brush.radialGradient(listOf(warm, Color.Transparent), Offset(w * 0.95f, h * 0.48f), r * 0.42f))
        }
}

/** A round glass button for the top bar. */
@Composable
fun GlassCircle(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier.size(48.dp).auroraGlass(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** The OS version, large, with the brand and the device under it. */
@Composable
fun UpdateHero(version: String, modifier: Modifier = Modifier, numberSize: TextUnit = 120.sp) {
    val content = pageContentColor()
    val device = remember { deviceName() }
    val dark = isSystemInDarkTheme()
    BoxWithConstraints(modifier) {
        // The whole version, as large as the width allows.
        val fitted = with(LocalDensity.current) {
            (maxWidth / (version.length * 0.58f).coerceAtLeast(1f)).toSp()
        }
        val size = if (fitted < numberSize) fitted else numberSize
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = version,
                maxLines = 1,
                style = TextStyle(
                    brush = Brush.linearGradient(
                        if (dark) listOf(Color.White, Color(0xFFE9D9FF), Color(0xFFC9B6FF))
                        else listOf(Color(0xFF2A2540), Color(0xFF5B4B8A), Color(0xFF8C6BD8))
                    ),
                    fontSize = size,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.03f).em,
                    lineHeight = size,
                ),
            )
            Text(
                text = stringResource(R.string.brand_name),
                color = content,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
            )
            if (device.isNotEmpty()) {
                Text(
                    text = device,
                    color = content.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                )
            }
        }
    }
}

private fun deviceName(): String =
    SystemProperties.get("ro.product.marketname").ifEmpty { android.os.Build.MODEL ?: "" }

/** The glass card holding the version and what changed. */
@Composable
fun SoftwareVersionCard(
    versionLine: String,
    details: List<String>,
    note: String?,
    aboutTitle: String,
    whatsNew: WhatsNew?,
    actions: List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier,
) {
    val content = pageContentColor()
    var expanded by rememberSaveable { mutableStateOf(true) }
    val shape = RoundedCornerShape(28.dp)
    CompositionLocalProvider(LocalContentColor provides content) {
        Column(modifier = modifier.fillMaxWidth().auroraGlass(shape)) {
            Column(Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.software_version),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = content,
                )
                Spacer(Modifier.height(6.dp))
                Text(text = versionLine, fontSize = 15.sp, color = content.copy(alpha = 0.75f))
                details.forEach {
                    Text(text = it, fontSize = 13.sp, color = content.copy(alpha = 0.65f))
                }
                if (!note.isNullOrEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = note, fontSize = 13.sp, color = content.copy(alpha = 0.85f))
                }
                if (actions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        actions.forEach { (label, onClick) ->
                            TextButton(onClick = onClick) { Text(label, color = content) }
                        }
                    }
                }
            }
            if (whatsNew != null) {
                Box(
                    Modifier.fillMaxWidth().height(1.dp).background(content.copy(alpha = 0.12f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = aboutTitle,
                        modifier = Modifier.weight(1f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = content,
                    )
                    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(content.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.rotate(turn),
                            tint = content,
                        )
                    }
                }
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (whatsNew.title.isNotEmpty()) {
                            Text(
                                text = whatsNew.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = content,
                            )
                        }
                        whatsNew.sections.forEach { section ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (section.title.isNotEmpty()) {
                                    Text(
                                        text = section.title,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = content,
                                    )
                                }
                                section.items.forEach { (title, summary) ->
                                    if (summary.isEmpty()) {
                                        Row {
                                            Text("•  ", fontSize = 14.sp, color = content.copy(alpha = 0.75f))
                                            Text(
                                                text = title,
                                                fontSize = 14.sp,
                                                color = content.copy(alpha = 0.85f),
                                            )
                                        }
                                    } else {
                                        Column {
                                            Text(
                                                text = title,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = content,
                                            )
                                            Text(
                                                text = summary,
                                                fontSize = 14.sp,
                                                color = content.copy(alpha = 0.75f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** How the bottom button shows its work: a filled share, a sweep while unknown, or nothing. */
sealed interface PillProgress {
    data object None : PillProgress
    data object Indeterminate : PillProgress
    data class Determinate(val fraction: Float) : PillProgress
}

private val PillBlue = Brush.horizontalGradient(listOf(Color(0xFF3F8CFF), Color(0xFF2366F0)))
private val PillTrack = Color(0xFFDDE8FF)
private val PillInk = Color(0xFF2366F0)

/** The full width pill at the bottom: the next step, filling up while it runs. */
@Composable
fun ProgressPill(
    label: String,
    progress: PillProgress,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
) {
    val shape = RoundedCornerShape(percent = 50)
    val fraction by animateFloatAsState(
        targetValue = (progress as? PillProgress.Determinate)?.fraction?.coerceIn(0f, 1f) ?: 1f,
        label = "pill",
    )
    val sweeping = progress is PillProgress.Indeterminate
    val sweep = if (sweeping) {
        val t = rememberInfiniteTransition(label = "sweep")
        t.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
            label = "sweep",
        ).value
    } else {
        0f
    }
    val filled = progress !is PillProgress.Determinate
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(shape)
            .background(if (filled) Color.Transparent else PillTrack)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                if (filled) {
                    drawRect(PillBlue, alpha = if (enabled || sweeping) 1f else 0.5f)
                } else {
                    clipRect(right = size.width * fraction) { drawRect(PillBlue) }
                }
                if (sweeping) {
                    val x = size.width * sweep
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent),
                            startX = x - size.width * 0.25f,
                            endX = x + size.width * 0.25f,
                        )
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val text: @Composable (Color) -> Unit = { color ->
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = color,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (filled) {
            text(Color.White)
        } else {
            // Blue ink over the track, white over the filled share.
            text(PillInk)
            Box(
                Modifier.matchParentSize().drawWithContent {
                    clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() }
                },
                contentAlignment = Alignment.Center,
            ) {
                text(Color.White)
            }
        }
    }
}

/**
 * A build's changelog from the OTA repository's what's new file: its "sections" (titled lists of
 * lines), or else its "highlights" (title and summary pairs, which the setup wizard shows too).
 */
data class WhatsNew(val title: String, val sections: List<WhatsNewSection>)

data class WhatsNewSection(val title: String, val items: List<Pair<String, String>>)

@Volatile private var cachedWhatsNew: WhatsNew? = null

@Composable
fun rememberWhatsNew(context: Context, device: String): WhatsNew? =
    produceState(cachedWhatsNew, device) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    fetchWhatsNew(context.getString(R.string.menu_changelog_url, device))
                }.getOrNull()
            }?.also { cachedWhatsNew = it }
        }
    }.value

private fun fetchWhatsNew(url: String): WhatsNew? {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val sections = json.optJSONArray("sections")?.let { list ->
            (0 until list.length()).mapNotNull { i ->
                val section = list.optJSONObject(i) ?: return@mapNotNull null
                val lines = section.optJSONArray("items")
                val items = (0 until (lines?.length() ?: 0))
                    .map { lines!!.optString(it).trim() }
                    .filter { it.isNotEmpty() }
                    .map { it to "" }
                WhatsNewSection(section.optString("title"), items).takeIf { items.isNotEmpty() }
            }
        }.orEmpty().ifEmpty {
            val list = json.optJSONArray("highlights")
            val highlights = (0 until (list?.length() ?: 0)).mapNotNull { i ->
                val item = list!!.optJSONObject(i) ?: return@mapNotNull null
                item.optString("title").takeIf { it.isNotEmpty() }
                    ?.let { it to item.optString("summary") }
            }
            if (highlights.isEmpty()) emptyList() else listOf(WhatsNewSection("", highlights))
        }
        WhatsNew(json.optString("title"), sections).takeIf {
            it.title.isNotEmpty() || it.sections.isNotEmpty()
        }
    } finally {
        connection.disconnect()
    }
}
