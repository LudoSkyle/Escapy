package fr.skyle.escapy.di

import fr.skyle.escapy.platform.alert.AndroidHintAlert
import fr.skyle.escapy.platform.alert.HintAlert
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<HintAlert> { AndroidHintAlert(context = androidContext()) }
}
