package com.glassui.app.theme

import androidx.annotation.StringRes
import com.glassui.app.R
import com.glassui.app.controls.QuickTile
import kotlin.random.Random

/** A starting point for the glass alone: its colours, opacity, blur, shine and edges. */
enum class Glass(
    @param:StringRes val label: Int,
    val tint: Long,
    val accent: Long,
    val alpha: Float,
    val blur: Int,
    val shine: Float,
    val edge: EdgeStyle = EdgeStyle.PLAIN,
) {
    FROST(R.string.glass_frost, 0xFFFFFFFF, 0xFFFFFFFF, 0.28f, 40, 0.55f),
    CLEAR(R.string.glass_clear, 0xFFFFFFFF, 0xFFFFFFFF, 0.13f, 30, 0.52f),
    LIQUID(R.string.glass_liquid, 0xFFFFFFFF, 0xFFFFFFFF, 0.14f, 18, 0.85f, EdgeStyle.LIQUID),
    DARK(R.string.glass_dark, 0xFF0B141A, 0xFFFFAA82, 0.48f, 36, 0.25f),
    NEON(R.string.glass_neon, 0xFF081C28, 0xFF46F0E1, 0.45f, 30, 0.40f, EdgeStyle.NEON),
    OCEAN(R.string.glass_ocean, 0xFF0F4A6B, 0xFF7FE3FF, 0.38f, 36, 0.60f),
    ROSE(R.string.glass_rose, 0xFFFFD9E2, 0xFFFF6F9C, 0.34f, 36, 0.60f),
    GOLD(R.string.glass_gold, 0xFF2A2118, 0xFFF0C56A, 0.52f, 32, 0.45f),
    MOCHA(R.string.glass_mocha, 0xFF5A4032, 0xFFFFCFA3, 0.46f, 36, 0.35f),
    MINT(R.string.glass_mint, 0xFFC9F2DF, 0xFF2FBF8A, 0.34f, 34, 0.55f),
    ;

    fun applyTo(theme: GlassTheme) = theme.copy(
        tintArgb = tint, accentArgb = accent, tintAlpha = alpha, blurDp = blur, shine = shine, edge = edge,
        barArgb = if (luma(tint) > 0.8f) GlassTheme("").barArgb else darkened(tint),
    )

    fun isIn(theme: GlassTheme) = applyTo(theme) == theme
}

/** Complete looks, the same ones as in the design studio. */
object Presets {
    /** The approved design. */
    val CLEAR = GlassTheme("clear")

    private fun look(id: String, glass: Glass, change: GlassTheme.() -> GlassTheme) = glass.applyTo(
        GlassTheme(
            id, cornerDp = 24, dim = 0.18f, lineWidth = 2f, iconStyle = IconStyle.LINE,
            tileShape = TileShape.SQUIRCLE, layout = TileLayout.TILE, battery = BatteryStyle.CAPSULE,
            net = NetStyle.ARC, clockFont = ClockFont.REGULAR, enter = EnterStyle.CASCADE,
        ),
    ).change()

    val BALANCED = look("mine", Glass.FROST) { this }
    val ONE_UI = look("oui", Glass.FROST) {
        copy(
            battery = BatteryStyle.PILL, net = NetStyle.BOLD, iconStyle = IconStyle.FILL, layout = TileLayout.NAMES,
            tileShape = TileShape.CIRCLE, lineWidth = 2.4f, accentArgb = 0xFF5AA9FF, tintAlpha = 0.32f, cornerDp = 30,
            noteLayout = NoteLayout.CARD,
        )
    }
    val IOS = look("ios", Glass.LIQUID) {
        copy(
            battery = BatteryStyle.NUB, net = NetStyle.BAND, iconStyle = IconStyle.FILL, tileShape = TileShape.CIRCLE,
            slider = SliderStyle.VERTICAL, lineWidth = 2.2f, cornerDp = 32, shine = 0.9f, open = OpenStyle.ZOOM,
        )
    }
    val GOLD = look("gold", Glass.GOLD) {
        copy(
            battery = BatteryStyle.CIRCLE, lineWidth = 1.4f, barShape = BarShape.LINE, clockFont = ClockFont.THIN,
            batteryAccent = true, noteColour = NoteColour.MONO, header = HeaderStyle.CLOCK,
        )
    }
    val CANDY = look("candy", Glass.ROSE) {
        copy(
            battery = BatteryStyle.FACE, net = NetStyle.FAN, iconStyle = IconStyle.COLOR, layout = TileLayout.NAMES,
            tileShape = TileShape.LEAF, noteShape = TileShape.LEAF, noteColour = NoteColour.TINT,
            press = PressStyle.GLOW, enter = EnterStyle.SIDE, accentArgb = 0xFFFF7BB0,
        )
    }
    val PIXEL = look("retro", Glass.MINT) {
        copy(
            battery = BatteryStyle.SEGMENTS, net = NetStyle.PIXEL, iconStyle = IconStyle.SHARP,
            layout = TileLayout.PILL, tileShape = TileShape.SQUARE, cornerDp = 8, accentArgb = 0xFF7BE08A,
            tintArgb = 0xFF12332A, barArgb = 0xFF12332A, tintAlpha = 0.58f, enter = EnterStyle.TOGETHER,
            noteLayout = NoteLayout.LINE,
        )
    }
    val SKETCH = look("sketch", Glass.CLEAR) {
        copy(
            battery = BatteryStyle.NUMBER, iconStyle = IconStyle.HAND, layout = TileLayout.NAMES,
            tileShape = TileShape.LEAF, texture = Texture.GRAIN, lineWidth = 1.8f, clockFont = ClockFont.ARABIC,
            accentArgb = 0xFFFFCF5A, tintAlpha = 0.2f,
        )
    }
    val CITY = look("city", Glass.NEON) {
        copy(
            battery = BatteryStyle.LIQUID, iconStyle = IconStyle.GRADIENT, camera = CameraStyle.GLOW,
            press = PressStyle.GLOW, open = OpenStyle.POUR, barShape = BarShape.LINE,
        )
    }
    val SEA = look("sea", Glass.OCEAN) {
        copy(
            battery = BatteryStyle.LIQUID, net = NetStyle.BOLD, iconStyle = IconStyle.DUO, texture = Texture.IRIS,
            shine = 0.7f, camera = CameraStyle.BATTERY, open = OpenStyle.POUR, clear = ClearStyle.MELT,
        )
    }
    val MINIMAL = look("mini", Glass.CLEAR) {
        copy(
            battery = BatteryStyle.NUMBER, net = NetStyle.DOT, lineWidth = 1.4f, layout = TileLayout.PILL,
            slider = SliderStyle.THIN, noteLayout = NoteLayout.LINE, shine = 0.2f, open = OpenStyle.ZOOM,
            enter = EnterStyle.TOGETHER, tintAlpha = 0.16f,
        )
    }

