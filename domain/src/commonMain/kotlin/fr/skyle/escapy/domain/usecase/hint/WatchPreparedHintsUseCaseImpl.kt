package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.toPreparedHint
import fr.skyle.escapy.domain.model.PreparedHint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal class WatchPreparedHintsUseCaseImpl(
    private val hintRepository: HintRepository,
) : WatchPreparedHintsUseCase {

    override fun invoke(gameId: String): Flow<List<PreparedHint>> =
        hintRepository.watchPreparedHints(gameId = gameId)
            .map { stored -> stored.map { hint -> hint.toPreparedHint() } }
            // A refusal is no error here: the game tells the user why they lost it
            .catch { exception -> if (exception !is AccessDeniedException) throw exception.toDomainException() }
}
