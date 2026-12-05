package app.jammes.boletim.data.mapper

import app.jammes.boletim.data.local.entity.AlunoEntity
import app.jammes.boletim.data.local.entity.AnoLetivoEntity
import app.jammes.boletim.data.local.entity.AtividadeEntity
import app.jammes.boletim.data.local.entity.AulaEntity
import app.jammes.boletim.data.local.entity.AvaliacaoEntity
import app.jammes.boletim.data.local.entity.ContagemDoAluno
import app.jammes.boletim.data.local.entity.ContagemLancamentos
import app.jammes.boletim.data.local.entity.DisciplinaComDados
import app.jammes.boletim.data.local.entity.DisciplinaEntity
import app.jammes.boletim.data.local.entity.FaltaEntity
import app.jammes.boletim.data.local.entity.HorarioComAulas
import app.jammes.boletim.data.local.entity.HorarioEntity
import app.jammes.boletim.data.local.entity.MateriaEntity
import app.jammes.boletim.data.local.entity.NotificacaoEntity
import app.jammes.boletim.data.local.entity.PeriodoEntity
import app.jammes.boletim.data.local.entity.RegraAvaliacaoEntity
import app.jammes.boletim.domain.model.AlunoDomain
import app.jammes.boletim.domain.model.AnoLetivoDomain
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.DisciplinaDados
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.FaltaDomain
import app.jammes.boletim.domain.model.FonteMateria
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.Horario
import app.jammes.boletim.domain.model.IconeMateria
import app.jammes.boletim.domain.model.Lancamentos
import app.jammes.boletim.domain.model.MateriaDomain
import app.jammes.boletim.domain.model.NotificacaoDomain
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.ResumoDoAluno
import app.jammes.boletim.domain.model.TipoArredondamento
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.TipoMedia
import app.jammes.boletim.domain.model.TipoNotificacao
import app.jammes.boletim.domain.model.TipoPeriodo

fun AlunoEntity.toDomain(): AlunoDomain = AlunoDomain(
    id = id,
    nome = nome,
    avatar = avatar,
    ativo = ativo,
    criadoEm = criadoEm
)

fun AlunoDomain.toEntity(): AlunoEntity = AlunoEntity(
    id = id,
    nome = nome.trim(),
    avatar = avatar?.trim(),
    ativo = ativo,
    criadoEm = criadoEm
)

fun AnoLetivoEntity.toDomain(periodos: List<PeriodoDomain> = emptyList()): AnoLetivoDomain = AnoLetivoDomain(
    id = id,
    ano = ano,
    serie = serie,
    tipoPeriodo = TipoPeriodo.fromString(tipoPeriodo),
    qtdPeriodos = qtdPeriodos,
    ativo = ativo,
    alunoId = alunoId,
    periodo = periodos
)

fun AnoLetivoDomain.toEntity(): AnoLetivoEntity = AnoLetivoEntity(
    id = id,
    ano = ano,
    serie = serie,
    tipoPeriodo = TipoPeriodo.toString(tipoPeriodo),
    qtdPeriodos = qtdPeriodos,
    ativo = ativo,
    alunoId = alunoId
)

fun PeriodoEntity.toDomain(): PeriodoDomain = PeriodoDomain(
    id = id,
    periodo = periodo,
    anoLetivoId = anoLetivoId,
    dataInicio = dataInicio,
    dataFim = dataFim
)

fun PeriodoDomain.toEntity(): PeriodoEntity = PeriodoEntity(
    id = id,
    periodo = periodo,
    anoLetivoId = anoLetivoId,
    dataInicio = dataInicio,
    dataFim = dataFim
)

fun MateriaEntity.toDomain(): MateriaDomain = MateriaDomain(
    id = id,
    nome = nome,
    abreviacao = abreviacao,
    cor = cor,
    icone = IconeMateria.fromString(icone),
    fonte = FonteMateria.fromInt(fonte)
)

fun MateriaDomain.toEntity(): MateriaEntity = MateriaEntity(
    id = id,
    nome = nome.trim(),
    abreviacao = abreviacao?.trim(),
    cor = cor,
    icone = IconeMateria.toString(icone),
    fonte = FonteMateria.toInt(fonte)
)

