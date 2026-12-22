package com.famispace.app.ui.screens.player

import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

internal enum class ToddlerBreatherType(val durationMs: Long) {
    BREATH(10_000L),
    ANIMAL_SOUND(12_000L),
    STRETCH(11_000L),
    BUBBLES(12_000L)
}

internal fun selectToddlerBreatherType(
    breatherIndex: Int,
    isWindDown: Boolean
): ToddlerBreatherType {
    return if (isWindDown) {
        if (breatherIndex % 2 == 0) ToddlerBreatherType.BREATH else ToddlerBreatherType.STRETCH
    } else {
        val midSessionOrder = listOf(
            ToddlerBreatherType.BREATH,
            ToddlerBreatherType.ANIMAL_SOUND,
            ToddlerBreatherType.STRETCH,
            ToddlerBreatherType.BUBBLES
        )
        midSessionOrder[breatherIndex % midSessionOrder.size]
    }
}

private data class AnimalPrompt(
    val emoji: String,
    val name: String,
    val soundLabel: String,
    val spokenText: String,
    val tint: Color
)

private val ANIMAL_PAIRS = listOf(
    AnimalPrompt("🦆", "Duck", "Quack, quack!", "The duck says quack quack!", Color(0xFFFEF3C7)) to
        AnimalPrompt("🐮", "Cow", "Moo!", "The cow says moo!", Color(0xFFE0F2FE)),
    AnimalPrompt("🐱", "Cat", "Meow!", "The cat says meow!", Color(0xFFFCE7F3)) to
        AnimalPrompt("🐶", "Dog", "Woof, woof!", "The dog says woof woof!", Color(0xFFDCFCE7)),
    AnimalPrompt("🐑", "Sheep", "Baa, baa!", "The sheep says baa baa!", Color(0xFFF3E8FF)) to
        AnimalPrompt("🐸", "Frog", "Ribbit!", "The frog says ribbit!", Color(0xFFD1FAE5))
)

private data class StretchPrompt(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val spokenText: String
)

private val MID_SESSION_STRETCHES = listOf(
    StretchPrompt(
        emoji = "🌳",
        title = "Reach up like a tree!",
        subtitle = "Stretch your arms up high, then rest them down.",
        spokenText = "Reach up tall like a tree. Now relax your arms."
    ),
    StretchPrompt(
        emoji = "👀",
        title = "Rest your eyes!",
        subtitle = "Look far away out the window for a moment.",
        spokenText = "Let's rest our eyes. Look far away."
    ),
    StretchPrompt(
        emoji = "💧",
        title = "Sip of water?",
        subtitle = "A tiny drink keeps you happy and bright.",
        spokenText = "Time for a tiny sip of water."
    ),
    StretchPrompt(
        emoji = "👐",
        title = "Wiggle your fingers!",
        subtitle = "Give your hands a gentle shake together.",
        spokenText = "Wiggle, wiggle your fingers."
    )
)

private val WIND_DOWN_STRETCHES = listOf(
    StretchPrompt(
        emoji = "🤗",
        title = "Give yourself a cozy hug",
        subtitle = "Squeeze gently and take a calm breath.",
        spokenText = "Give yourself a big cozy hug."
    ),
    StretchPrompt(
        emoji = "🐻",
        title = "Yawn like a sleepy bear",
        subtitle = "A big, soft stretch before our last story.",
        spokenText = "Big yawn like a sleepy bear."
    )
)

@Composable
private fun rememberCalmSpeaker(isMuted: Boolean): (String) -> Unit {
    val context = LocalContext.current
    var isReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        try {
            engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        engine?.language = Locale.US
                        engine?.setSpeechRate(0.86f)
                        engine?.setPitch(1.04f)
                        isReady = true
                    } catch (_: Exception) {
                        isReady = false
                    }
                }
            }
            ttsInstance = engine
        } catch (_: Exception) {
            isReady = false
        }
        onDispose {
            try {
                engine?.stop()
                engine?.shutdown()
            } catch (_: Exception) {
            }
            ttsInstance = null
            isReady = false
        }
    }

    return remember(isMuted, isReady, ttsInstance) {
        { text: String ->
            if (!isMuted && isReady && text.isNotBlank()) {
                try {
                    ttsInstance?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "toddler_breather")
                } catch (_: Exception) {
                }
            }
        }
    }
}

