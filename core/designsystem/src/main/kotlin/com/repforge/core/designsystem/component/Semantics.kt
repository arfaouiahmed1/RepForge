package com.repforge.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription

/** Replaces what a screen reader would say for drawings and bare numbers. */
fun Modifier.describedAs(text: String): Modifier = clearAndSetSemantics { contentDescription = text }
