package com.glassui.app.notifications

import android.graphics.drawable.Icon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GlassNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val clearable: Boolean,
    val isGroupSummary: Boolean,
    val groupKey: String,
    val canReply: Boolean,
    val icon: Icon? = null,
)

data class NotificationGroup(val packageName: String, val items: List<GlassNotification>)

/** Current notifications. They live in memory only: never written to disk or to the log. */
object NotificationRepository {
    private val lock = Any()
    private var byKey = emptyMap<String, GlassNotification>()
    private val state = MutableStateFlow(emptyList<NotificationGroup>())

    val groups: StateFlow<List<NotificationGroup>> = state.asStateFlow()

    fun replaceAll(list: List<GlassNotification>) = change { list.associateBy { it.key } }

    fun upsert(n: GlassNotification) = change { it + (n.key to n) }

    fun remove(key: String) = change { it - key }

    private fun change(block: (Map<String, GlassNotification>) -> Map<String, GlassNotification>) =
        synchronized(lock) {
            byKey = block(byKey)
            state.value = group(byKey.values)
        }
}

private fun group(all: Collection<GlassNotification>): List<NotificationGroup> {
    val children = all.filterNot { it.isGroupSummary }
    val withChildren = children.map { it.groupKey }.toSet()
    val apps = children.map { it.packageName }.toSet()
    return all
        .filterNot { it.isGroupSummary && (it.groupKey in withChildren || it.text.isBlank() && it.packageName in apps) }
        .sortedByDescending { it.postTime }
        .groupBy { it.packageName }
        .map { (name, items) -> NotificationGroup(name, items) }
}