@Composable
internal fun ToddlerBreatherActivityCard(
    breatherType: ToddlerBreatherType,
    breatherIndex: Int,
    isWindDown: Boolean,
    isMuted: Boolean,
    nextTitle: String,
    onComplete: () -> Unit
) {
    val speak = rememberCalmSpeaker(isMuted = isMuted)
    val durationMs = breatherType.durationMs
    var completed by remember(breatherType, breatherIndex) { mutableStateOf(false) }
    val finishOnce: () -> Unit = remember(breatherType, breatherIndex) {
        {
            if (!completed) {
                completed = true
                onComplete()
            }
        }
    }

    val progress = remember(breatherType, breatherIndex) { Animatable(0f) }
    LaunchedEffect(breatherType, breatherIndex) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs.toInt(), easing = LinearEasing)
        )
        finishOnce()
    }

    val gradient = when {
        isWindDown -> listOf(Color(0xFF17183B), Color(0xFF282052))
        breatherType == ToddlerBreatherType.BUBBLES -> listOf(Color(0xFF102A36), Color(0xFF1A4352))
        breatherType == ToddlerBreatherType.ANIMAL_SOUND -> listOf(Color(0xFF1B2B2A), Color(0xFF2A443F))
        breatherType == ToddlerBreatherType.STRETCH -> listOf(Color(0xFF23253A), Color(0xFF33395A))
        else -> listOf(Color(0xFF132A2E), Color(0xFF1F4046))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradient))
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        if (isWindDown) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "🌙 Last gentle story before TV naps",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE0E7FF),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (isWindDown) 44.dp else 12.dp, bottom = 68.dp),
            contentAlignment = Alignment.Center
        ) {
            when (breatherType) {
                ToddlerBreatherType.BREATH -> BreathPauseContent(
                    isWindDown = isWindDown,
                    speak = speak
                )
                ToddlerBreatherType.ANIMAL_SOUND -> AnimalSoundPeekContent(
                    pairIndex = breatherIndex % ANIMAL_PAIRS.size,
                    speak = speak
                )
                ToddlerBreatherType.STRETCH -> StretchPromptContent(
                    prompt = if (isWindDown) {
                        WIND_DOWN_STRETCHES[breatherIndex % WIND_DOWN_STRETCHES.size]
                    } else {
                        MID_SESSION_STRETCHES[breatherIndex % MID_SESSION_STRETCHES.size]
                    },
                    speak = speak
                )
                ToddlerBreatherType.BUBBLES -> GentleBubblesContent(
                    speak = speak,
                    onAllPopped = { finishOnce() }
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Up next: $nextTitle",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD1FAE5).copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                color = if (isWindDown) Color(0xFFA5B4FC) else Color(0xFF6EE7B7),
                trackColor = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .width(200.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
        }
    }
}

@Composable
private fun BreathPauseContent(
    isWindDown: Boolean,
    speak: (String) -> Unit
) {
    var inhaling by remember { mutableStateOf(true) }

    LaunchedEffect(isWindDown) {
        if (isWindDown) {
            inhaling = true
            speak("Sleepy bear breath. Breathe in softly.")
            delay(3200L)
            inhaling = false
            speak("And breathe out slowly.")
            delay(3400L)
            inhaling = true
            speak("One more calm breath.")
        } else {
            inhaling = true
            speak("Smell the flower.")
            delay(2800L)
            inhaling = false
            speak("Blow the breeze gently.")
            delay(2800L)
            inhaling = true
            speak("Breathe in again.")
            delay(2400L)
            inhaling = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (inhaling) 1.24f else 0.86f,
        animationSpec = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
        label = "breathScale"
    )

    val outerColor = if (isWindDown) Color(0xFF818CF8) else Color(0xFF34D399)
    val innerColor = if (isWindDown) Color(0xFFC7D2FE) else Color(0xFFA7F3D0)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 360.dp)
    ) {
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(outerColor.copy(alpha = 0.22f))
            )
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .graphicsLayer {
                        scaleX = 0.92f + (scale - 0.86f) * 0.45f
                        scaleY = 0.92f + (scale - 0.86f) * 0.45f
                    }
                    .clip(CircleShape)
                    .background(innerColor.copy(alpha = 0.28f))
                    .border(2.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isWindDown && inhaling -> "🐻"
                        isWindDown -> "🌙"
                        inhaling -> "🌸"
                        else -> "🍃"
                    },
                    fontSize = 46.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = when {
                isWindDown && inhaling -> "Breathe in, sleepy bear..."
                isWindDown -> "Breathe out softly..."
                inhaling -> "Smell the flower..."
                else -> "Blow gently..."
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isWindDown) {
                "Getting cozy for our last story"
            } else {
                "Take a slow, calm breath together"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE0E7FF),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AnimalSoundPeekContent(
    pairIndex: Int,
    speak: (String) -> Unit
) {
    val pair = ANIMAL_PAIRS[pairIndex]
    val haptics = LocalHapticFeedback.current
    var activeSide by remember(pairIndex) { mutableIntStateOf(-1) }
    var tapCount by remember(pairIndex) { mutableIntStateOf(0) }

    LaunchedEffect(pairIndex) {
        speak("Tap an animal to hear its sound!")
    }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            delay(1800L)
            activeSide = -1
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 420.dp)
    ) {
        Text(
            text = "Tap to say hello!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Who makes a gentle sound?",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD1FAE5),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(pair.first, pair.second).forEachIndexed { idx, animal ->
                val isActive = activeSide == idx
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.09f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
                    label = "animalScale$idx"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (isActive) animal.tint.copy(alpha = 0.34f)
                            else Color.White.copy(alpha = 0.12f)
                        )
                        .border(
                            width = 2.dp,
                            color = if (isActive) animal.tint.copy(alpha = 0.85f)
                            else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeSide = idx
                            tapCount += 1
                            speak(animal.spokenText)
                        }
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .widthIn(min = 96.dp)
                ) {
                    Text(text = animal.emoji, fontSize = 54.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isActive) animal.soundLabel else animal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StretchPromptContent(
    prompt: StretchPrompt,
    speak: (String) -> Unit
) {
    LaunchedEffect(prompt.title) {
        speak(prompt.spokenText)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "stretchBob")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 360.dp)
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .offset(y = bobOffset.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(2.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = prompt.emoji, fontSize = 52.sp)
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = prompt.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = prompt.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE0E7FF),
            textAlign = TextAlign.Center
        )
    }
}