    /** The approved layout in the smoky glass and light blue of One UI. */
    val SMOKE = CLEAR.copy(
        id = "smoke", tintArgb = 0xFF1C2436, barArgb = 0xFF1C2436, tintAlpha = 0.42f, accentArgb = 0xFF7DB4EE,
        blurDp = 50, shine = 0.3f, cornerDp = 28, dim = 0.16f,
    )

    val names = linkedMapOf(
        CLEAR to R.string.look_sam, SMOKE to R.string.look_smoke, BALANCED to R.string.look_mine, ONE_UI to R.string.look_oui,
        IOS to R.string.look_ios, GOLD to R.string.look_gold, CANDY to R.string.look_candy,
        PIXEL to R.string.look_retro, SKETCH to R.string.look_sketch, CITY to R.string.look_city,
        SEA to R.string.look_sea, MINIMAL to R.string.look_mini,
    )
    val all = names.keys.toList()
}

/** Takes [look] but keeps what is about habits rather than looks: the icons' order and the sides. */
fun GlassTheme.wearing(look: GlassTheme) = look.copy(tiles = tiles, swapSides = swapSides, clockAtEnd = clockAtEnd)

/** A random look. The icons' order and the sides stay. */
fun GlassTheme.surprise(random: Random = Random): GlassTheme {
    fun <T> List<T>.any() = this[random.nextInt(size)]
    return Glass.entries.any().applyTo(this).copy(
        id = "custom",
        followWallpaper = false,
        cornerDp = random.nextInt(8, MAX_CORNER_DP),
        battery = BatteryStyle.entries.any(),
        net = NetStyle.entries.any(),
        iconStyle = IconStyle.entries.any(),
        lineWidth = listOf(1.4f, 1.8f, 2.2f, 2.6f).any(),
        tileShape = TileShape.entries.any(),
        layout = TileLayout.entries.any(),
        slider = SliderStyle.entries.any(),
        texture = Texture.entries.any(),
        clockFont = ClockFont.entries.any(),
        camera = CameraStyle.entries.any(),
        noteLayout = NoteLayout.entries.any(),
        noteColour = NoteColour.entries.any(),
        noteShape = TileShape.entries.any(),
        open = OpenStyle.entries.any(),
        enter = EnterStyle.entries.any(),
        popup = PopupStyle.entries.any(),
        pages = PageStyle.entries.any(),
        press = PressStyle.entries.any(),
        clear = ClearStyle.entries.any(),
    )
}

/** Moves the icon at [from] so that it ends up at [to]. Positions outside the list change nothing. */
fun GlassTheme.moveTile(from: Int, to: Int): GlassTheme {
    if (from == to || from !in tiles.indices || to !in tiles.indices) return this
    return copy(id = "custom", tiles = tiles.toMutableList().apply { add(to, removeAt(from)) })
}

fun GlassTheme.hideTile(tile: QuickTile) = copy(id = "custom", tiles = tiles - tile)

fun GlassTheme.showTile(tile: QuickTile) = copy(id = "custom", tiles = tiles - tile + tile)
