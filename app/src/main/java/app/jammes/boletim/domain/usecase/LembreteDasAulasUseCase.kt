package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.AnoParaLembrar
import app.jammes.boletim.domain.model.inicioDosLembretes
import app.jammes.boletim.domain.model.lembretesDevidos
import app.jammes.boletim.domain.model.proximoLembrete
import app.jammes.boletim.domain.model.turnosDasGrades
import app.jammes.boletim.domain.repository.AgendaDoLembrete
import app.jammes.boletim.domain.repository.AlunoRepository
import app.jammes.boletim.domain.repository.AnoLetivoRepository
import app.jammes.boletim.domain.repository.ConfiguracoesRepository
import app.jammes.boletim.domain.repository.DisciplinaRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.repository.LembretesNoCelular
import jakarta.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

/**
 * O despertador do lembrete das aulas tocou. Mostra o lembrete de cada ano letivo com grade que chegou
 * desde o último ([inicioDosLembretes]) e guarda até quando tocou. Só as aulas: as provas e as atividades
 * ficam para outros lembretes. Com as notificações desligadas, não faz nada.
 */
class LembrarAulas @Inject constructor(
    private val configuracoesRepository: ConfiguracoesRepository,
    private val alunoRepository: AlunoRepository,
    private val anoLetivoRepository: AnoLetivoRepository,
    private val disciplinaRepository: DisciplinaRepository,
    private val horarioRepository: HorarioRepository,
    private val lembretes: LembretesNoCelular,
) {
    suspend operator fun invoke(agora: ZonedDateTime) {
        if (!configuracoesRepository.configuracoes.first().notificacoesAtivas) return
        val tocouAte = configuracoesRepository.lembreteDasAulasAte() ?: agora.toInstant()
        val desde = inicioDosLembretes(LocalDateTime.ofInstant(tocouAte, agora.zone), agora.toLocalDateTime())

        val devidos = lembretesDevidos(anosParaLembrar(agora.toLocalDate()), desde, agora.toLocalDateTime())
        // Sem a permissão do Android, o lembrete passa: o de amanhã já não serve depois das aulas
        if (devidos.isNotEmpty() && lembretes.podeMostrar()) devidos.forEach(lembretes::mostrar)
        configuracoesRepository.marcarLembreteDasAulasAte(agora.toInstant())
    }

    /**
     * Os anos letivos com grade de todos os alunos, deste ano e do próximo: o lembrete das 20h do dia 31
     * é das aulas do dia 1º.
     */
    private suspend fun anosParaLembrar(hoje: LocalDate): List<AnoParaLembrar> {
        val grades = horarioRepository.observeTodasAsGrades().first()
        val alunos = alunoRepository.observeAluno().first()
        return alunos.flatMap { aluno ->
            anoLetivoRepository.observeByAluno(aluno.id).first()
                .filter { it.ano == hoje.year || it.ano == hoje.year + 1 }
                .mapNotNull { ano ->
                    val grade = grades[ano.id]?.takeUnless { it.vazia } ?: return@mapNotNull null
                    AnoParaLembrar(
                        alunoId = aluno.id,
                        nome = nomeNaLista(alunos, aluno.id),
                        anoLetivo = ano,
                        grade = grade,
                        disciplinas = disciplinaRepository.observeByAnoLetivo(ano.id).first(),
                    )
                }
        }
    }
}

/**
 * Marca o despertador do lembrete das aulas para o próximo, pelos turnos das grades. Desmarca com as
 * notificações desligadas ou sem grade nenhuma. Um lembrete que devia ter tocado há pouco (o despertador
 * atrasou e o app abriu antes) fica marcado para já.
 */
class ReagendarLembreteDasAulas @Inject constructor(
    private val configuracoesRepository: ConfiguracoesRepository,
    private val horarioRepository: HorarioRepository,
    private val agenda: AgendaDoLembrete,
) {
    suspend operator fun invoke(agora: ZonedDateTime = ZonedDateTime.now()) {
        val ativas = configuracoesRepository.configuracoes.first().notificacoesAtivas
        val turnos = turnosDasGrades(horarioRepository.observeTodasAsGrades().first().values)
        if (!ativas || turnos.isEmpty()) {
            agenda.desmarcar()
            return
        }
        // Na primeira vez, os lembretes começam a contar daqui: nenhum de antes toca
        val tocouAte = configuracoesRepository.lembreteDasAulasAte()
            ?: agora.toInstant().also { configuracoesRepository.marcarLembreteDasAulasAte(it) }
        val desde = inicioDosLembretes(LocalDateTime.ofInstant(tocouAte, agora.zone), agora.toLocalDateTime())
        val proximo = proximoLembrete(turnos, desde) ?: return agenda.desmarcar()
        agenda.marcar(maxOf(proximo, agora.toLocalDateTime()).atZone(agora.zone))
    }
}

/**
 * Enquanto o app roda, a chave das notificações e os turnos das grades marcam o despertador do lembrete
 * de novo a cada mudança. A primeira leitura também marca, a cada vez que o app abre. Não termina.
 */
class AcompanharLembreteDasAulas @Inject constructor(
    private val configuracoesRepository: ConfiguracoesRepository,
    private val horarioRepository: HorarioRepository,
    private val reagendar: ReagendarLembreteDasAulas,
) {
    suspend operator fun invoke() {
        combine(
            configuracoesRepository.configuracoes.map { it.notificacoesAtivas },
            horarioRepository.observeTodasAsGrades().map { turnosDasGrades(it.values) },
        ) { ativas, turnos -> ativas to turnos }
            .distinctUntilChanged()
            .collect { reagendar() }
    }
}
