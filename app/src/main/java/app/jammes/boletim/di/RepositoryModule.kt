package app.jammes.boletim.di

import app.jammes.boletim.data.repository.AlunoRepositoryImpl
import app.jammes.boletim.data.repository.AnoLetivoRepositoryImpl
import app.jammes.boletim.data.repository.AtividadeRepositoryImpl
import app.jammes.boletim.data.repository.AvaliacaoRepositoryImpl
import app.jammes.boletim.data.repository.BackupRepositoryImpl
import app.jammes.boletim.data.repository.ConfiguracoesRepositoryImpl
import app.jammes.boletim.data.repository.ContextoRepositoryImpl
import app.jammes.boletim.data.repository.DicasRepositoryImpl
import app.jammes.boletim.data.repository.DisciplinaRepositoryImpl
import app.jammes.boletim.data.repository.FaltaRepositoryImpl
import app.jammes.boletim.data.repository.HorarioRepositoryImpl
import app.jammes.boletim.data.repository.MateriaRepositoryImpl
import app.jammes.boletim.data.repository.NotificacaoRepositoryImpl
import app.jammes.boletim.data.repository.RegraAvaliacaoRepositoryImpl
import app.jammes.boletim.data.repository.TransacaoImpl
import app.jammes.boletim.domain.repository.AlunoRepository
import app.jammes.boletim.domain.repository.AnoLetivoRepository
import app.jammes.boletim.domain.repository.AtividadeRepository
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import app.jammes.boletim.domain.repository.BackupRepository
import app.jammes.boletim.domain.repository.ConfiguracoesRepository
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.repository.DicasRepository
import app.jammes.boletim.domain.repository.DisciplinaRepository
import app.jammes.boletim.domain.repository.FaltaRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.repository.MateriaRepository
import app.jammes.boletim.domain.repository.NotificacaoRepository
import app.jammes.boletim.domain.repository.RegraAvaliacaoRepository
import app.jammes.boletim.domain.repository.Transacao
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAlunoRepository(impl: AlunoRepositoryImpl): AlunoRepository

    @Binds
    @Singleton
    abstract fun bindDicasRepository(impl: DicasRepositoryImpl): DicasRepository

    @Binds
    @Singleton
    abstract fun bindConfiguracoesRepository(impl: ConfiguracoesRepositoryImpl): ConfiguracoesRepository

    @Binds
    @Singleton
    abstract fun bindAnoLetivoRepository(impl: AnoLetivoRepositoryImpl): AnoLetivoRepository

    @Binds
    @Singleton
    abstract fun bindMateriaRepository(impl: MateriaRepositoryImpl): MateriaRepository

    @Binds
    @Singleton
    abstract fun bindDisciplinaRepository(impl: DisciplinaRepositoryImpl): DisciplinaRepository

    @Binds
    @Singleton
    abstract fun bindAvaliacaoRepository(impl: AvaliacaoRepositoryImpl): AvaliacaoRepository

    @Binds
    @Singleton
    abstract fun bindFaltaRepository(impl: FaltaRepositoryImpl): FaltaRepository

    @Binds
    @Singleton
    abstract fun bindRegraAvaliacaoRepository(impl: RegraAvaliacaoRepositoryImpl): RegraAvaliacaoRepository

    @Binds
    @Singleton
    abstract fun bindContextoRepository(impl: ContextoRepositoryImpl): ContextoRepository

    @Binds
    @Singleton
    abstract fun bindTransacao(impl: TransacaoImpl): Transacao

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindNotificacaoRepository(impl: NotificacaoRepositoryImpl): NotificacaoRepository

    @Binds
    @Singleton
    abstract fun bindAtividadeRepository(impl: AtividadeRepositoryImpl): AtividadeRepository

    @Binds
    @Singleton
    abstract fun bindHorarioRepository(impl: HorarioRepositoryImpl): HorarioRepository
}