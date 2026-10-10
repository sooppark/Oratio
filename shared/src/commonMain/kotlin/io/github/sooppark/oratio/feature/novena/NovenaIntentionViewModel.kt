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
 * 메모 편집기가 보여 주는 것. [initialText]는 한 번만 읽으므로(불러오는 동안 null),
 * 사용자가 입력하는 중에 입력란을 덮어쓰지 않는다.
 */
internal data class NovenaIntentionUiState(val initialText: String? = null)

/**
 * 9일기도 하나의 지향 메모 편집. 텍스트는 한 번만 읽고, 메모를 저장하면 [NovenaIntentionEffect.Saved]를
 * 한 번 보낸다.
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

    /** [text]를 저장한다(앞뒤 공백 제거, 최대 500자, 비어 있으면 메모를 지운다). */
    private fun save(text: String?) {
        viewModelScope.launch {
            novenas.setIntention(novenaId, text)
            sendEffect(NovenaIntentionEffect.Saved)
        }
    }
}
