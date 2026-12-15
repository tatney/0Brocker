package com.homeapp.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// ─────────────────────────────────────────────────────────────────────────────
// BRAND
// ─────────────────────────────────────────────────────────────────────────────
// Compatibility names share Hive's palette while older screens migrate to HiveBrand.
val kPrimaryRed = HiveBrand.Plum
val kPrimaryDark = HiveBrand.Plum
val kAccentTeal = HiveBrand.Plum
val kAccentPurple = HiveBrand.Plum
val kAccentGold = HiveBrand.Gold
val kWalletNavy = HiveBrand.Plum

// ─────────────────────────────────────────────────────────────────────────────
// NEUTRALS
// ─────────────────────────────────────────────────────────────────────────────
val kBackground get() = HiveBrand.Page
val kSurface = Color(0xFFFFFFFF)
val kTextPrimary get() = UiPalette.Text
val kTextSecondary get() = HiveBrand.Muted
val kDivider get() = HiveBrand.Border
val kBadgeOrange = HiveBrand.Gold

// ─────────────────────────────────────────────────────────────────────────────
// SEMANTIC VARIANTS
// ─────────────────────────────────────────────────────────────────────────────
val kPrimaryRedLight = HiveBrand.Soft
val kTealLight = HiveBrand.Soft
val kPurpleLight = HiveBrand.Soft
val kGoldLight = HiveBrand.Cream
val kBrownDark = HiveBrand.Plum
val kDarkSurface = Color(0xFF1C1C24)
val kDarkSurfaceVariant = Color(0xFF232330)
val kDarkBackground = Color(0xFF16161E)
val kSuccessLight = Color(0xFFF0F8F0)
val kTileGrey get() = HiveBrand.Input
val kIconGrey = HiveBrand.Border
val kSurfaceGrey get() = HiveBrand.Page
val kWalletNavyLight = HiveBrand.Plum
val kTealDark = HiveBrand.Plum

// ─────────────────────────────────────────────────────────────────────────────
// SURFACE / ELEVATION TINTS
// Cards stack on [kBackground]; these give each nesting level a slightly
// different plane instead of every surface being flat #FFFFFF.
// ─────────────────────────────────────────────────────────────────────────────

/** Page-level plane. */
val kSurfacePage get() = HiveBrand.Page

/** Standard card plane. */
val kSurfaceCard get() = UiPalette.Surface

/** Nested plane inside a card (rows, stat blocks). */
val kSurfaceRaised get() = HiveBrand.Input

/** Recessed plane inside a card (input fields, code blocks). */
val kSurfaceSunken get() = HiveBrand.Soft

/** Hairline used for card and divider strokes. */
val kStrokeSubtle = Color(0xFFE5E5E1)

/** Hairline used for strokes on dark surfaces. */
val kStrokeStrong = Color(0xFFD4D4DC)

// ─────────────────────────────────────────────────────────────────────────────
// SEMANTIC ACCENTS
// Success / warning / info, so status is never a raw literal at a call site.
// ─────────────────────────────────────────────────────────────────────────────
val kStatusSuccess = Color(0xFF00A88F)
val kStatusWarning = Color(0xFFF5A623)
val kStatusInfo = Color(0xFF1E7FD4)
val kStatusNeutral = Color(0xFF9AA0A6)
val kStatusDanger = Color(0xFFE5484D)

val kStatusSuccessLight = Color(0xFFE0F5F0)
val kStatusWarningLight = Color(0xFFFEF3E2)
val kStatusInfoLight = Color(0xFFE4EFFB)
val kStatusNeutralLight = Color(0xFFF0F1F3)
val kStatusDangerLight = Color(0xFFFDEBEC)

// ─────────────────────────────────────────────────────────────────────────────
// CATEGORY PALETTE
//
// Every service category owns one recognisable hue, spread around the wheel so
// adjacent categories never read as the same colour. Hues were chosen to sit
// alongside the Hive red primary without competing with it.
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The three-colour treatment for one category: the saturated [accent] used for
 * glyphs, markers and selected states; the soft [container] used for icon
 * backgrounds; and [onContainer], the readable foreground on that container.
 */
data class CategoryColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * Builds a consistent container/onContainer pair from a single accent so a new
 * category only has to declare one colour and still gets a harmonious trio.
 *
 * @param tint how far the accent is blended into the surface behind it.
 */
fun categoryColorsOf(accent: Color, tint: Float = 0.12f): CategoryColors = CategoryColors(
    accent = accent,
    container = lerp(kSurfaceCard, accent, tint),
    onContainer = accent,
)

/** Categories share the Hive accent; their labels and icons identify the service. */
private val CATEGORY_ACCENTS: List<Color> = List(17) { HiveBrand.Plum }

/**
 * Resolves the accent for a category ordinal, falling back to the Hive accent so
 * an unmapped value is still visually correct rather than crashing.
 */
fun categoryAccentAt(ordinal: Int): Color =
    CATEGORY_ACCENTS.getOrElse(ordinal) { CATEGORY_ACCENTS[0] }

/** The accent for a category ordinal, as a full [CategoryColors] trio. */
fun categoryColorsAt(ordinal: Int, tint: Float = 0.12f): CategoryColors =
    categoryColorsOf(categoryAccentAt(ordinal), tint)

// ─────────────────────────────────────────────────────────────────────────────
// PROVIDER STATUS PALETTE
// Replaces the raw 0xFFFF9800 / 0xFF2196F3 / 0xFF9E9E9E literals that were
// duplicated across the map canvas and the preview sheet.
// ─────────────────────────────────────────────────────────────────────────────

/** Full treatment for one provider availability state. */
data class StatusColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
    val label: String,
)

private fun statusOf(accent: Color, label: String): StatusColors = StatusColors(
    accent = accent,
    container = lerp(kSurfaceCard, accent, 0.15f),
    onContainer = accent,
    label = label,
)

val kStatusAvailableColors = statusOf(kStatusSuccess, "Available Now")
val kStatusBusyColors = statusOf(kStatusWarning, "Busy")
val kStatusScheduledColors = statusOf(kStatusInfo, "Scheduled")
val kStatusOfflineColors = statusOf(kStatusNeutral, "Offline")

// ─────────────────────────────────────────────────────────────────────────────
// PROPERTY PALETTE
// Listing thumbnails are derived from assetType; listing-type tags get their
// own accents so "For Rent" and "For Sale" are distinguishable at a glance.
// ─────────────────────────────────────────────────────────────────────────────
val kAssetHouse = HiveBrand.Plum
val kAssetLand = HiveBrand.Plum
val kAssetCar = HiveBrand.Muted

val kListingRent = HiveBrand.Plum
val kListingBuy = HiveBrand.Plum
