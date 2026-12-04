package app.jammes.boletim.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** As peças das folhas de formulário que têm conta: o resumo da descrição e os dias do calendário. */
class FolhaDeFormularioTest {

    @Test fun `a descricao curta aparece inteira na linha fechada`() {
        assertEquals("Capítulos 3 e 4", resumoDaDescricao("  Capítulos 3 e 4 "))
    }

    @Test fun `sem nada escrito a linha nao tem resumo`() {
        assertNull(resumoDaDescricao(""))
        assertNull(resumoDaDescricao("   \n  "))
    }

    @Test fun `a descricao longa e cortada com reticencias`() {
        val longa = "Frações, números decimais, porcentagem e as questões da lista do capítulo nove"

        val resumo = resumoDaDescricao(longa)!!

        assertEquals(longa.take(60).trimEnd() + "…", resumo)
    }

    @Test fun `de varias linhas, a linha fechada mostra a primeira e as reticencias`() {
        assertEquals("Frações…", resumoDaDescricao("Frações\nDecimais"))
    }

    @Test fun `sem intervalo, o calendario deixa escolher qualquer dia`() {
        assertEquals(DiasDoCalendario(null, null), DiasDoCalendario.de(null))
        assertEquals(
            DiasDoCalendario(LocalDate.of(2026, 2, 4), LocalDate.of(2026, 12, 18)),
            DiasDoCalendario.de(LocalDate.of(2026, 2, 4)..LocalDate.of(2026, 12, 18)),
        )
    }
}
