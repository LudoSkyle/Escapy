package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.data.repository.mission.api.MissionRepository
import fr.skyle.escapy.domain.exception.QrCodeUnknownException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.domain.validation.MissionQrCode

internal class ScanMissionQrCodeUseCaseImpl(
    private val missionRepository: MissionRepository,
) : ScanMissionQrCodeUseCase {

    override suspend fun invoke(gameId: String, content: String): QrScan {
        if (!MissionQrCode.isMissionQrCode(content)) throw QrCodeUnknownException()
        val scan = withDomainExceptions { missionRepository.scanQrCode(gameId = gameId, code = content.trim()) }
        val result = QrScanResult.entries.firstOrNull { result -> result.name == scan.result }
            // A result of a newer server: the scan did something, which the missions show
            ?: QrScanResult.ALREADY_UNLOCKED
        return QrScan(result = result, missionId = scan.missionId, missionTitle = scan.missionTitle)
    }
}
