package fr.skyle.escapy.di

import fr.skyle.escapy.domain.image.HintImageNormalizer
import fr.skyle.escapy.platform.alert.GameAlert
import fr.skyle.escapy.platform.alert.IosGameAlert
import fr.skyle.escapy.platform.image.IosHintImageNormalizer
import fr.skyle.escapy.platform.share.IosShareSheet
import fr.skyle.escapy.platform.share.ShareSheet
import fr.skyle.escapy.platform.sound.IosSoundPlayer
import fr.skyle.escapy.platform.sound.SoundPlayer
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<GameAlert> { IosGameAlert() }
    single<SoundPlayer> { IosSoundPlayer() }
    single<ShareSheet> { IosShareSheet() }
    single<HintImageNormalizer> { IosHintImageNormalizer() }
}
