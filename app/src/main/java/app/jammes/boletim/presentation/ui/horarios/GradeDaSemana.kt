package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.BlocoDeAulas
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.Etapa
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.Horario
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.blocosDoDia
import app.jammes.boletim.domain.model.nomeDaPausa
import app.jammes.boletim.domain.model.numeros
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** O que uma aula tem na agenda naquele dia: a bolinha cheia é avaliação; a vazada, atividade. */
internal enum class MarcaDaAula { AVALIACAO, ATIVIDADE }

/**
 * A grade da semana: os horários na coluna da esquerda, uma coluna por dia e as pausas atravessando a
 * grade inteira. Na visão da semana, as aulas seguidas da mesma matéria viram um bloco só (a aula
 * dupla), hoje fica destacado, a aula do momento ganha um anel e as de hoje que já passaram ficam
 * apagadas; com [foco] (a aba de uma matéria), só ela fica na cor. Tocar num dia ou numa aula chama
 * [onDia].
 *
 * Com [edicao], cada aula é uma casa (a dupla vira duas), a vaga mostra o "+" e tocar numa casa chama
 * [onCasa]; tocar no horário de uma linha ou numa pausa chama [onHorario], para mudar a hora. As aulas da
 * matéria do [pincel] ganham a borda do card do pincel, para ver onde ela já está.
 */
