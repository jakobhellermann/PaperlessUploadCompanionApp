package io.github.jakobhellermann.paperlessuploadcompanion

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface CheckState {
    data object Idle : CheckState

    data object Checking : CheckState

    data class Failed(val message: String) : CheckState

    data object Success : CheckState
}

class SetupViewModel : ViewModel() {
    val addressState = TextFieldState(initialText = "10.5.30.85:8000")
    val tokenState = TextFieldState(initialText = "6fdf92fabec47ad7b2e13b58b9dedd0372dd7ad2")

    var checkState by mutableStateOf<CheckState>(CheckState.Idle)
        private set

    init {
        viewModelScope.launch {
            snapshotFlow { addressState.text.toString() + tokenState.text.toString() }
                .collect { if (checkState is CheckState.Failed) checkState = CheckState.Idle }
        }
    }

    fun checkConfig() {
        checkState = CheckState.Checking
        viewModelScope.launch {
            checkPaperlessConfig(addressState.text.toString(), tokenState.text.toString())
                .fold(
                    onSuccess = { checkState = CheckState.Success },
                    onFailure = { e ->
                        checkState = CheckState.Failed(e.message ?: "Unknown error")
                    },
                )
        }
    }
}

// TODO: replace with real Paperless-ngx API call
@Suppress("UNUSED_PARAMETER")
private suspend fun checkPaperlessConfig(address: String, token: String): Result<Unit> {
    delay(1_000)
    return Result.failure(Exception("Could not connect to $address"))
}
