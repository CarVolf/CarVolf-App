package com.carvolf.carvolfapp.app.design

import com.carvolf.carvolfapp.app.design.components.LEFT_STRIPES_END
import com.carvolf.carvolfapp.app.design.components.LOADER_WIDTH
import com.carvolf.carvolfapp.app.design.components.RIGHT_STRIPE_START
import com.carvolf.carvolfapp.app.design.components.loaderFillEdge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogoLoaderTest {
    @Test
    fun fillsFromOneEndToTheOther() {
        assertEquals(0f, loaderFillEdge(0f))
        assertEquals(LOADER_WIDTH, loaderFillEdge(1f), 0.01f)
    }

    @Test
    fun neverStopsBehindTheWordGarageAndNeverGoesBack() {
        val edges = (0..1000).map { loaderFillEdge(it / 1000f) }
        assertTrue(edges.none { it > LEFT_STRIPES_END + 0.01f && it < RIGHT_STRIPE_START - 0.01f })
        assertEquals(edges.sorted(), edges)
    }
}
