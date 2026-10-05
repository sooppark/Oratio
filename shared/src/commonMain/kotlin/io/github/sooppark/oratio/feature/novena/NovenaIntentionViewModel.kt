package io.github.sooppark.oratio.feature.novena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Editing one novena's 지향 메모. [initialText] is read once (null while loading), so the field is
 * not overwritten while the user types; [saved] turns true once the memo is stored.
 */
internal class NovenaIntentionViewModel(
    private val novenas: NovenaRepository,
    private val novenaId: Long,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    private val _initialText = MutableStateFlow<String?>(null)
    val initialText: StateFlow<String?> = _initialText.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch { _initialText.value = novenas.novena(novenaId).first()?.intention?.text.orEmpty() }
    }

    /** Stores [text] (trimmed, at most 500 characters; blank clears the memo). */
    fun save(text: String?) {
        viewModelScope.launch {
            novenas.setIntention(novenaId, text)
            _saved.value = true
        }
    }
}
