package fr.skyle.escapy.domain.usecase.session

/**
 * Whether the session kept on the device is over for the server: the account was deleted or disabled
 * elsewhere, or its token is refused. False when it is valid or when it cannot tell, offline.
 */
interface IsSessionRevokedUseCase {
    suspend operator fun invoke(): Boolean
}