@Composable
internal fun GradeDaSemana(
    grade: GradeHoraria,
    dias: List<DayOfWeek>,
    disciplinas: Map<Long, DisciplinaDomain>,
    siglas: Map<Long, String>,
    etapa: Etapa?,
    modifier: Modifier = Modifier,
    datas: Map<DayOfWeek, LocalDate> = emptyMap(), // sem datas, só o dia da semana no alto
    hoje: LocalDate? = null,
    agora: LocalTime? = null,
    foco: Long? = null,
    marcas: Map<Pair<DayOfWeek, Long>, MarcaDaAula> = emptyMap(), // (dia, disciplina) → marca
    edicao: Boolean = false,
    pincel: Long? = null, // só na edição; null é o de deixar vaga, que não destaca nada
    onDia: ((DayOfWeek) -> Unit)? = null,
    onCasa: ((linha: Int, dia: DayOfWeek) -> Unit)? = null,
    onHorario: ((linha: Int) -> Unit)? = null,
) {
    val numeros = remember(grade) { grade.numeros() }
    val alturaDoTopo = if (datas.isEmpty()) TOPO_SEM_DATA else TOPO_COM_DATA
    // Onde começa cada linha, de cima para baixo: as pausas são desenhadas por cima de tudo, nessa altura
    val topos = remember(grade, alturaDoTopo) {
        grade.horarios.runningFold(alturaDoTopo + VAO) { topo, horario -> topo + alturaDa(horario) + VAO }
    }

    Box(modifier.fillMaxWidth().padding(start = Espacos.xs, end = Espacos.s, top = Espacos.s, bottom = Espacos.s)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(VAO)) {
            ColunaDasHoras(grade, numeros, alturaDoTopo, onHorario)
            dias.forEach { dia ->
                key(dia) {
                    val data = datas[dia]
                    ColunaDoDia(
                        grade = grade,
                        numeros = numeros,
                        dia = dia,
                        data = data,
                        ehHoje = data != null && data == hoje,
                        // Em outro dia, nada passou nem está acontecendo: só hoje tem a hora de agora
                        agora = agora?.takeIf { data != null && data == hoje },
                        disciplinas = disciplinas,
                        siglas = siglas,
                        foco = foco,
                        marcas = marcas,
                        edicao = edicao,
                        pincel = pincel,
                        alturaDoTopo = alturaDoTopo,
                        onDia = onDia?.let { { it(dia) } },
                        onCasa = onCasa,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        grade.horarios.forEachIndexed { i, horario ->
            if (horario.tipo != TipoDoHorario.AULA) {
                RotuloDaPausa(
                    horario = horario,
                    etapa = etapa,
                    onClick = onHorario?.let { { it(i) } },
                    modifier = Modifier.offset(y = topos[i]).height(ALTURA_DA_PAUSA).fillMaxWidth(),
                )
            }
        }
    }
}

/** O número e a hora de cada aula, na coluna da esquerda. Na edição, tocar muda o horário. */
@Composable
private fun ColunaDasHoras(
    grade: GradeHoraria,
    numeros: List<Int?>,
    alturaDoTopo: Dp,
    onHorario: ((Int) -> Unit)?,
) {
    Column(Modifier.width(LARGURA_DAS_HORAS), verticalArrangement = Arrangement.spacedBy(VAO)) {
        Spacer(Modifier.height(alturaDoTopo))
        grade.horarios.forEachIndexed { i, horario ->
            val numero = numeros[i]
            if (numero == null) {
                Spacer(Modifier.height(ALTURA_DA_PAUSA))
            } else {
                Column(
                    modifier = Modifier
                        .height(ALTURA_DA_AULA)
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .then(
                            if (onHorario != null) {
                                Modifier.clickable(onClickLabel = "Mudar o horário da ${numero}ª aula") { onHorario(i) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(end = 2.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("${numero}ª", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = hora(horario.inicio),
                        style = MaterialTheme.typography.labelSmall,
                        // Na edição, a hora é um botão: fica na cor dos toques
                        color = if (onHorario != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Um dia: o nome (e a data) no alto e as aulas embaixo, na altura de cada linha. */
@Composable
private fun ColunaDoDia(
    grade: GradeHoraria,
    numeros: List<Int?>,
    dia: DayOfWeek,
    data: LocalDate?,
    ehHoje: Boolean,
    agora: LocalTime?,
    disciplinas: Map<Long, DisciplinaDomain>,
    siglas: Map<Long, String>,
    foco: Long?,
    marcas: Map<Pair<DayOfWeek, Long>, MarcaDaAula>,
    edicao: Boolean,
    pincel: Long?,
    alturaDoTopo: Dp,
    onDia: (() -> Unit)?,
    onCasa: ((Int, DayOfWeek) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cores = MaterialTheme.colorScheme
    val blocos = remember(grade, dia, edicao) {
        // Na edição, cada aula é uma casa: a dupla vira duas, para dar para pintar uma só
        if (edicao) emptyMap() else grade.blocosDoDia(dia).associateBy { it.linhas.first }
    }
    // A primeira aula de cada matéria no dia leva a marca da agenda
    val primeiraDeCada = remember(blocos) { blocos.values.groupBy { it.disciplinaId }.mapValues { (_, b) -> b.first().linhas.first } }

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .then(if (ehHoje) Modifier.background(cores.primary.copy(alpha = 0.09f)) else Modifier),
        verticalArrangement = Arrangement.spacedBy(VAO),
    ) {
        CabecalhoDoDia(dia, data, ehHoje, alturaDoTopo, onDia)
        var i = 0
        while (i < grade.horarios.size) {
            val linha = i
            val horario = grade.horarios[linha]
            val bloco = blocos[linha]
            key(linha) {
                when {
                    horario.tipo != TipoDoHorario.AULA -> Spacer(Modifier.height(ALTURA_DA_PAUSA))
                    bloco != null -> {
                        val disciplina = disciplinas[bloco.disciplinaId]
                        CasaDaAula(
                            disciplina = disciplina,
                            sigla = siglas[bloco.disciplinaId],
                            quantas = bloco.quantas,
                            aparencia = aparencia(bloco.disciplinaId, foco),
                            passou = agora != null && bloco.fim <= agora,
                            emAndamento = agora != null && agora >= bloco.inicio && agora < bloco.fim,
                            marca = marcas[dia to bloco.disciplinaId]?.takeIf { primeiraDeCada[bloco.disciplinaId] == linha },
                            edicao = false,
                            doPincel = false,
                            altura = ALTURA_DA_AULA * bloco.quantas + VAO * (bloco.quantas - 1),
                            descricao = descricaoDaAula(dia, data, bloco, disciplina),
                            onClick = onDia,
                        )
                    }
                    else -> {
                        val disciplinaId = horario.aulas[dia].takeIf { edicao }
                        val disciplina = disciplinaId?.let { disciplinas[it] }
                        CasaDaAula(
                            disciplina = disciplina,
                            sigla = disciplinaId?.let { siglas[it] },
                            quantas = 1,
                            aparencia = Aparencia.NORMAL,
                            passou = false,
                            emAndamento = false,
                            marca = null,
                            edicao = edicao,
                            doPincel = disciplinaId != null && disciplinaId == pincel,
                            altura = ALTURA_DA_AULA,
                            descricao = descricaoDaCasa(dia, numeros[linha] ?: 0, disciplina),
                            onClick = onCasa?.let { { it(linha, dia) } },
                        )
                    }
                }
            }
            i = bloco?.linhas?.last?.plus(1) ?: (linha + 1)
        }
    }
}

/** Como a aula aparece: na cor da matéria, só ela na cor (a da aba aberta) ou apagada (as outras). */
private enum class Aparencia { NORMAL, FOCO, FORA }

private fun aparencia(disciplinaId: Long, foco: Long?): Aparencia = when (foco) {
    null -> Aparencia.NORMAL
    disciplinaId -> Aparencia.FOCO
    else -> Aparencia.FORA
}

/** O dia no alto da coluna: o nome curto e, na visão da semana, o número; hoje, cheio de azul. */
@Composable
private fun CabecalhoDoDia(dia: DayOfWeek, data: LocalDate?, ehHoje: Boolean, altura: Dp, onClick: (() -> Unit)?) {
    val cores = MaterialTheme.colorScheme
    val cor = if (ehHoje) cores.onPrimary else cores.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(altura)
            .clip(MaterialTheme.shapes.small)
            .then(if (ehHoje) Modifier.background(cores.primary) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Abrir o dia", onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(
                    nomeDoDia(dia) + (data?.let { ", ${it.dayOfMonth}" } ?: ""),
                    "hoje".takeIf { ehHoje },
                ).joinToString(", ")
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = diaCurto(dia).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = cor,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (data != null) {
            Text(
                text = data.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (ehHoje) cores.onPrimary else cores.onSurface,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/**
 * Uma casa da grade: o ícone e a sigla da matéria, na cor dela. A aula dupla diz "2 aulas" embaixo.
 * Vaga, fica vazia na visão e tracejada, com o "+", na edição. Na edição, a aula da matéria do pincel
 * ([doPincel]) ganha a borda do card do pincel.
 */
@Composable
private fun CasaDaAula(
    disciplina: DisciplinaDomain?,
    sigla: String?,
    quantas: Int,
    aparencia: Aparencia,
    passou: Boolean,
    emAndamento: Boolean,
    marca: MarcaDaAula?,
    edicao: Boolean,
    doPincel: Boolean,
    altura: Dp,
    descricao: String,
    onClick: (() -> Unit)?,
) {
    val cores = MaterialTheme.colorScheme
    val forma = MaterialTheme.shapes.small
    val cor = disciplina?.let { CoresDisciplina.de(it.cor) }
    // Pintar na edição troca a cor devagar, em vez de piscar
    val fundo by animateColorAsState(
        targetValue = when {
            cor == null -> Color.Transparent
            aparencia == Aparencia.FOCO -> cor
            aparencia == Aparencia.FORA -> cores.surfaceContainerHigh
            else -> cor.copy(alpha = 0.16f).compositeOver(cores.surfaceContainerLowest)
        },
        label = "fundoDaAula",
    )
    // A borda também chega devagar, ao trocar de pincel ou pintar a casa
    val borda by animateColorAsState(
        targetValue = if (doPincel && cor != null) corDaBordaDoPincel(cor) else Color.Transparent,
        label = "bordaDaAula",
    )
    val conteudo = when {
        cor == null -> cores.onSurfaceVariant
        aparencia == Aparencia.FOCO -> conteudoSobre(cor)
        aparencia == Aparencia.FORA -> cores.onSurfaceVariant.copy(alpha = 0.7f)
        else -> cores.onSurface
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(altura)
            .then(if (passou) Modifier.alpha(0.5f) else Modifier)
            .clip(forma)
            .background(fundo)
            .then(if (emAndamento) Modifier.border(2.dp, cores.primary, forma) else Modifier)
            .then(if (edicao) Modifier.border(LARGURA_DA_BORDA_DO_PINCEL, borda, forma) else Modifier)
            .then(if (edicao && disciplina == null) Modifier.tracejado(cores.outlineVariant, forma) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        if (disciplina != null && cor != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (aparencia != Aparencia.FORA) {
                    Icon(
                        imageVector = IconesDisciplina.de(disciplina.icone),
                        contentDescription = null,
                        tint = if (aparencia == Aparencia.FOCO) conteudo else cor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = sigla ?: disciplina.nome.take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = conteudo,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                if (quantas > 1 && aparencia != Aparencia.FORA) {
                    Text(
                        text = contagemDeAulas(quantas),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (aparencia == Aparencia.FOCO) conteudo else cores.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        } else if (edicao) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = cores.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        if (marca != null) {
            Marca(marca, Modifier.align(Alignment.TopEnd).padding(5.dp))
        }
    }
}

/** A bolinha da agenda no canto da aula, com um contorno da cor do card para não sumir na cor da matéria. */
@Composable
private fun Marca(marca: MarcaDaAula, modifier: Modifier = Modifier) {
    val cores = MaterialTheme.colorScheme
    val base = modifier
        .size(TAMANHO_DA_MARCA)
        .border(2.dp, cores.surfaceContainerLowest, CircleShape)
        .padding(1.dp)
        .clip(CircleShape)
    when (marca) {
        MarcaDaAula.AVALIACAO -> Box(base.background(cores.onSurface))
        MarcaDaAula.ATIVIDADE -> Box(base.background(cores.surfaceContainerLowest).border(1.5.dp, cores.onSurface, CircleShape))
    }
}

/** A pausa atravessando a grade: o nome e o horário entre dois tracejados. Na edição, tocar muda o horário. */
@Composable
private fun RotuloDaPausa(horario: Horario, etapa: Etapa?, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    val tracejado = MaterialTheme.colorScheme.outlineVariant
    val nome = horario.tipo.nomeDaPausa(etapa).orEmpty()
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Mudar o horário do ${nome.lowercase()}", onClick = onClick) else Modifier)
            .padding(horizontal = Espacos.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacos.s),
    ) {
        LinhaTracejada(tracejado, Modifier.weight(1f))
        Text(
            text = "$nome · ${intervaloDeHoras(horario.inicio, horario.fim)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else cor,
            maxLines = 1,
        )
        LinhaTracejada(tracejado, Modifier.weight(1f))
    }
}

@Composable
private fun LinhaTracejada(cor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.height(1.dp)) {
        drawLine(
            color = cor,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
        )
    }
}

/** O contorno tracejado da casa vaga, na edição. */
private fun Modifier.tracejado(cor: Color, forma: Shape): Modifier = drawBehind {
    val caminho = Path().apply { addOutline(forma.createOutline(size, layoutDirection, this@drawBehind)) }
    drawPath(
        path = caminho,
        color = cor,
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
}

// Texto escuro ou branco, o que tiver mais contraste com a cor cheia, como nas abas
private fun conteudoSobre(cor: Color): Color = if (cor.luminance() > 0.179f) Color(0xFF191C21) else Color.White

/** A borda do pincel, na cor da matéria: a do card em cima da grade e a das aulas dela, na edição. */
internal fun corDaBordaDoPincel(cor: Color): Color = cor.copy(alpha = 0.35f)

internal val LARGURA_DA_BORDA_DO_PINCEL = 1.dp

/** "Segunda, 1ª e 2ª aulas, Matemática": o que o leitor de tela diz de uma aula na grade. */
private fun descricaoDaAula(dia: DayOfWeek, data: LocalDate?, bloco: BlocoDeAulas, disciplina: DisciplinaDomain?): String =
    listOfNotNull(
        nomeDoDia(dia) + (data?.let { " ${it.dayOfMonth}" } ?: ""),
        numerosDasAulas(bloco.numeros),
        disciplina?.nome,
    ).joinToString(", ")

/** "Terça, 2ª aula, vaga": a casa na edição. */
private fun descricaoDaCasa(dia: DayOfWeek, numero: Int, disciplina: DisciplinaDomain?): String =
    "${nomeDoDia(dia)}, ${numero}ª aula, ${disciplina?.nome ?: "vaga"}"

/** A altura de uma linha da grade: a aula, ou a faixa mais baixa da pausa. */
private fun alturaDa(horario: Horario): Dp = if (horario.tipo == TipoDoHorario.AULA) ALTURA_DA_AULA else ALTURA_DA_PAUSA

private val ALTURA_DA_AULA = 52.dp
private val ALTURA_DA_PAUSA = 24.dp
private val TOPO_COM_DATA = 48.dp
private val TOPO_SEM_DATA = 32.dp
private val LARGURA_DAS_HORAS = 42.dp
private val VAO = 4.dp
private val TAMANHO_DA_MARCA = 9.dp
