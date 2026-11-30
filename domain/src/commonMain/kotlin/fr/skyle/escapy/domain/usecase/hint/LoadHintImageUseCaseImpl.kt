package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class LoadHintImageUseCaseImpl(
    private val hintRepository: HintRepository,
) : LoadHintImageUseCase {

    override suspend fun invoke(imagePath: String): ByteArray =
        withDomainExceptions { hintRepository.readHintImage(imagePath = imagePath) }
}
