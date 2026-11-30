package fr.skyle.escapy.ui.screen.welcome.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.platform.google.rememberGoogleSignInLauncher
import fr.skyle.escapy.platform.google.requestTokensOrNull
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.session_expired
import fr.skyle.escapy.ui.core.error.accountErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.welcome.ui.WelcomeViewModel.WelcomeEvent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WelcomeRoute(
    navigateToSignIn: () -> Unit,
    navigateToSignUp: () -> Unit,
    // The session kept on the device was refused at the launch, and ended: told once, here
    isSessionExpired: Boolean,
    onSessionExpiredShown: () -> Unit,
    viewModel: WelcomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarState = rememberESSnackbarState()
    val errorMessages = accountErrorMessages()
    val googleSignIn = rememberGoogleSignInLauncher()
    val scope = rememberCoroutineScope()

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is WelcomeEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    val sessionExpiredMessage = stringResource(Res.string.session_expired)
    LaunchedEffect(isSessionExpired) {
        if (isSessionExpired) {
            onSessionExpiredShown()
            snackbarState.show(message = sessionExpiredMessage)
        }
    }

    WelcomeScreen(
        isSigningInAsGuest = uiState.isSigningInAsGuest,
        isSigningInWithGoogle = uiState.isSigningInWithGoogle,
        isGoogleAvailable = googleSignIn.isAvailable,
        snackbarState = snackbarState,
        onSignInClicked = navigateToSignIn,
        onSignUpClicked = navigateToSignUp,
        onContinueWithGoogleClicked = {
            scope.launch {
                googleSignIn.requestTokensOrNull(onFailure = viewModel::onGoogleSignInFailed)
                    ?.let(viewModel::onGoogleTokensReceived)
            }
        },
        onContinueAsGuestClicked = viewModel::onContinueAsGuestClicked,
    )
}