fun DisciplinaEntity.toDomain(): DisciplinaDomain = DisciplinaDomain(
    id = id,
    nome = nome,
    abreviacao = abreviacao,
    cor = cor,
    icone = IconeMateria.fromString(icone),
    totalAulas = totalAulas,
    professor = professor,
    periodoInicio = periodoInicio,
    periodoFim = periodoFim,
    ativa = ativa == 1,
    ordem = ordem,
    materiaId = materiaId,
    anoLetivoId = anoLetivoId
)

fun DisciplinaDomain.toEntity(): DisciplinaEntity = DisciplinaEntity(
    id = id,
    nome = nome.trim(),
    abreviacao = abreviacao?.trim(),
    cor = cor,
    icone = IconeMateria.toString(icone),
    totalAulas = totalAulas,
    professor = professor?.trim(),
    periodoInicio = periodoInicio,
    periodoFim = periodoFim,
    ativa = if (ativa) 1 else 0,
    ordem = ordem,
    materiaId = materiaId,
    anoLetivoId = anoLetivoId
)

fun AvaliacaoEntity.toDomain(): AvaliacaoDomain = AvaliacaoDomain(
    id = id,
    disciplinaId = disciplinaId,
    periodoId = periodoId,
    nome = nome,
    nota = nota,
    notaMaxima = notaMaxima,
    peso = peso,
    tipo = TipoAvaliacao.fromString(tipo),
    data = data,
    criadoEm = criadoEm,
    descricao = descricao
)

fun AvaliacaoDomain.toEntity(): AvaliacaoEntity = AvaliacaoEntity(
    id = id,
    disciplinaId = disciplinaId,
    periodoId = periodoId,
    nome = nome.trim(),
    nota = nota,
    notaMaxima = notaMaxima,
    peso = peso,
    tipo = TipoAvaliacao.toString(tipo),
    data = data,
    criadoEm = criadoEm,
    descricao = descricao.textoOuNull()
)

fun AtividadeEntity.toDomain(): AtividadeDomain = AtividadeDomain(
    id = id,
    disciplinaId = disciplinaId,
    nome = nome,
    descricao = descricao,
    data = data,
    concluida = concluida,
    criadoEm = criadoEm
)

fun AtividadeDomain.toEntity(): AtividadeEntity = AtividadeEntity(
    id = id,
    disciplinaId = disciplinaId,
    nome = nome.trim(),
    descricao = descricao.textoOuNull(),
    data = data,
    concluida = concluida,
    criadoEm = criadoEm
)

// Um texto opcional sem os espaços das pontas; só espaços é o mesmo que nada
private fun String?.textoOuNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

fun FaltaEntity.toDomain(): FaltaDomain = FaltaDomain(
    id = id,
    disciplinaId = disciplinaId,
    periodoId = periodoId,
    data = data,
    qtdAulas = qtdAulas
)

fun FaltaDomain.toEntity(): FaltaEntity = FaltaEntity(
    id = id,
    disciplinaId = disciplinaId,
    periodoId = periodoId,
    data = data,
    qtdAulas = qtdAulas
)

fun RegraAvaliacaoEntity.toDomain(): RegraAvaliacaoDomain = RegraAvaliacaoDomain(
    id = id,
    anoLetivoId = anoLetivoId,
    disciplinaId = disciplinaId,
    mediaMinima = mediaMinima,
    mediaRecuperacao = mediaRecuperacao,
    frequenciaMinima = frequenciaMinima,
    tipoMedia = TipoMedia.fromString(tipoMedia),
    arredondamento = TipoArredondamento.fromString(arredondamento),
    descartarMenorNota = descartarMenorNota == 1
)

fun RegraAvaliacaoDomain.toEntity(): RegraAvaliacaoEntity = RegraAvaliacaoEntity(
    id = id,
    anoLetivoId = anoLetivoId,
    disciplinaId = disciplinaId,
    mediaMinima = mediaMinima,
    mediaRecuperacao = mediaRecuperacao,
    frequenciaMinima = frequenciaMinima,
    tipoMedia = TipoMedia.toString(tipoMedia),
    arredondamento = TipoArredondamento.toString(arredondamento),
    descartarMenorNota = if (descartarMenorNota) 1 else 0
)

