package fr.skyle.escapy.di

import fr.skyle.escapy.platform.sound.AndroidSoundPlayer
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.platform.alert.AndroidGameAlert
import fr.skyle.escapy.platform.alert.GameAlert
import fr.skyle.escapy.platform.share.AndroidImageSharer
import fr.skyle.escapy.platform.share.ImageSharer
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<GameAlert> { AndroidGameAlert(context = androidContext()) }
    single<SoundPlayer> { AndroidSoundPlayer(context = androidContext()) }
    single<ImageSharer> { AndroidImageSharer(context = androidContext()) }
}
