package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the memo editor shows. [initialText] is read once (null while loading), so the field is not
 * overwritten while the user types.
 */
internal data class NovenaIntentionUiState(val initialText: String? = null)

/**
 * Editing one novena's 지향 메모. The text is read once; [NovenaIntentionEffect.Saved] is sent
 * once the memo is stored.
 */
internal class NovenaIntentionViewModel(
    private val novenas: NovenaRepository,
    private val novenaId: Long,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaIntentionUiState, NovenaIntentionIntent, NovenaIntentionEffect>(scope) {

    private val current = MutableStateFlow(NovenaIntentionUiState())
    override val state: StateFlow<NovenaIntentionUiState> = current

    init {
        viewModelScope.launch {
            val text = novenas.novena(novenaId).first()?.intention?.text.orEmpty()
            current.update { it.copy(initialText = text) }
        }
    }

    override fun onIntent(intent: NovenaIntentionIntent) {
        when (intent) {
            is NovenaIntentionIntent.SaveClicked -> save(intent.text)
            NovenaIntentionIntent.BackClicked -> sendEffect(NovenaIntentionEffect.NavigateBack)
        }
    }

    /** Stores [text] (trimmed, at most 500 characters; blank clears the memo). */
    private fun save(text: String?) {
        viewModelScope.launch {
            novenas.setIntention(novenaId, text)
            sendEffect(NovenaIntentionEffect.Saved)
        }
    }
}
