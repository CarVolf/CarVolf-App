package com.carvolf.carvolfapp.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.design.components.CvLoadError
import com.carvolf.carvolfapp.app.design.components.CvLoading
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.shared.data.DataException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val message: String) : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
}

/** A button's work: [busy] while it runs, [error] when it failed. */
data class Action(val busy: Boolean = false, val error: String? = null)

/** A screen that shows one loaded thing. It reloads each time the screen comes back, keeping what it has meanwhile. */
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
        loading = viewModelScope.launch {
            mutable.value = try { Load.Ready(load()) } catch (e: DataException) { Load.Failed(e.message) }
        }
    }

    protected fun show(value: T) { mutable.value = Load.Ready(value) }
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

/** Loading shapes, then the error with Try Again, or [content]. */
@Composable
fun <T> LoadContent(vm: LoadViewModel<T>, cards: Int = 3, content: @Composable (T) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.refresh() }
    when (val s = state) {
        Load.Loading -> CvLoading(Modifier.padding(horizontal = CvSpacing.page, vertical = CvSpacing.sm), cards)
        is Load.Failed -> CvLoadError(s.message, vm::refresh)
        is Load.Ready -> content(s.value)
    }
}
