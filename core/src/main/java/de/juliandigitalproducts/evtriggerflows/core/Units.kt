package de.juliandigitalproducts.evtriggerflows.core

import java.util.Locale

/** Distances in the unit people use where the phone is set up: miles in the US, UK, Liberia and Myanmar, km elsewhere. */
object Units {
  private val MILE_COUNTRIES = setOf("US", "GB", "LR", "MM")
  private const val KM_PER_MILE = 1.609344

  fun usesMiles(locale: Locale = Locale.getDefault()): Boolean = locale.country.uppercase() in MILE_COUNTRIES

  /** Range given in km, e.g. "312 km" or "194 mi". */
  fun range(km: Int, locale: Locale = Locale.getDefault()): String =
    if (usesMiles(locale)) "${Math.round(km / KM_PER_MILE)} mi" else "$km km"

  /** Short unit label for the range ("km" / "mi"). */
  fun rangeUnit(locale: Locale = Locale.getDefault()): String = if (usesMiles(locale)) "mi" else "km"

  /** Range value without unit in the local unit. */
  fun rangeValue(km: Int, locale: Locale = Locale.getDefault()): Long =
    if (usesMiles(locale)) Math.round(km / KM_PER_MILE) else km.toLong()

  /** Walking distance in metres, e.g. "80 m", "1.2 km", "260 ft", "0.8 mi". */
  fun distance(meters: Float, locale: Locale = Locale.getDefault()): String =
    if (usesMiles(locale)) {
      val feet = meters * 3.28084f
      if (feet < 1000) "${feet.toInt()} ft" else String.format(locale, "%.1f mi", meters / 1609.344f)
    } else {
      if (meters < 1000) "${meters.toInt()} m" else String.format(locale, "%.1f km", meters / 1000f)
    }
}
