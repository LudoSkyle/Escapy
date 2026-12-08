package fr.skyle.escapy.ui.screen.linkaccount.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.exception.EmailAlreadyInUseException
import fr.skyle.escapy.domain.exception.InvalidEmailException
import fr.skyle.escapy.domain.model.GoogleTokens
import fr.skyle.escapy.domain.usecase.account.LinkGuestAccountUseCase
import fr.skyle.escapy.domain.usecase.account.LinkGuestWithGoogleUseCase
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

/** Gives the guest account an email and a password: everything in it is kept. */
class LinkAccountViewModel(
    private val linkGuestAccountUseCase: LinkGuestAccountUseCase,
    private val linkGuestWithGoogleUseCase: LinkGuestWithGoogleUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LinkAccountUIState())
    val uiState: StateFlow<LinkAccountUIState> = _uiState.asStateFlow()

    private val _event = Channel<LinkAccountEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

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
    fun onLinkClicked(email: String, password: String) {
        if (_uiState.value.isBusy) return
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
                uiState.copy(isLinking = true)
            }

            try {
                linkGuestAccountUseCase(email = email, password = password)

                _uiState.update { uiState ->
                    uiState.copy(linkedTo = email.trim())
                }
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
                Logger.w(throwable = exception) { "Failed to link the guest account" }

                _event.send(LinkAccountEvent.ShowError(error = exception.toAccountError()))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(isLinking = false)
                }
            }
        }
    }

    // The Route asks Google for the token natively, then gives it here
    fun onGoogleTokensReceived(tokens: GoogleTokens) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(isLinkingWithGoogle = true)
            }

            try {
                linkGuestWithGoogleUseCase(tokens = tokens)

                _uiState.update { uiState ->
                    uiState.copy(isLinkedWithGoogle = true)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to link the guest account to Google" }

                _event.send(LinkAccountEvent.ShowError(error = exception.toAccountError()))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(isLinkingWithGoogle = false)
                }
            }
        }
    }

    fun onGoogleSignInFailed(exception: Exception) {
        Logger.e(throwable = exception) { "Google gave no token" }

        viewModelScope.launch {
            _event.send(LinkAccountEvent.ShowError(error = AccountError.UNKNOWN))
        }
    }

    data class LinkAccountUIState(
        val emailError: AccountError? = null,
        // Shown under the password: empty, or breaking a rule of the policy
        val passwordError: AccountError? = null,
        val isLinking: Boolean = false,
        val isLinkingWithGoogle: Boolean = false,
        // The email the account is linked to, once linked: the screen says a verification email left
        val linkedTo: String? = null,
        val isLinkedWithGoogle: Boolean = false,
    ) {
        val isBusy: Boolean
            get() = isLinking || isLinkingWithGoogle
    }

    sealed interface LinkAccountEvent {
        data class ShowError(val error: AccountError) : LinkAccountEvent
    }
}
