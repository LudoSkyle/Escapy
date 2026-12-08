package fr.skyle.escapy.ui.screen.signin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.usecase.auth.SignInWithEmailUseCase
import fr.skyle.escapy.ui.core.error.AccountError
import fr.skyle.escapy.ui.core.error.toAccountError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SignInViewModel(
    private val signInWithEmailUseCase: SignInWithEmailUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUIState())
    val uiState: StateFlow<SignInUIState> = _uiState.asStateFlow()

    private val _event = Channel<SignInEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    /** The email changed: its error no longer applies. */
    fun onEmailEdited() {
        _uiState.update { uiState ->
            uiState.copy(emailError = null)
        }
    }

    /** The password changed: its error no longer applies. */
    fun onPasswordEdited() {
        _uiState.update { uiState ->
            uiState.copy(passwordError = null)
        }
    }

    // The text being written stays in the screen, where each key is shown at once: given on sending.
    // A missing field is told under it rather than sent
    fun onSignInClicked(email: String, password: String) {
        if (_uiState.value.isSigningIn) return
        val emailError = AccountError.MISSING_EMAIL.takeIf { email.isBlank() }
        val passwordError = AccountError.MISSING_PASSWORD.takeIf { password.isEmpty() }
        if (emailError != null || passwordError != null) {
            _uiState.update { uiState ->
                uiState.copy(emailError = emailError, passwordError = passwordError)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(isSigningIn = true)
            }

            var isSignedIn = false
            try {
                // The session changes: the app opens the home screen
                signInWithEmailUseCase(email = email, password = password)
                isSignedIn = true
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to sign in" }

                _event.send(SignInEvent.ShowError(error = exception.toAccountError()))
            } finally {
                // Signed in, the button keeps its progress until the home screen replaces this one
                if (!isSignedIn) {
                    _uiState.update { uiState ->
                        uiState.copy(isSigningIn = false)
                    }
                }
            }
        }
    }

    data class SignInUIState(
        // Shown under their field: a field left empty
        val emailError: AccountError? = null,
        val passwordError: AccountError? = null,
        val isSigningIn: Boolean = false,
    )

    sealed interface SignInEvent {
        data class ShowError(val error: AccountError) : SignInEvent
    }
}
