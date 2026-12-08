package fr.skyle.escapy.data.repository.session

import fr.skyle.escapy.data.exception.isRevokedSession
import platform.Foundation.NSError
import platform.Foundation.NSLocalizedDescriptionKey
import platform.Foundation.NSUnderlyingErrorKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TokenRefreshTest {

    // An error of Firebase Auth as the iOS SDK builds it: a public code, named in its user info
    private fun authError(code: Long, name: String, underlying: NSError? = null): NSError =
        NSError(
            domain = "FIRAuthErrorDomain",
            code = code,
            userInfo = buildMap<Any?, Any?> {
                put("FIRAuthErrorUserInfoNameKey", name)
                put(NSLocalizedDescriptionKey, "An error of Firebase Auth")
                underlying?.let { error -> put(NSUnderlyingErrorKey, error) }
            },
        )

    // The answer of the server the SDK does not know, kept by its internal error
    private fun serverAnswer(message: String): NSError =
        NSError(
            domain = "FIRAuthInternalErrorDomain",
            code = 3,
            userInfo = mapOf<Any?, Any?>(
                "FIRAuthErrorUserInfoDeserializedResponseKey" to mapOf("code" to 400, "message" to message),
            ),
        )

    private fun isRevoked(error: NSError): Boolean {
        val refusal = tokenRefusalOf(error)
        return isRevokedSession(errorCode = refusal.errorCode, message = refusal.message)
    }

    @Test
    fun `a refresh token the server refuses ends the session`() {
        // Given
        val error = authError(code = 17999, name = "ERROR_INTERNAL_ERROR", underlying = serverAnswer(message = "INVALID_REFRESH_TOKEN"))

        // When
        val refusal = tokenRefusalOf(error)

        // Then
        assertEquals(
            expected = "ERROR_INTERNAL_ERROR",
            actual = refusal.errorCode,
        )
        assertTrue(isRevoked(error))
    }

    @Test
    fun `an account deleted or disabled or a token revoked ends the session`() {
        assertTrue(isRevoked(authError(code = 17011, name = "ERROR_USER_NOT_FOUND")))
        assertTrue(isRevoked(authError(code = 17005, name = "ERROR_USER_DISABLED")))
        assertTrue(isRevoked(authError(code = 17021, name = "ERROR_USER_TOKEN_EXPIRED")))
        assertTrue(isRevoked(authError(code = 17017, name = "ERROR_INVALID_USER_TOKEN")))
    }

    @Test
    fun `a lost network or another internal error keeps the session`() {
        assertFalse(isRevoked(authError(code = 17020, name = "ERROR_NETWORK_REQUEST_FAILED")))
        assertFalse(isRevoked(authError(code = 17999, name = "ERROR_INTERNAL_ERROR")))
        assertFalse(isRevoked(authError(code = 17999, name = "ERROR_INTERNAL_ERROR", underlying = serverAnswer(message = "INTERNAL"))))
    }
}
