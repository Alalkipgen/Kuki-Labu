package com.kukilabu.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Split 3-Pod's one pod height: full size on an ordinary phone, smaller
 * on a 320 dp screen so ⏮ ▶ ⏭ keep their full size in the middle pod,
 * never below a 48 dp button and its rim.
 */
class SplitPodSizeTest {
    /** The dock's width inside its 14 dp margins on a [screenDp]-wide screen. */
    private fun inside(screenDp: Int) = (screenDp - 2 * 14).toFloat()

    @Test
    fun anOrdinaryPhoneKeepsTheFullPods() {
        assertEquals(POD_DP.toFloat(), splitPodDp(inside(360), 2), 0f)
        assertEquals(POD_DP.toFloat(), splitPodDp(inside(411), 2), 0f)
    }

    @Test
    fun theNarrowestPhoneShrinksAllThreePodsTogether() {
        // 292 dp inside: 2 × 8 dp gaps and a 160 dp middle leave 58 dp a side pod.
        assertEquals(58f, splitPodDp(inside(320), 2), 0f)
    }

    @Test
    fun thePodsNeverGetSmallerThanAButtonAndItsRim() {
        assertEquals(POD_MIN_DP.toFloat(), splitPodDp(inside(240), 2), 0f)
    }

    @Test
    fun oneSidePodHasRoomToSpare() {
        assertEquals(POD_DP.toFloat(), splitPodDp(inside(320), 1), 0f)
        assertEquals(POD_DP.toFloat(), splitPodDp(inside(320), 0), 0f)
    }
}
