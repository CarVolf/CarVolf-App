package com.carvolf.carvolfapp.app.ui

import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.DataException.Kind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LoadViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var answer: suspend () -> String = { "first" }

    private inner class Screen : LoadViewModel<String>() {
        override suspend fun load() = answer()
        fun change(to: String) = act { show(to) }
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aLostConnectionLeavesWhatIsShown() = runTest(dispatcher) {
        val vm = Screen()
        vm.refresh()
        advanceUntilIdle()
        answer = { throw DataException("Could not connect.") }
        vm.refreshQuietly()
        advanceUntilIdle()
        assertEquals<Load<String>>(Load.Ready("first"), vm.state.value)
        answer = { throw DataException("Not found.", Kind.NotFound) }
        vm.refreshQuietly()
        advanceUntilIdle()
        assertEquals<Load<String>>(Load.Failed("Not found."), vm.state.value)
    }

    @Test
    fun anOldAnswerDoesNotUndoAChange() = runTest(dispatcher) {
        val vm = Screen()
        vm.refresh()
        advanceUntilIdle()
        val slow = CompletableDeferred<String>()
        answer = { slow.await() }
        vm.refreshQuietly()
        advanceUntilIdle()
        vm.change("cancelled")
        advanceUntilIdle()
        slow.complete("still confirmed")
        advanceUntilIdle()
        assertEquals<Load<String>>(Load.Ready("cancelled"), vm.state.value)
    }
}
