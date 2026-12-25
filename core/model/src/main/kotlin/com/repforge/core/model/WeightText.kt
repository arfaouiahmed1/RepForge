package com.repforge.core.model

import java.text.NumberFormat
import java.util.Locale

/** The number alone, such as "82.5", with the decimal mark of [locale] and no trailing zeros. */
fun Weight.format(unit: WeightUnit, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }.format(value(unit))
