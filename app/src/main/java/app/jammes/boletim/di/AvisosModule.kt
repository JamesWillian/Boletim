package app.jammes.boletim.di

import app.jammes.boletim.avisos.AgendaDoLembreteImpl
import app.jammes.boletim.avisos.AgendaDosAvisosImpl
import app.jammes.boletim.avisos.AvisosNoCelularImpl
import app.jammes.boletim.avisos.LembretesNoCelularImpl
import app.jammes.boletim.domain.repository.AgendaDoLembrete
import app.jammes.boletim.domain.repository.AgendaDosAvisos
import app.jammes.boletim.domain.repository.AvisosNoCelular
import app.jammes.boletim.domain.repository.LembretesNoCelular
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** As notificações do Android e o despertador dos horários, atrás das interfaces do domínio. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AvisosModule {

    @Binds
    @Singleton
    abstract fun bindAvisosNoCelular(impl: AvisosNoCelularImpl): AvisosNoCelular

    @Binds
    @Singleton
    abstract fun bindAgendaDosAvisos(impl: AgendaDosAvisosImpl): AgendaDosAvisos

    @Binds
    @Singleton
    abstract fun bindLembretesNoCelular(impl: LembretesNoCelularImpl): LembretesNoCelular

    @Binds
    @Singleton
    abstract fun bindAgendaDoLembrete(impl: AgendaDoLembreteImpl): AgendaDoLembrete
}
