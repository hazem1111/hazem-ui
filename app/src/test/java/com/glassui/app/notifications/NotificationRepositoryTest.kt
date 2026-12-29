package com.glassui.app.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

private fun note(
    key: String,
    pkg: String,
    time: Long,
    summary: Boolean = false,
    group: String = pkg,
    text: String = key,
) = GlassNotification(
    key = key, packageName = pkg, appName = pkg, title = key, text = text, postTime = time,
    clearable = true, isGroupSummary = summary, groupKey = group, canReply = false,
)

class NotificationRepositoryTest {
    private val repo = NotificationRepository

    @Before fun clear() = repo.replaceAll(emptyList())

    private fun keys() = repo.groups.value.map { g -> g.packageName to g.items.map { it.key } }

    @Test
    fun groupsByAppNewestFirst() {
        repo.replaceAll(listOf(note("a1", "a", 1), note("b2", "b", 2), note("a3", "a", 3)))
        assertEquals(listOf("a" to listOf("a3", "a1"), "b" to listOf("b2")), keys())
    }

    @Test
    fun updateReplacesSameKey() {
        repo.upsert(note("x", "a", 1, text = "old"))
        repo.upsert(note("x", "a", 2, text = "new"))
        assertEquals(listOf("new"), repo.groups.value.single().items.map { it.text })
    }

    @Test
    fun summaryHiddenWhenItsChildrenExist() {
        repo.replaceAll(listOf(note("sum", "a", 5, summary = true), note("child", "a", 1)))
        assertEquals(listOf("a" to listOf("child")), keys())
    }

    /** Android adds one by itself, and at first the notifications do not carry its group. */
    @Test
    fun emptySummaryAddedByAndroidIsHidden() {
        repo.replaceAll(
            listOf(note("auto", "a", 5, summary = true, group = "ranker", text = ""), note("mail", "a", 1, group = "g")),
        )
        assertEquals(listOf("a" to listOf("mail")), keys())
    }

    @Test
    fun loneSummaryStaysVisible() {
        repo.replaceAll(
            listOf(note("sum", "a", 5, summary = true, group = "g1"), note("other", "a", 1, group = "g2")),
        )
        assertEquals(listOf("a" to listOf("sum", "other")), keys())
    }

    @Test
    fun removingUnknownKeyIsHarmless() {
        repo.upsert(note("x", "a", 1))
        repo.remove("missing")
        assertEquals(listOf("a" to listOf("x")), keys())
    }

    @Test
    fun actionsOnRemovedKeyReturnFalse() {
        val actions = LiveNotificationActions(find = { null }, cancel = { error("must not cancel") })
        assertFalse(actions.open("gone"))
        assertFalse(actions.dismiss("gone"))
        assertFalse(actions.reply("gone", "hi"))
    }
}
