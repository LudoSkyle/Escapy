package fr.skyle.escapy.di

import fr.skyle.escapy.domain.image.HintImageNormalizer
import fr.skyle.escapy.platform.alert.AndroidGameAlert
import fr.skyle.escapy.platform.alert.GameAlert
import fr.skyle.escapy.platform.image.AndroidHintImageNormalizer
import fr.skyle.escapy.platform.share.AndroidShareSheet
import fr.skyle.escapy.platform.share.ShareSheet
import fr.skyle.escapy.platform.sound.AndroidSoundPlayer
import fr.skyle.escapy.platform.sound.SoundPlayer
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<GameAlert> { AndroidGameAlert(context = androidContext()) }
    single<SoundPlayer> { AndroidSoundPlayer(context = androidContext()) }
    single<ShareSheet> { AndroidShareSheet(context = androidContext()) }
    single<HintImageNormalizer> { AndroidHintImageNormalizer() }
}
