package com.glassui.app.icons

/** One stroke or fill of a glyph, on a 24x24 grid. An [area] is an outline that some styles also fill. */
data class GlyphPart(val path: String, val filled: Boolean, val alpha: Float = 1f, val area: Boolean = false)

/** Hand-drawn icons, the same ones shown in the design studio: [soft] is solid, [line] is outlined. */
enum class Glyph(val soft: List<GlyphPart>, val line: List<GlyphPart>) {
    WIFI(
        soft = listOf(
            GlyphPart(
                "M1.800 9.200a14.600 14.600 0 0 1 20.400 0M5.100 13a9.900 9.900" +
                    " 0 0 1 13.800 0M8.400 16.500a5.200 5.200 0 0 1 7.200 0",
                filled = false,
            ),
            GlyphPart(
                "M10.5 20a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M2 9a15 15 0 0 1 20 0M5.5 13a10 10 0 0 1 13 0M9 16.7a5 5 0 0" +
                    " 1 6 0",
                filled = false,
            ),
            GlyphPart(
                "M10.8 20a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z",
                filled = true,
            ),
        ),
    ),
    BLUETOOTH(
        soft = listOf(
            GlyphPart(
                "M6.500 7.500l11 9L12 21V3l5.500 4.500-11 9",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M7 7l10 10-5 4V3l5 4L7 17",
                filled = false,
            ),
        ),
    ),
    ROTATION(
        soft = listOf(
            GlyphPart(
                "M7 2.500h10a2 2 0 0 1 2 2v15a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-15" +
                    "a2 2 0 0 1 2-2zM9.300 10.500h-.8V17h7v-6.500h-.8V9.300a2.700" +
                    " 2.700 0 0 0-5.400 0zM10.700 10.500V9.300a1.300 1.300 0 0 1 2.600" +
                    " 0v1.200z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M4 12a8 8 0 0 1 14-5l2 2M20 4v5h-5M20 12a8 8 0 0 1-14 5l-2-2" +
                    "M4 20v-5h5",
                filled = false,
            ),
        ),
    ),
    AIRPLANE(
        soft = listOf(
            GlyphPart(
                "M12 1.500c1 0 1.700 1.100 1.700 2.600v4.700l8.300 5v2l-8.300" +
                    "-2.500v4.400l2.600 2v1.600L12 20.200l-4.300 1.100v-1.600l2.600" +
                    "-2v-4.400L2 15.800v-2l8.300-5V4.100c0-1.500.7-2.600 1.700-2.600" +
                    "z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M3 13l18-7-6 15-3-6z",
                filled = false,
                area = true,
            ),
        ),
    ),
    TORCH(
        soft = listOf(
            GlyphPart(
                "M6 6.500h12v3l-2.800 3.500v9H8.800v-9L6 9.500zM12 14a1.300 1.300" +
                    " 0 1 0 0 2.600 1.300 1.300 0 0 0 0-2.600zM6.500 2h1.500v2H6.500" +
                    "zM11.200 2h1.500v2h-1.500zM16 2h1.500v2H16z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M7 3h10v4l-3 4v10h-4V11L7 7zM7 7h10",
                filled = false,
                area = true,
            ),
        ),
    ),
    DATA(
        soft = listOf(
            GlyphPart(
                "M7.800 4v16M3.800 16l4 4 4-4M16.200 20V4M12.200 8l4-4 4 4",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M8 20V5M4 9l4-4 4 4M16 4v15M12 15l4 4 4-4",
                filled = false,
            ),
        ),
    ),
    HOTSPOT(
        soft = listOf(
            GlyphPart(
                "M7 2.500h10a2 2 0 0 1 2 2v15a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-15" +
                    "a2 2 0 0 1 2-2zM8.500 7.500v1.700a7.300 7.300 0 0 1 7.300 7.300" +
                    "h1.700a9 9 0 0 0-9-9zM8.500 11v1.700a3.800 3.800 0 0 1 3.800" +
                    " 3.800H14A5.500 5.500 0 0 0 8.500 11zM9.700 14.300a1.200 1.200" +
                    " 0 1 0 0 2.400 1.200 1.200 0 0 0 0-2.400z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M8.500 15.500a5 5 0 1 1 7 0M5.500 18.500a9 9 0 1 1 13 0",
                filled = false,
            ),
            GlyphPart(
                "M10.5 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z",
                filled = true,
            ),
        ),
    ),
    POWER_SAVE(
        soft = listOf(
            GlyphPart(
                "M9.500 1.500h5V3H17a2 2 0 0 1 2 2v15.500a2 2 0 0 1-2 2H7a2 2" +
                    " 0 0 1-2-2V5a2 2 0 0 1 2-2h2.500zM16.500 9c-5 0-8 1.800-8 5 0" +
                    " .8.200 1.400.6 2l-1.300 1.500.9.800 1.300-1.400c3.600 1.300" +
                    " 6.500-1.600 6.500-7.900z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M13 3L5 14h6l-1 7 8-11h-6z",
                filled = false,
                area = true,
            ),
        ),
    ),
    LOCATION(
        soft = listOf(
            GlyphPart(
                "M12 1.800a7.700 7.700 0 0 0-7.700 7.700c0 5.200 5.500 10.300" +
                    " 7.700 12.700 2.200-2.400 7.700-7.500 7.700-12.700A7.700 7.700" +
                    " 0 0 0 12 1.800zM12 6.600a3 3 0 1 1 0 6 3 3 0 0 1 0-6z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M12 22s7-7 7-12a7 7 0 0 0-14 0c0 5 7 12 7 12z",
                filled = false,
                area = true,
            ),
        ),
    ),
    DEVICES(
        soft = listOf(
            GlyphPart(
                "M7 4.500h13a1.500 1.500 0 0 1 1.500 1.500v9h-9V9.500a2 2 0 0" +
                    " 0-2-2H5.500V6A1.500 1.500 0 0 1 7 4.500zM12.500 17H23v1.600" +
                    "H12.500zM3 9h6a1.500 1.500 0 0 1 1.500 1.500v8A1.500 1.500 0" +
                    " 0 1 9 20H3a1.500 1.500 0 0 1-1.500-1.500v-8A1.500 1.500 0 0" +
                    " 1 3 9zM6 11a.9.900 0 1 0 0 1.800A.9.900 0 0 0 6 11z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M3 9h7v11H3z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M6 9V5h15v10h-7M14 19h8",
                filled = false,
            ),
        ),
    ),
    DND(
        soft = listOf(
            GlyphPart(
                "M12 2.500a9.500 9.500 0 1 1 0 19 9.500 9.500 0 0 1 0-19zM7.500" +
                    " 10.800v2.400h9v-2.400z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M12 2.500a9.500 9.500 0 1 1 0 19 9.500 9.500 0 0 1 0-19zM7.500" +
                    " 10.800v2.400h9v-2.400z",
                filled = false,
                area = true,
            ),
        ),
    ),
    MUTE(
        soft = listOf(
            GlyphPart(
                "M3.500 9h3.800L13.500 4v16l-6.200-5H3.500z",
                filled = true,
            ),
            GlyphPart(
                "M4 3.500l16 17",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M4 9v6h4l5 4V5L8 9z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M17 9l5 6M22 9l-5 6",
                filled = false,
            ),
        ),
    ),
    SCREENSHOT(
        soft = listOf(
            GlyphPart(
                "M3 8V5a2 2 0 0 1 2-2h3M16 3h3a2 2 0 0 1 2 2v3M21 16v3a2 2 0 0" +
                    " 1-2 2h-3M8 21H5a2 2 0 0 1-2-2v-3",
                filled = false,
            ),
            GlyphPart(
                "M8 8h8v8H8z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M8 8h8v8H8z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M3 8V3h5M16 3h5v5M21 16v5h-5M8 21H3v-5",
                filled = false,
            ),
        ),
    ),
    LOCK(
        soft = listOf(
            GlyphPart(
                "M7.500 10V7.500a4.500 4.500 0 0 1 9 0V10H18a1.500 1.500 0 0 1" +
                    " 1.500 1.500v8A1.500 1.500 0 0 1 18 21H6a1.500 1.500 0 0 1-1.500" +
                    "-1.500v-8A1.500 1.500 0 0 1 6 10zM9.500 10h5V7.500a2.500 2.500" +
                    " 0 0 0-5 0z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M5 11h14v10H5z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M8 11V7a4 4 0 0 1 8 0v4",
                filled = false,
            ),
        ),
    ),
    CALCULATOR(
        soft = listOf(
            GlyphPart(
                "M7 2.500h10a2 2 0 0 1 2 2v15a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-15" +
                    "a2 2 0 0 1 2-2zM8 6v3h8V6zM8 12v2h2v-2zM14 12v2h2v-2zM8 16v2" +
                    "h2v-2zM14 16v2h2v-2z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M5 3h14v18H5z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M9 8h6M9 13h.01M15 13h.01M9 17h.01M15 17h.01",
                filled = false,
            ),
        ),
    ),
    DARK(
        soft = listOf(
            GlyphPart(
                "M20.800 14.800A9.300 9.300 0 1 1 10.300 3a8 8 0 0 0 10.500 11.800" +
                    "z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M20 14A8.5 8.5 0 0 1 10 4a8.5 8.5 0 1 0 10 10z",
                filled = false,
                area = true,
            ),
        ),
    ),
    SCAN(
        soft = listOf(
            GlyphPart(
                "M3 8V5a2 2 0 0 1 2-2h3M16 3h3a2 2 0 0 1 2 2v3M21 16v3a2 2 0 0" +
                    " 1-2 2h-3M8 21H5a2 2 0 0 1-2-2v-3M7 12h10",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M3 8V5a2 2 0 0 1 2-2h3M16 3h3a2 2 0 0 1 2 2v3M21 16v3a2 2 0 0" +
                    " 1-2 2h-3M8 21H5a2 2 0 0 1-2-2v-3M7 12h10",
                filled = false,
            ),
        ),
    ),
    SMART_VIEW(
        soft = listOf(
            GlyphPart(
                "M20.500 9A9 9 0 0 0 7 4.700M3.500 15A9 9 0 0 0 17 19.300M3.200" +
                    " 11A9 9 0 0 1 5 6.500M20.800 13a9 9 0 0 1-1.800 4.500",
                filled = false,
            ),
            GlyphPart(
                "M9.500 8l6.500 4-6.500 4z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M20.500 9A9 9 0 0 0 7 4.700M3.500 15A9 9 0 0 0 17 19.300M3.200" +
                    " 11A9 9 0 0 1 5 6.500M20.800 13a9 9 0 0 1-1.800 4.500",
                filled = false,
            ),
            GlyphPart(
                "M9.500 8l6.500 4-6.500 4z",
                filled = false,
                area = true,
            ),
        ),
    ),
    MODES(
        soft = listOf(
            GlyphPart(
                "M11 3v10l9.300 3.200A9.500 9.500 0 1 1 11 3zM13 2.500a9.500 9.500" +
                    " 0 0 1 8.300 11.600L13 11.300z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M11 3v10l9.300 3.200A9.500 9.500 0 1 1 11 3zM13 2.500a9.500 9.500" +
                    " 0 0 1 8.300 11.600L13 11.300z",
                filled = false,
                area = true,
            ),
        ),
    ),
    NEARBY(
        soft = listOf(
            GlyphPart(
                "M20.500 9A9 9 0 0 0 7 4.700M3.500 15A9 9 0 0 0 17 19.300M3.200" +
                    " 11A9 9 0 0 1 5 6.500M20.800 13a9 9 0 0 1-1.800 4.500",
                filled = false,
            ),
            GlyphPart(
                "M9.500 7.500h5v9h-5z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M20.500 9A9 9 0 0 0 7 4.700M3.500 15A9 9 0 0 0 17 19.300M3.200" +
                    " 11A9 9 0 0 1 5 6.500M20.800 13a9 9 0 0 1-1.800 4.500",
                filled = false,
            ),
            GlyphPart(
                "M9.500 7.500h5v9h-5z",
                filled = false,
                area = true,
            ),
        ),
    ),
    SMART_THINGS(
        soft = listOf(
            GlyphPart(
                "M9.8 12a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z",
                filled = false,
            ),
            GlyphPart(
                "M10.1 3.7a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M18.1 9.5a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M15.1 19a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M5.1 19a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M2.1 9.5a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M12 5.600v4.200M18.200 10.100l-4.100 1.200M15.900 17.500l-2.600" +
                    "-3.700M8.100 17.500l2.600-3.700M5.800 10.100l4.100 1.200",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M9.8 12a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z",
                filled = false,
            ),
            GlyphPart(
                "M10.1 3.7a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M18.1 9.5a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M15.1 19a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M5.1 19a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M2.1 9.5a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0z",
                filled = false,
            ),
            GlyphPart(
                "M12 5.600v4.200M18.200 10.100l-4.100 1.200M15.900 17.500l-2.600" +
                    "-3.700M8.100 17.500l2.600-3.700M5.800 10.100l4.100 1.200",
                filled = false,
            ),
        ),
    ),
    NFC(
        soft = listOf(
            GlyphPart(
                "M6 19V6l12 12V5",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M6 19V6l12 12V5",
                filled = false,
            ),
        ),
    ),
    SETTINGS(
        soft = listOf(
            GlyphPart(
                "M10 2h4l.6 2.700 1.900 1 2.600-.9 2 3.500-2 1.900v2.200l2 1.900" +
                    "-2 3.500-2.600-.9-1.900 1L14 22h-4l-.6-3-1.900-1-2.600.9-2-3.500" +
                    " 2-1.900v-2.200l-2-1.900 2-3.500 2.600.9 1.900-1zM12 8.700a3.300" +
                    " 3.300 0 1 0 0 6.600 3.300 3.300 0 0 0 0-6.600z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M10 2h4l.6 2.700 1.900 1 2.600-.9 2 3.500-2 1.900v2.200l2 1.900" +
                    "-2 3.500-2.600-.9-1.900 1L14 22h-4l-.6-3-1.900-1-2.600.9-2-3.500" +
                    " 2-1.900v-2.200l-2-1.900 2-3.500 2.600.9 1.900-1zM12 8.700a3.300" +
                    " 3.300 0 1 0 0 6.600 3.300 3.300 0 0 0 0-6.600z",
                filled = false,
                area = true,
            ),
        ),
    ),
    POWER(
        soft = listOf(
            GlyphPart(
                "M12 2.500v8M6.300 5.800a8.500 8.500 0 1 0 11.400 0",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M12 2.500v8M6.300 5.800a8.500 8.500 0 1 0 11.400 0",
                filled = false,
            ),
        ),
    ),
    BRIGHTNESS(
        soft = listOf(
            GlyphPart(
                "M7 12a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z",
                filled = true,
            ),
            GlyphPart(
                "M12 2.500v1M12 20.500v1M2.500 12h1M20.500 12h1M5.300 5.300l.7.700" +
                    "M18 18l.7.700M18.700 5.300l-.7.700M6 18l-.7.700",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7" +
                    " 17l-2 2",
                filled = false,
            ),
        ),
    ),
    VOLUME(
        soft = listOf(
            GlyphPart(
                "M3.2 17a3.3 3.3 0 1 0 6.6 0a3.3 3.3 0 1 0 -6.6 0z",
                filled = true,
            ),
            GlyphPart(
                "M9 17V6c.6 2.600 4 2.600 3.700 6.300M16 7.500a7 7 0 0 1 0 8",
                filled = false,
            ),
            GlyphPart(
                "M19.300 5.500a11 11 0 0 1 0 12",
                filled = false,
                alpha = 0.45f,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M4 9v6h4l5 4V5L8 9z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M16 9a4 4 0 0 1 0 6M18.5 6.5a8 8 0 0 1 0 11",
                filled = false,
            ),
        ),
    ),
    HEADPHONES(
        soft = listOf(
            GlyphPart(
                "M4 15v-3a8 8 0 0 1 16 0v3",
                filled = false,
            ),
            GlyphPart(
                "M4 14h3v6H5.5A1.5 1.5 0 0 1 4 18.500z",
                filled = true,
            ),
            GlyphPart(
                "M20 14h-3v6h1.500a1.500 1.500 0 0 0 1.500-1.500z",
                filled = true,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M4 15v-3a8 8 0 0 1 16 0v3",
                filled = false,
            ),
            GlyphPart(
                "M4 14h3v6H5.5A1.5 1.5 0 0 1 4 18.500z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M20 14h-3v6h1.500a1.500 1.500 0 0 0 1.500-1.500z",
                filled = false,
                area = true,
            ),
        ),
    ),
    GAMEPAD(
        soft = listOf(
            GlyphPart(
                "M7 7h10a5 5 0 0 1 5 5v3a2.800 2.800 0 0 1-5.100 1.600L15.500" +
                    " 15h-7l-1.400 1.600A2.800 2.800 0 0 1 2 15v-3a5 5 0 0 1 5-5z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M8 9.500v3M6.500 11h3M16 11h.01",
                filled = false,
            ),
        ),
        line = listOf(
            GlyphPart(
                "M7 7h10a5 5 0 0 1 5 5v3a2.800 2.800 0 0 1-5.100 1.600L15.500" +
                    " 15h-7l-1.400 1.600A2.800 2.800 0 0 1 2 15v-3a5 5 0 0 1 5-5z",
                filled = false,
                area = true,
            ),
            GlyphPart(
                "M8 9.500v3M6.500 11h3M16 11h.01",
                filled = false,
            ),
        ),
    ),
}
