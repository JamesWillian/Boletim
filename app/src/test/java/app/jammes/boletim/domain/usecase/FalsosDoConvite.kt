package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.RespostasAoConvite
import app.jammes.boletim.domain.repository.AvaliacaoNaLoja
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.time.LocalDate

/** As respostas ao convite guardadas só na memória, do jeito que o DataStore guarda. */
internal class RespostasNaMemoria(var guardadas: RespostasAoConvite = RespostasAoConvite()) : AvaliacaoNaLoja {

    override suspend fun respostas() = guardadas

    override suspend fun aceitou() {
        guardadas = guardadas.copy(aceitou = true)
    }

    override suspend fun recusou(dia: LocalDate) {
        guardadas = guardadas.copy(recusas = guardadas.recusas + 1, ultimaRecusa = dia)
    }
}

/** Um repositório que só sabe quantas notas já foram lançadas, somando todas as matérias. */
internal class NotasLancadas(var quantas: Int) : AvaliacaoRepository {
    override suspend fun contarComNota() = quantas
    override fun observeByDisciplina(disciplinaId: Long): Flow<List<AvaliacaoDomain>> = emptyFlow()
    override fun observeByPeriodo(periodoId: Long): Flow<List<AvaliacaoDomain>> = emptyFlow()
    override fun observeByAnoLetivo(anoLetivoId: Long): Flow<List<AvaliacaoDomain>> = emptyFlow()
    override suspend fun upsert(avaliacao: AvaliacaoDomain) = 0L
    override suspend fun delete(avaliacao: AvaliacaoDomain) = Unit
}
