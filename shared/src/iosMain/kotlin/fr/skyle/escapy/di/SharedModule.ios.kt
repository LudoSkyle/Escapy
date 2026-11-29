package fr.skyle.escapy.di

import fr.skyle.escapy.platform.alert.HintAlert
import fr.skyle.escapy.platform.alert.IosHintAlert
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformSharedModule: Module = module {
    single<HintAlert> { IosHintAlert() }
}
