package com.jyotish.sakha.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage

// ============================================================================
// SCRIPT-AWARE TYPOGRAPHY
//
// The app ships in English and Nepali, and the caps label — tracked, short,
// sitting above a title — is the one place where the two scripts genuinely
// disagree. Latin gains structure from caps and tracking. Devanagari is
// unicase, so uppercasing does nothing, and letter-spacing pulls apart the
// conjuncts that make a word legible.
//
// The treatment therefore switches as a unit: case and tracking are either
// both on or both off. These two helpers are how a call site asks for that,
// instead of writing the `if (language == NEPALI)` test out again.
// ============================================================================

/** Caps for Latin, the string untouched for Devanagari. */
fun displayCaps(text: String, language: Language): String =
    if (language == Language.NEPALI) text else text.uppercase()

/**
 * The tracking that belongs with [displayCaps]: [default] for Latin, none for
 * Devanagari.
 */
fun capsTracking(default: TextUnit, language: Language): TextUnit =
    if (language == Language.NEPALI) 0.sp else default

/** [displayCaps] for the common case: inside a composable, language implied. */
@Composable
@ReadOnlyComposable
fun displayCaps(text: String): String = displayCaps(text, LocalLanguage.current)

/** [capsTracking] for the common case: inside a composable, language implied. */
@Composable
@ReadOnlyComposable
fun capsTracking(default: TextUnit = 1.2.sp): TextUnit =
    capsTracking(default, LocalLanguage.current)
