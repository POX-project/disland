/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionTest {
    private fun resolve(before: List<String>, after: List<String>, current: Int, typing: Boolean = false) =
        IslandViewModel.resolveSelectedIndex(before, after, current, typing)

    @Test fun `new notification is selected`() = assertEquals(2, resolve(listOf("a", "b"), listOf("a", "b", "c"), 0))

    @Test fun `new notification does not interrupt a reply`() =
        assertEquals(1, resolve(listOf("a", "b"), listOf("c", "a", "b"), 0, typing = true))

    @Test fun `selection follows its notification`() =
        assertEquals(1, resolve(listOf("a", "b", "c"), listOf("b", "c"), 2))

    @Test fun `removing the selected last item stays in range`() =
        assertEquals(0, resolve(listOf("a", "b"), listOf("a"), 1))

    @Test fun `empty list resolves to zero`() = assertEquals(0, resolve(listOf("a"), emptyList(), 0))
}
