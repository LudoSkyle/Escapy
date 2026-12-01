package fr.skyle.escapy.di

import fr.skyle.escapy.platform.sound.IosSoundPlayer
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.platform.alert.GameAlert
import fr.skyle.escapy.platform.alert.IosGameAlert
import fr.skyle.escapy.platform.share.ImageSharer
import fr.skyle.escapy.platform.share.IosImageSharer
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<GameAlert> { IosGameAlert() }
    single<SoundPlayer> { IosSoundPlayer() }
    single<ImageSharer> { IosImageSharer() }
}
