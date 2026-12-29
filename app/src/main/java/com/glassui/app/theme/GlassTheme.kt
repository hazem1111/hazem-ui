package com.glassui.app.theme

import com.glassui.app.controls.QuickTile
import kotlin.math.max
import kotlinx.serialization.Serializable

const val MAX_BLUR_DP = 60
const val MAX_CORNER_DP = 40

/** Below this the system icons under the bar show through. */
const val MIN_BAR_ALPHA = 0.4f

val ICON_SCALES = 0.75f..1.35f
val LINE_WIDTHS = 1f..3.2f
val COLUMNS = 3..5
val BAR_SCALES = 0.85f..1.25f
val NOTE_SCALES = 0.85f..1.25f
val SPEEDS = 0.5f..1.5f

/** Everything the user can change about how the glass looks. */
@Serializable
data class GlassTheme(
    val id: String,
    val blurDp: Int = 30,
    val tintArgb: Long = 0xFFFFFFFF,
    val tintAlpha: Float = 0.13f,
    val shine: Float = 0.52f,
    val accentArgb: Long = 0xFFFFFFFF,
    val cornerDp: Int = 27,
    val dim: Float = 0.12f,
    val barAlpha: Float = 0.92f,
    val barArgb: Long = 0xFF16203A,
    val battery: BatteryStyle = BatteryStyle.PILL,
    val followWallpaper: Boolean = false,
    /** False: icons open from the right half of the bar and notifications from the left half. */
    val swapSides: Boolean = false,
    /** The icons shown, in order. The first two are the large ones; whatever is missing is hidden. */
    val tiles: List<QuickTile> = QuickTile.entries,
    val iconStyle: IconStyle = IconStyle.SOFT,
    val iconScale: Float = 1f,
    /** On the icons' 24-unit grid. */
    val lineWidth: Float = 2.2f,
    val tileShape: TileShape = TileShape.CIRCLE,
    val layout: TileLayout = TileLayout.GROUP,
    val columns: Int = 4,
    val slider: SliderStyle = SliderStyle.THICK,
    val header: HeaderStyle = HeaderStyle.NONE,
    val texture: Texture = Texture.SMOOTH,
    val edge: EdgeStyle = EdgeStyle.PLAIN,
    val barShape: BarShape = BarShape.FULL,
    val barScale: Float = 1f,
    val net: NetStyle = NetStyle.BOLD,
    val batteryAccent: Boolean = false,
    val clockFont: ClockFont = ClockFont.BOLD,
    val clockAtEnd: Boolean = false,
    val camera: CameraStyle = CameraStyle.NONE,
    val noteLayout: NoteLayout = NoteLayout.STACK,
    val noteColour: NoteColour = NoteColour.GLASS,
    val noteShape: TileShape = TileShape.SQUIRCLE,
    val noteScale: Float = 1f,
    val open: OpenStyle = OpenStyle.SPRING,
    val enter: EnterStyle = EnterStyle.TOGETHER,
    val popup: PopupStyle = PopupStyle.GROW,
    val pages: PageStyle = PageStyle.SLIDE,
    val press: PressStyle = PressStyle.SQUASH,
    val clear: ClearStyle = ClearStyle.FADE,
    val speed: Float = 1f,
) {
    fun sanitized() = copy(
        blurDp = blurDp.coerceIn(0, MAX_BLUR_DP),
        tintAlpha = tintAlpha.coerceIn(0f, 0.9f),
        shine = shine.coerceIn(0f, 1f),
        cornerDp = cornerDp.coerceIn(0, MAX_CORNER_DP),
        dim = dim.coerceIn(0f, 0.9f),
        barAlpha = barAlpha.coerceIn(MIN_BAR_ALPHA, 1f),
        tiles = tiles.distinct(),
        iconScale = iconScale.coerceIn(ICON_SCALES),
        lineWidth = lineWidth.coerceIn(LINE_WIDTHS),
        columns = columns.coerceIn(COLUMNS),
        barScale = barScale.coerceIn(BAR_SCALES),
        noteScale = noteScale.coerceIn(NOTE_SCALES),
        speed = speed.coerceIn(SPEEDS),
    )
}

/** How to draw text on the glass so it can be read. [dim] is black laid over the backdrop. */
data class ReadableLook(val dim: Float, val darkText: Boolean)

private const val MAX_LUMA_FOR_WHITE_TEXT = 0.46f

/** The part of the shine gradient that reaches the middle of a tile, where the text is. */
private const val SHINE_AT_TEXT = 0.11f

fun luma(argb: Long): Float {
    val c = argb.toInt()
    return (0.299f * (c shr 16 and 0xFF) + 0.587f * (c shr 8 and 0xFF) + 0.114f * (c and 0xFF)) / 255f
}

/** Brightness of a glass tile over a [backdrop] of the given brightness, 0 to 1. */
fun surfaceLuma(theme: GlassTheme, backdrop: Float, dim: Float): Float {
    val tinted = backdrop * (1 - dim) * (1 - theme.tintAlpha) + luma(theme.tintArgb) * theme.tintAlpha
    val shine = theme.shine * SHINE_AT_TEXT
    return tinted * (1 - shine) + shine
}

/** Without blur, sharp shapes behind the glass would run into the text. */
private const val UNBLURRED_DIM = 0.88f

/** [backdrop] is the average brightness behind the glass, or null when it is not known. */
fun readableLook(theme: GlassTheme, backdrop: Float?, blurred: Boolean = true): ReadableLook {
    val behind = backdrop ?: 1f
    val floor = surfaceLuma(theme, 0f, 0f)
    if (!blurred) return ReadableLook(UNBLURRED_DIM, darkText = floor > MAX_LUMA_FOR_WHITE_TEXT)
    if (floor > MAX_LUMA_FOR_WHITE_TEXT) return ReadableLook(dim = 0f, darkText = true)
    val span = surfaceLuma(theme, behind, 0f) - floor
    val needed = if (span <= 0f) 0f else 1 - (MAX_LUMA_FOR_WHITE_TEXT - floor) / span
    return ReadableLook(dim = max(theme.dim, needed.coerceIn(0f, 1f)), darkText = false)
}

/** Takes the glass and bar colours from the wallpaper's [primary] colour when the user asked for that. */
fun GlassTheme.withWallpaper(primary: Int?): GlassTheme {
    if (!followWallpaper || primary == null) return this
    val colour = 0xFF000000L or (primary.toLong() and 0xFFFFFF)
    return copy(tintArgb = colour, barArgb = darkened(colour))
}

/** The bar carries white text, so its colour must be dark. */
internal fun darkened(argb: Long): Long {
    val scale = (0.2f / luma(argb).coerceAtLeast(0.2f))
    fun channel(shift: Int) = ((argb shr shift and 0xFF) * scale).toLong() shl shift
    return 0xFF000000L or channel(16) or channel(8) or channel(0)
}