private data class CalmBubbleSpec(
    val xFraction: Float,
    val baseYFraction: Float,
    val sizeDp: Int,
    val tint: Color,
    val emoji: String
)

private val CALM_BUBBLES = listOf(
    CalmBubbleSpec(0.24f, 0.52f, 94, Color(0xFF7DD3FC), "🫧"),
    CalmBubbleSpec(0.52f, 0.36f, 106, Color(0xFFA7F3D0), "✨"),
    CalmBubbleSpec(0.76f, 0.58f, 90, Color(0xFFC4B5FD), "🫧")
)

@Composable
private fun GentleBubblesContent(
    speak: (String) -> Unit,
    onAllPopped: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val popped = remember { mutableStateListOf(false, false, false) }
    val allPopped = popped.all { it }

    LaunchedEffect(Unit) {
        speak("Tap the slow bubbles!")
    }

    LaunchedEffect(allPopped) {
        if (allPopped) {
            speak("So calm! Here comes the next story.")
            delay(1400L)
            onAllPopped()
        }
    }

    val driftTransition = rememberInfiniteTransition(label = "bubbleDrift")
    val drift by driftTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftY"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = if (allPopped) "All calm!" else "Pop the gentle bubbles",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (allPopped) {
                "Getting your next video ready..."
            } else {
                "Slowly tap a bubble, or just watch them float"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFBAE6FD),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val w = maxWidth
            val h = maxHeight
            CALM_BUBBLES.forEachIndexed { idx, spec ->
                val isPopped = popped[idx]
                val scale by animateFloatAsState(
                    targetValue = if (isPopped) 1.35f else 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    label = "bubbleScale$idx"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isPopped) 0f else 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    label = "bubbleAlpha$idx"
                )
                val bubbleSize = spec.sizeDp.dp
                val xPos = (w * spec.xFraction - bubbleSize / 2).coerceIn(0.dp, (w - bubbleSize).coerceAtLeast(0.dp))
                val floatOffset = if (idx % 2 == 0) drift.dp else (-drift).dp
                val yPos = (h * spec.baseYFraction - bubbleSize / 2 + floatOffset)
                    .coerceIn(0.dp, (h - bubbleSize).coerceAtLeast(0.dp))

                if (alpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .offset(x = xPos, y = yPos)
                            .size(bubbleSize)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        spec.tint.copy(alpha = 0.24f)
                                    )
                                )
                            )
                            .border(2.dp, spec.tint.copy(alpha = 0.65f), CircleShape)
                            .clickable(
                                enabled = !isPopped,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                popped[idx] = true
                                speak("Pop!")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = spec.emoji, fontSize = 30.sp)
                    }
                }
            }
        }
    }
}
