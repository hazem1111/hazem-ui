package com.glassui.app.theme

import androidx.annotation.StringRes
import com.glassui.app.R

// Every choice in the studio. The first entry of each is the approved design.

enum class BatteryStyle(@param:StringRes val label: Int) {
    PILL(R.string.opt_battery_pill),
    CAPSULE(R.string.opt_battery_capsule),
    CIRCLE(R.string.opt_battery_circle),
    LIQUID(R.string.opt_battery_liquid),
    NUB(R.string.opt_battery_nub),
    SEGMENTS(R.string.opt_battery_segments),
    FACE(R.string.opt_battery_face),
    NUMBER(R.string.opt_battery_number),
}

/** How Wi-Fi and signal strength are drawn in the bar. */
enum class NetStyle(@param:StringRes val label: Int) {
    BOLD(R.string.opt_net_bold),
    ARC(R.string.opt_net_arc),
    FAN(R.string.opt_net_fan),
    BAND(R.string.opt_net_band),
    PIXEL(R.string.opt_net_pixel),
    DOT(R.string.opt_net_dot),
}

enum class BarShape(@param:StringRes val label: Int) {
    FULL(R.string.opt_bar_full),
    LINE(R.string.opt_bar_line),
    ISLANDS(R.string.opt_bar_islands),
}

enum class ClockFont(@param:StringRes val label: Int) {
    BOLD(R.string.opt_clock_bold),
    REGULAR(R.string.opt_clock_regular),
    THIN(R.string.opt_clock_thin),
    ARABIC(R.string.opt_clock_arabic),
}

/** What is drawn around the front camera. */
enum class CameraStyle(@param:StringRes val label: Int) {
    NONE(R.string.opt_camera_none),
    BATTERY(R.string.opt_camera_battery),
    GLOW(R.string.opt_camera_glow),
}

enum class IconStyle(@param:StringRes val label: Int) {
    SOFT(R.string.opt_icons_soft),
    LINE(R.string.opt_icons_line),
    FILL(R.string.opt_icons_fill),
    DUO(R.string.opt_icons_duo),
    GRADIENT(R.string.opt_icons_gradient),
    COLOR(R.string.opt_icons_color),
    HAND(R.string.opt_icons_hand),
    SHARP(R.string.opt_icons_sharp),
}

enum class TileShape(@param:StringRes val label: Int) {
    CIRCLE(R.string.opt_shape_circle),
    SQUIRCLE(R.string.opt_shape_squircle),
    SQUARE(R.string.opt_shape_square),
    LEAF(R.string.opt_shape_leaf),
}

enum class TileLayout(@param:StringRes val label: Int) {
    GROUP(R.string.opt_layout_group),
    NAMES(R.string.opt_layout_names),
    PILL(R.string.opt_layout_pill),
    TILE(R.string.opt_layout_tile),
}

enum class SliderStyle(@param:StringRes val label: Int) {
    THICK(R.string.opt_slider_thick),
    THIN(R.string.opt_slider_thin),
    VERTICAL(R.string.opt_slider_vertical),
}

enum class HeaderStyle(@param:StringRes val label: Int) {
    NONE(R.string.opt_header_none),
    CLOCK(R.string.opt_header_clock),
    GREETING(R.string.opt_header_greeting),
}

enum class Texture(@param:StringRes val label: Int) {
    SMOOTH(R.string.opt_texture_smooth),
    GRAIN(R.string.opt_texture_grain),
    RIB(R.string.opt_texture_rib),
    IRIS(R.string.opt_texture_iris),
}

enum class EdgeStyle(@param:StringRes val label: Int) {
    PLAIN(R.string.opt_edge_plain),
    LIQUID(R.string.opt_edge_liquid),
    NEON(R.string.opt_edge_neon),
}

enum class NoteLayout(@param:StringRes val label: Int) {
    STACK(R.string.opt_note_stack),
    CARD(R.string.opt_note_card),
    LINE(R.string.opt_note_line),
}

enum class NoteColour(@param:StringRes val label: Int) {
    GLASS(R.string.opt_note_colour_glass),
    TINT(R.string.opt_note_colour_tint),
    EDGE(R.string.opt_note_colour_edge),
    MONO(R.string.opt_note_colour_mono),
}

/** How the panel comes down. */
enum class OpenStyle(@param:StringRes val label: Int) {
    SPRING(R.string.opt_open_spring),
    POUR(R.string.opt_open_pour),
    ZOOM(R.string.opt_open_zoom),
}

/** How its parts appear. */
enum class EnterStyle(@param:StringRes val label: Int) {
    TOGETHER(R.string.opt_enter_together),
    CASCADE(R.string.opt_enter_cascade),
    SIDE(R.string.opt_enter_side),
}

enum class PressStyle(@param:StringRes val label: Int) {
    SQUASH(R.string.opt_press_squash),
    GLOW(R.string.opt_press_glow),
    SHEEN(R.string.opt_press_sheen),
}

/** How a dismissed notification leaves. */
enum class ClearStyle(@param:StringRes val label: Int) {
    FADE(R.string.opt_clear_fade),
    SHRINK(R.string.opt_clear_shrink),
    MELT(R.string.opt_clear_melt),
}

/** How the Wi-Fi and Bluetooth card appears. */
enum class PopupStyle(@param:StringRes val label: Int) {
    GROW(R.string.opt_popup_grow),
    ZOOM(R.string.opt_popup_zoom),
    RISE(R.string.opt_popup_rise),
}

/** How the panel changes between the icons and the notifications. */
enum class PageStyle(@param:StringRes val label: Int) {
    SLIDE(R.string.opt_page_slide),
    FADE(R.string.opt_page_fade),
    NONE(R.string.opt_page_none),
}
