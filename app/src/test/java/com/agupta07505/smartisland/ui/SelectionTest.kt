/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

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
