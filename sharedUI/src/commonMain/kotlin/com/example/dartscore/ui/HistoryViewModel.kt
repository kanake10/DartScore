package com.example.dartscore.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dartscore.data.MatchHistory
import com.example.dartscore.data.SavedMatch
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Saved matches for the history screen. */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class HistoryViewModel(private val history: MatchHistory) : ViewModel() {

    val matches: StateFlow<List<SavedMatch>> =
        history.matches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearHistory() {
        viewModelScope.launch { history.clearHistory() }
    }
}
