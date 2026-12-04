package app.jammes.boletim.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * As migrações do banco, a partir dos schemas de app/schemas (o plugin do Room põe esses arquivos nos assets do teste).
 * Cada Migration escrita à mão ganha aqui também um teste com dados: helper.createDatabase na versão de antes,
 * linhas inseridas por SQL, e conferir o que sai de helper.runMigrationsAndValidate.
 * Usa um arquivo de banco separado, então não mexe no boletim.db do app.
 */
@RunWith(AndroidJUnit4::class)
class MigracoesTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @get:Rule
    val helper = MigrationTestHelper(instrumentation, AppDatabase::class.java)

    @After fun apagarBanco() {
        context.deleteDatabase(NOME_BANCO)
    }

    // Depois de migrar, o Room confere cada tabela, coluna, índice e chave estrangeira: se o caminho
    // não chega exatamente no banco atual, ele não abre
    @Test fun de_qualquer_versao_chega_no_banco_atual() {
        val versoes = versoesExportadas()
        assertTrue(versoes.isNotEmpty())

        versoes.forEach { versao ->
            context.deleteDatabase(NOME_BANCO)
            helper.createDatabase(NOME_BANCO, versao).close()

            val db = Room.databaseBuilder(context, AppDatabase::class.java, NOME_BANCO)
                .addMigrations(*AppDatabase.MIGRACOES)
                .build()
            db.openHelper.writableDatabase // abrir é o que migra e valida
            db.close()
        }
    }

    // 1 → 2 (AutoMigration): a avaliação ganhou a descrição, vazia nas que já existiam, e nasceu a tabela
    // das atividades. As avaliações de antes continuam inteiras
    @Test fun de_1_para_2_as_avaliacoes_ficam_e_as_atividades_comecam_vazias() {
        helper.createDatabase(NOME_BANCO, 1).use { db ->
            db.execSQL("INSERT INTO materia (id, nome, abreviacao, cor, icone, fonte) VALUES (1, 'Português', 'POR', 0, 'LIVRO', 1)")
            db.execSQL("INSERT INTO aluno (id, nome, avatar, ativo, created_at) VALUES (1, 'Ana', NULL, 1, 0)")
            db.execSQL(
                "INSERT INTO ano_letivo (id, aluno_id, ano, serie, tipo_periodo, qtd_periodos, ativo) " +
                    "VALUES (1, 1, 2026, '7º Ano', 'BIMESTRE', 1, 1)"
            )
            db.execSQL("INSERT INTO periodo (id, ano_letivo_id, periodo, data_inicio, data_fim) VALUES (1, 1, 1, 20260202, 20260430)")
            db.execSQL(
                "INSERT INTO disciplina (id, materia_id, ano_letivo_id, nome, abreviacao, cor, icone, total_aulas, " +
                    "professor, periodo_inicio, periodo_fim, ativa, ordem) " +
                    "VALUES (1, 1, 1, 'Português', 'POR', 0, 'LIVRO', NULL, NULL, NULL, NULL, 1, 0)"
            )
            db.execSQL(
                "INSERT INTO avaliacao (id, disciplina_id, periodo_id, nome, nota, nota_maxima, peso, tipo, data, created_at) " +
                    "VALUES (7, 1, 1, 'Prova 1', 8.5, 10, 2, 'NORMAL', 20260310, 0)"
            )
        }

        val db = helper.runMigrationsAndValidate(NOME_BANCO, 2, true)

        db.query("SELECT nome, nota, peso, data, descricao FROM avaliacao WHERE id = 7").use { linha ->
            assertTrue(linha.moveToFirst())
            assertEquals("Prova 1", linha.getString(0))
            assertEquals(8.5, linha.getDouble(1), 0.0)
            assertEquals(2.0, linha.getDouble(2), 0.0)
            assertEquals(20260310, linha.getInt(3))
            assertTrue(linha.isNull(4))
        }
        db.query("SELECT COUNT(*) FROM atividade").use { linha ->
            assertTrue(linha.moveToFirst())
            assertEquals(0, linha.getInt(0))
        }
        // A tabela nova aceita a atividade de uma disciplina que já existia
        db.execSQL(
            "INSERT INTO atividade (disciplina_id, nome, descricao, data, concluida, created_at) " +
                "VALUES (1, 'Ler o capítulo 5', NULL, 20260312, 0, 0)"
        )
        db.close()
    }

    private fun versoesExportadas() = instrumentation.context.assets
        .list(AppDatabase::class.java.name).orEmpty()
        .map { arquivo -> arquivo.removeSuffix(".json").toInt() }
        .sorted()

    companion object {
        private const val NOME_BANCO = "migracoes-test.db"
    }
}
