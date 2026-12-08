package fr.skyle.escapy.ui.screen.signup.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.exception.EmailAlreadyInUseException
import fr.skyle.escapy.domain.exception.InvalidEmailException
import fr.skyle.escapy.domain.usecase.auth.SignUpWithEmailUseCase
import fr.skyle.escapy.ui.core.error.AccountError
import fr.skyle.escapy.ui.core.error.newPasswordErrorOf
import fr.skyle.escapy.ui.core.error.toAccountError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SignUpViewModel(
    private val signUpWithEmailUseCase: SignUpWithEmailUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUIState())
    val uiState: StateFlow<SignUpUIState> = _uiState.asStateFlow()

    private val _event = Channel<SignUpEvent>(Channel.BUFFERED)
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
    // A field left empty, or a password that breaks a rule, is told under it rather than sent
    fun onSignUpClicked(email: String, password: String) {
        if (_uiState.value.isSigningUp) return
        val emailError = AccountError.MISSING_EMAIL.takeIf { email.isBlank() }
        val passwordError = newPasswordErrorOf(password)
        if (emailError != null || passwordError != null) {
            _uiState.update { uiState ->
                uiState.copy(emailError = emailError, passwordError = passwordError)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(isSigningUp = true)
            }

            var isSignedIn = false
            try {
                // The session changes: the app opens the home screen
                signUpWithEmailUseCase(email = email, password = password)
                isSignedIn = true
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: EmailAlreadyInUseException) {
                _uiState.update { uiState ->
                    uiState.copy(emailError = AccountError.EMAIL_ALREADY_IN_USE)
                }
            } catch (exception: InvalidEmailException) {
                _uiState.update { uiState ->
                    uiState.copy(emailError = AccountError.INVALID_EMAIL)
                }
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to sign up" }

                _event.send(SignUpEvent.ShowError(error = exception.toAccountError()))
            } finally {
                // Signed in, the button keeps its progress until the home screen replaces this one
                if (!isSignedIn) {
                    _uiState.update { uiState ->
                        uiState.copy(isSigningUp = false)
                    }
                }
            }
        }
    }

    data class SignUpUIState(
        // Shown under the email: an email already used, or not an email
        val emailError: AccountError? = null,
        // Shown under the password: empty, or breaking a rule of the policy
        val passwordError: AccountError? = null,
        val isSigningUp: Boolean = false,
    )

    sealed interface SignUpEvent {
        data class ShowError(val error: AccountError) : SignUpEvent
    }
}
