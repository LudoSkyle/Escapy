package fr.skyle.escapy.data.exception

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirebaseErrorMapperTest {

    @Test
    fun `a wrong password an unknown email and invalid credentials are the same failure`() {
        // Given
        val codes = listOf("ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_DISABLED")

        // When
        val failures = codes.map(::authFailureOf).toSet()

        // Then
        assertEquals(
            expected = setOf(AuthFailure.INVALID_CREDENTIALS),
            actual = failures,
        )
    }

    @Test
    fun `each other code of Firebase Auth has its failure`() {
        assertEquals(expected = AuthFailure.EMAIL_ALREADY_IN_USE, actual = authFailureOf("ERROR_EMAIL_ALREADY_IN_USE"))
        assertEquals(expected = AuthFailure.CREDENTIAL_ALREADY_IN_USE, actual = authFailureOf("ERROR_CREDENTIAL_ALREADY_IN_USE"))
        assertEquals(
            expected = AuthFailure.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL,
            actual = authFailureOf("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL"),
        )
        assertEquals(expected = AuthFailure.USER_MISMATCH, actual = authFailureOf("ERROR_USER_MISMATCH"))
        assertEquals(expected = AuthFailure.WEAK_PASSWORD, actual = authFailureOf("ERROR_WEAK_PASSWORD"))
        assertEquals(expected = AuthFailure.INVALID_EMAIL, actual = authFailureOf("ERROR_INVALID_EMAIL"))
        assertEquals(expected = AuthFailure.TOO_MANY_REQUESTS, actual = authFailureOf("ERROR_TOO_MANY_REQUESTS"))
        assertEquals(expected = AuthFailure.RECENT_SIGN_IN_REQUIRED, actual = authFailureOf("ERROR_REQUIRES_RECENT_LOGIN"))
        assertEquals(expected = AuthFailure.UNKNOWN, actual = authFailureOf("ERROR_SOMETHING_NEW"))
        assertEquals(expected = AuthFailure.UNKNOWN, actual = authFailureOf(null))
    }

    @Test
    fun `the reason of a refused call is read from its details`() {
        assertEquals(
            expected = "AVATAR_INVALID",
            actual = functionReasonOf(mapOf("reason" to "AVATAR_INVALID")),
        )
        assertNull(functionReasonOf(null))
        assertNull(functionReasonOf("AVATAR_INVALID"))
        assertNull(functionReasonOf(mapOf("other" to "value")))
    }

    @Test
    fun `an account gone or a token refused ends the session and nothing else does`() {
        // Firebase Auth's codes, the same on both platforms
        assertTrue(isRevokedSession(errorCode = "ERROR_USER_NOT_FOUND", message = null))
        assertTrue(isRevokedSession(errorCode = "ERROR_USER_DISABLED", message = null))
        assertTrue(isRevokedSession(errorCode = "ERROR_USER_TOKEN_EXPIRED", message = null))
        assertTrue(isRevokedSession(errorCode = "ERROR_INVALID_USER_TOKEN", message = null))
        // Android's internal error when the server refuses the refresh token, an emulator restarted
        assertTrue(isRevokedSession(errorCode = null, message = "An internal error has occurred. [ INVALID_REFRESH_TOKEN ]"))
        assertFalse(isRevokedSession(errorCode = "ERROR_NETWORK_REQUEST_FAILED", message = "A network error"))
        assertFalse(isRevokedSession(errorCode = null, message = null))
    }
}
