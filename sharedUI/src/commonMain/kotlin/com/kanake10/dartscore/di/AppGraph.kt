package com.kanake10.dartscore.di

import androidx.lifecycle.ViewModel
import com.kanake10.dartscore.data.DatabasePath
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlin.reflect.KClass

/**
 * The app's dependency graph. It lives in sharedUI so it sees the bindings contributed to
 * [AppScope] by both sharedLogic (database, repository) and sharedUI (ViewModels).
 */
@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides @DatabasePath databasePath: String): AppGraph
    }
}

/** Creates the app's graph. Call once per process and keep the result. */
fun createAppGraph(databasePath: String): AppGraph =
    createGraphFactory<AppGraph.Factory>().create(databasePath)

/** Creates every ViewModel contributed to [AppScope] with `@ViewModelKey`. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppViewModelFactory(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    override val manualAssistedFactoryProviders:
        Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()
