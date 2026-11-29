package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.toHint
import fr.skyle.escapy.domain.model.Hint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal class WatchHintsUseCaseImpl(
    private val hintRepository: HintRepository,
) : WatchHintsUseCase {

    override fun invoke(gameId: String): Flow<List<Hint>> =
        hintRepository.watchHints(gameId = gameId)
            // A hint of a kind this version does not know is left out
            .map { stored -> stored.mapNotNull { hint -> hint.toHint() } }
            // A refusal is no error here: the game tells the user why they lost it
            .catch { exception -> if (exception !is AccessDeniedException) throw exception.toDomainException() }
}
