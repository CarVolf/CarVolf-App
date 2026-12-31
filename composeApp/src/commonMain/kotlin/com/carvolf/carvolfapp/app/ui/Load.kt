package com.carvolf.carvolfapp.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.design.components.CvLoadError
import com.carvolf.carvolfapp.app.design.components.CvLoading
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.shared.data.DataException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val message: String) : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
}

/** A button's work: [busy] while it runs, [error] when it failed. */
data class Action(val busy: Boolean = false, val error: String? = null)

/**
 * A screen that shows one loaded thing. It loads again when the screen or the app comes back, keeping what it has
 * meanwhile.
 */
abstract class LoadViewModel<T> : ViewModel() {
    private val mutable = MutableStateFlow<Load<T>>(Load.Loading)
    val state: StateFlow<Load<T>> = mutable.asStateFlow()

    private val mutableAction = MutableStateFlow(Action())
    val action: StateFlow<Action> = mutableAction.asStateFlow()

    private var loading: Job? = null

    protected abstract suspend fun load(): T

    protected val value: T? get() = (state.value as? Load.Ready)?.value

    fun refresh() {
        loading?.cancel()
        if (mutable.value is Load.Failed) mutable.value = Load.Loading
        start(quiet = false)
    }

    /** Brings what is shown up to date without the customer asking: a lost connection leaves it as it is. */
    fun refreshQuietly() {
        if (loading?.isActive != true && !action.value.busy) start(quiet = true)
    }

    private fun start(quiet: Boolean) {
        loading = viewModelScope.launch {
            try {
                mutable.value = Load.Ready(load())
            } catch (e: DataException) {
                val keep = quiet && e.kind == DataException.Kind.Unavailable && mutable.value is Load.Ready
                if (!keep) mutable.value = Load.Failed(e.message)
            }
        }
    }

    /** Shows the result of an action. A load still running is dropped: it may have been read before the change. */
    protected fun show(value: T) {
        loading?.cancel()
        mutable.value = Load.Ready(value)
    }
    fun clearAction() { mutableAction.value = Action() }

    /** Runs [work] once at a time and reports it through [action]. */
    protected fun act(onDone: () -> Unit = {}, work: suspend () -> Unit) {
        if (mutableAction.value.busy) return
        mutableAction.value = Action(busy = true)
        viewModelScope.launch {
            mutableAction.value = try { work(); Action() } catch (e: DataException) { Action(error = e.message) }
            if (mutableAction.value.error == null) onDone()
        }
    }
}

private val POLL_EVERY = 30.seconds

/**
 * Loading shapes, then the error with Try Again, or [content]. It loads again when the customer returns to the app, and
 * every 30 seconds on screen while [poll] says that what is shown can change by itself.
 */
@Composable
fun <T> LoadContent(vm: LoadViewModel<T>, cards: Int = 3, poll: (T) -> Boolean = { false }, content: @Composable (T) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(vm, owner) {
        var opened = false
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (opened) vm.refreshQuietly() else vm.refresh()
            opened = true
            while (true) {
                delay(POLL_EVERY)
                val shown = vm.state.value
                if (shown is Load.Ready && poll(shown.value)) vm.refreshQuietly()
            }
        }
    }
    when (val s = state) {
        Load.Loading -> CvLoading(Modifier.padding(horizontal = CvSpacing.page, vertical = CvSpacing.sm), cards)
        is Load.Failed -> CvLoadError(s.message, vm::refresh)
        is Load.Ready -> content(s.value)
    }
}
