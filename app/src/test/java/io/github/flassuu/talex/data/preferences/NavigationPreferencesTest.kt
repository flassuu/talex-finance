package io.github.flassuu.talex.data.preferences

import io.github.flassuu.talex.core.navigation.RouteKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationPreferencesTest {

    @Test
    fun emptyInputFallsBackToTheDefaults() {
        val setup = NavigationPreferences.sanitize(emptyList(), emptyList(), emptyList())
        assertEquals(NavigationPreferences.DEFAULT, setup.dock)
        assertEquals(NavigationPreferences.DEFAULT_FAB, setup.fab)
        assertTrue(setup.hidden.isEmpty())
    }

    @Test
    fun keepsValidDockOrderAndCapsAtThree() {
        val routes = listOf(
            RouteKeys.SETTINGS,
            RouteKeys.GOALS,
            RouteKeys.ANALYTICS,
            RouteKeys.BUDGETS,
        )
        val setup = NavigationPreferences.sanitize(routes, emptyList(), emptyList())
        assertEquals(
            listOf(RouteKeys.SETTINGS, RouteKeys.GOALS, RouteKeys.ANALYTICS),
            setup.dock,
        )
        assertTrue(RouteKeys.BUDGETS in setup.fab)
    }

    @Test
    fun dropsInvalidAndDuplicateKeys() {
        val routes = listOf(
            RouteKeys.BUDGETS,
            "nope",
            RouteKeys.BUDGETS,
            RouteKeys.ASSETS,
        )
        val setup = NavigationPreferences.sanitize(routes, emptyList(), emptyList())
        assertEquals(
            listOf(RouteKeys.BUDGETS, RouteKeys.ASSETS, RouteKeys.OVERVIEW),
            setup.dock,
        )
    }

    @Test
    fun fillsMissingSlotsFromTheDefaults() {
        val setup = NavigationPreferences.sanitize(
            listOf(RouteKeys.SETTINGS),
            emptyList(),
            emptyList(),
        )
        assertEquals(
            listOf(RouteKeys.SETTINGS, RouteKeys.OVERVIEW, RouteKeys.TRANSACTIONS),
            setup.dock,
        )
    }

    @Test
    fun settingsCannotBeHidden() {
        val setup = NavigationPreferences.sanitize(
            NavigationPreferences.DEFAULT,
            emptyList(),
            listOf(RouteKeys.SETTINGS),
        )
        assertFalse(RouteKeys.SETTINGS in setup.hidden)
        assertTrue(RouteKeys.SETTINGS in setup.dock || RouteKeys.SETTINGS in setup.fab)
    }

    @Test
    fun aHiddenRouteLeavesBothChromeZones() {
        val setup = NavigationPreferences.sanitize(
            NavigationPreferences.DEFAULT,
            emptyList(),
            listOf(RouteKeys.GOALS),
        )
        assertTrue(RouteKeys.GOALS in setup.hidden)
        assertFalse(RouteKeys.GOALS in setup.dock)
        assertFalse(RouteKeys.GOALS in setup.fab)
    }

    @Test
    fun movingADefaultRouteToFabStillLeavesThreeDockSlots() {
        val setup = NavigationPreferences.sanitize(
            listOf(RouteKeys.TRANSACTIONS, RouteKeys.ACCOUNTS),
            listOf(RouteKeys.OVERVIEW),
            emptyList(),
        )
        assertEquals(3, setup.dock.size)
        assertTrue(RouteKeys.OVERVIEW in setup.dock)
        assertFalse(RouteKeys.OVERVIEW in setup.fab)
    }

    @Test
    fun aHiddenDefaultRouteIsNotPulledBackIntoTheDock() {
        val setup = NavigationPreferences.sanitize(
            listOf(RouteKeys.TRANSACTIONS, RouteKeys.ACCOUNTS),
            emptyList(),
            listOf(RouteKeys.OVERVIEW),
        )
        assertEquals(3, setup.dock.size)
        assertTrue(RouteKeys.OVERVIEW in setup.hidden)
        assertFalse(RouteKeys.OVERVIEW in setup.dock)
    }

    @Test
    fun everyRouteLivesInExactlyOneZone() {
        val setup = NavigationPreferences.sanitize(
            NavigationPreferences.DEFAULT,
            listOf(RouteKeys.GOALS),
            listOf(RouteKeys.ASSETS),
        )
        val all = setup.dock + setup.fab + setup.hidden
        assertEquals(NavigationPreferences.ALLOWED.toSet(), all.toSet())
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun everyDefaultIsAnAllowedDestination() {
        assertTrue(NavigationPreferences.DEFAULT.all { it in NavigationPreferences.ALLOWED })
    }

    @Test
    fun allMainDestinationsAreAllowed() {
        val expected = setOf(
            RouteKeys.OVERVIEW,
            RouteKeys.TRANSACTIONS,
            RouteKeys.ACCOUNTS,
            RouteKeys.BUDGETS,
            RouteKeys.GOALS,
            RouteKeys.ASSETS,
            RouteKeys.ANALYTICS,
            RouteKeys.RECURRING,
            RouteKeys.INSIGHTS,
            RouteKeys.CATEGORIES,
            RouteKeys.REPORTS,
            RouteKeys.LABELS,
            RouteKeys.SETTINGS,
        )
        assertEquals(expected, NavigationPreferences.ALLOWED.toSet())
    }
}
