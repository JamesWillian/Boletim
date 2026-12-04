package app.jammes.boletim.domain.model

import java.time.LocalDate
import kotlin.time.Instant

/**
 * Os dados dos testes da agenda: os bimestres de 2026, com as férias de julho e as de fim de ano, e
 * hoje numa quarta, 2 de dezembro, no fim do 4º bimestre.
 */
internal object ExemplosDaAgenda {

    val HOJE: LocalDate = LocalDate.of(2026, 12, 2) // uma quarta

    val PERIODOS = listOf(
        periodo(1, LocalDate.of(2026, 2, 4), LocalDate.of(2026, 4, 30)), // começa numa quarta
        periodo(2, LocalDate.of(2026, 5, 4), LocalDate.of(2026, 7, 10)),
        periodo(3, LocalDate.of(2026, 7, 28), LocalDate.of(2026, 9, 30)), // começa numa terça
        periodo(4, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 18)),
    )

    val REGRA = RegraAvaliacaoDomain(
        anoLetivoId = 1, disciplinaId = null,
        mediaMinima = 7.0, mediaRecuperacao = 5.0, frequenciaMinima = 75.0,
        tipoMedia = TipoMedia.SIMPLES,
    )

    val PORTUGUES = disciplina(1, "Português", ordem = 1)
    val MATEMATICA = disciplina(2, "Matemática", ordem = 2)

    private val CRIADO_EM = Instant.fromEpochMilliseconds(0)

    fun periodo(numero: Int, inicio: LocalDate, fim: LocalDate) =
        PeriodoDomain(id = numero.toLong(), anoLetivoId = 1, periodo = numero, dataInicio = inicio, dataFim = fim)

    fun disciplina(id: Long, nome: String, ordem: Int = id.toInt(), ativa: Boolean = true) =
        DisciplinaDomain(id = id, nome = nome, ordem = ordem, ativa = ativa, materiaId = id, anoLetivoId = 1)

    fun avaliacao(
        id: Long,
        disciplina: DisciplinaDomain,
        data: LocalDate?,
        nota: Double? = null,
        periodoId: Long? = 4,
        tipo: TipoAvaliacao = TipoAvaliacao.NORMAL,
    ) = AvaliacaoDomain(
        id = id, disciplinaId = disciplina.id, periodoId = periodoId, nome = "Prova $id", nota = nota,
        notaMaxima = 10.0, peso = 1.0, tipo = tipo, data = data, criadoEm = CRIADO_EM,
    )

    fun atividade(id: Long, disciplina: DisciplinaDomain, data: LocalDate, feita: Boolean = false) = AtividadeDomain(
        id = id, disciplinaId = disciplina.id, nome = "Lição $id", data = data, concluida = feita, criadoEm = CRIADO_EM,
    )

    /** A avaliação como item da agenda, sem a média: para os testes que não olham para ela. */
    fun itemDeAvaliacao(avaliacao: AvaliacaoDomain, disciplina: DisciplinaDomain) = ItemDaAgenda.Avaliacao(
        avaliacao = avaliacao, disciplina = disciplina, data = avaliacao.data!!, periodo = PERIODOS[3],
        regra = REGRA, media = null,
    )

    fun itemDeAtividade(atividade: AtividadeDomain, disciplina: DisciplinaDomain) = ItemDaAgenda.Atividade(atividade, disciplina)
}