fun DisciplinaComDados.toDomain(): DisciplinaDados = DisciplinaDados(
    disciplinaId = disciplina.id,
    nome = disciplina.nome,
    abreviacao = disciplina.abreviacao,
    cor = disciplina.cor,
    icone = IconeMateria.fromString(disciplina.icone),
    avaliacoes = avaliacoes.map { it.toDomain() },
    faltas = faltas.map { it.toDomain() },
    totalAulas = disciplina.totalAulas,
    ativa = disciplina.ativa == 1,
)

fun List<ContagemLancamentos>.toDomain(): Map<Long, Lancamentos> = associate {
    it.id to Lancamentos(avaliacoes = it.avaliacoes, faltas = it.faltas)
}

fun ContagemDoAluno.toDomain(): ResumoDoAluno = ResumoDoAluno(
    anosLetivos = anosLetivos,
    disciplinas = disciplinas,
    avaliacoes = avaliacoes,
    faltas = faltas,
)

fun NotificacaoEntity.toDomain(): NotificacaoDomain = NotificacaoDomain(
    id = id,
    alunoId = alunoId,
    tipo = TipoNotificacao.fromString(tipo),
    chave = chave,
    titulo = titulo,
    texto = texto,
    criadaEm = criadaEm,
    lida = lida,
    avisada = avisada,
    anoLetivoId = anoLetivoId,
    periodoId = periodoId,
    disciplinaId = disciplinaId,
    avaliacaoId = avaliacaoId
)

fun NotificacaoDomain.toEntity(): NotificacaoEntity = NotificacaoEntity(
    id = id,
    alunoId = alunoId,
    tipo = TipoNotificacao.toString(tipo),
    chave = chave,
    titulo = titulo,
    texto = texto,
    criadaEm = criadaEm,
    lida = lida,
    avisada = avisada,
    anoLetivoId = anoLetivoId,
    periodoId = periodoId,
    disciplinaId = disciplinaId,
    avaliacaoId = avaliacaoId
)
/**
 * As linhas da grade, na ordem, com a disciplina de cada dia. Um dia que não existe (gravado fora de 1
 * a 7) fica de fora, e uma pausa não tem aulas.
 */
fun List<HorarioComAulas>.toDomain(): GradeHoraria = GradeHoraria(
    sortedBy { it.horario.ordem }.map { (horario, aulas) ->
        val tipo = TipoDoHorario.fromString(horario.tipo)
        Horario(
            inicio = horario.inicio,
            fim = horario.fim,
            tipo = tipo,
            aulas = if (tipo != TipoDoHorario.AULA) emptyMap() else aulas.mapNotNull { aula ->
                diaDaSemana(aula.diaDaSemana)?.let { it to aula.disciplinaId }
            }.toMap(),
        )
    }
)

/** As linhas da grade para gravar, na ordem, cada uma com as aulas dela (o id do horário vem na gravação). */
fun GradeHoraria.toEntities(anoLetivoId: Long): List<Pair<HorarioEntity, List<AulaEntity>>> =
    horarios.mapIndexed { i, horario ->
        HorarioEntity(
            anoLetivoId = anoLetivoId,
            ordem = i,
            inicio = horario.inicio,
            fim = horario.fim,
            tipo = horario.tipo.name,
        ) to if (horario.tipo != TipoDoHorario.AULA) emptyList() else horario.aulas.map { (dia, disciplinaId) ->
            AulaEntity(horarioId = 0L, diaDaSemana = dia.value, disciplinaId = disciplinaId)
        }
    }

/** O dia da semana gravado como número, de 1 (segunda) a 7 (domingo); fora disso, null. */
private fun diaDaSemana(valor: Int): java.time.DayOfWeek? =
    if (valor in 1..7) java.time.DayOfWeek.of(valor) else null
