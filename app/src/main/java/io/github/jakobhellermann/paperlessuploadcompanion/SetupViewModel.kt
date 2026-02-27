package io.github.jakobhellermann.paperlessuploadcompanion

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.edit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface CheckState {
    data object Idle : CheckState

    data object Checking : CheckState

    data class Failed(val message: String) : CheckState

    data object Success : CheckState
}

class SetupViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = ConfigRepository(application)

    val addressState = TextFieldState()
    val tokenState = TextFieldState()

    var checkState by mutableStateOf<CheckState>(CheckState.Idle)
        private set

    init {
        viewModelScope.launch {
            repo.config.first()?.let { saved ->
                addressState.edit { replace(0, length, saved.address) }
                tokenState.edit { replace(0, length, saved.token) }
            }
        }
        viewModelScope.launch {
            snapshotFlow { addressState.text.toString() + tokenState.text.toString() }
                .collect { if (checkState is CheckState.Failed) checkState = CheckState.Idle }
        }
    }

    fun resetToIdle() {
        checkState = CheckState.Idle
    }

    fun checkConfig() {
        checkState = CheckState.Checking
        viewModelScope.launch {
            val address = addressState.text.toString()
            val token = tokenState.text.toString()
            checkPaperlessConfig(address, token)
                .fold(
                    onSuccess = {
                        repo.save(address, token)
                        checkState = CheckState.Success
                    },
                    onFailure = { e ->
                        checkState = CheckState.Failed(e.message ?: "Unknown error")
                    },
                )
        }
    }
}

private suspend fun checkPaperlessConfig(address: String, token: String): Result<Unit> {
    return try {
        val response = PaperlessApi.create(address).getConfig(token.asBearerToken())
        if (response.isSuccessful) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("HTTP ${response.code()}: ${response.message()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
