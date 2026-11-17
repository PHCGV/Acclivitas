package br.com.pausa.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.pausa.R
import br.com.pausa.core.MainLanguage
import java.util.Date
import java.util.Locale
import java.text.DateFormat
import br.com.pausa.data.CourseLesson
import br.com.pausa.core.StudyCourse

private val LocalLanguageSelection = compositionLocalOf<String?> { null }
private val LocalSelectLanguage = compositionLocalOf<((String?) -> Unit)?> { null }
private val LocalAppResources = compositionLocalOf<Resources?> { null }
internal val LocalMainLanguage = compositionLocalOf { MainLanguage.PORTUGUESE }

@Composable
internal fun LanguageContent(
    language: MainLanguage,
    selection: String?,
    onSelect: (String?) -> Unit,
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalMainLanguage provides language,
        LocalAppResources provides localizedResources(language),
        LocalLanguageSelection provides selection,
        LocalSelectLanguage provides onSelect,
        content = content,
    )
}

@Composable
private fun localizedResources(language: MainLanguage): Resources {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, language) {
        val localized = Configuration(configuration).apply { setLocale(Locale.forLanguageTag(language.tag)) }
        context.createConfigurationContext(localized).resources
    }
}

@Composable
internal fun appResources(): Resources =
    LocalAppResources.current ?: localizedResources(LocalMainLanguage.current)

@Composable
internal fun appString(id: Int, vararg arguments: Any): String {
    val resources = appResources()
    return if (arguments.isEmpty()) resources.getString(id) else resources.getString(id, *arguments)
}

@Composable
internal fun studyDate(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.forLanguageTag(LocalMainLanguage.current.tag))
        .format(Date(timestamp))

@Composable
internal fun lessonTitle(lesson: CourseLesson): String =
    if (lesson.checkpoint) lesson.title else appString(R.string.lesson_number, lesson.position + 1)

@Composable
internal fun studyCourseName(id: String): String = appString(
    if (id == StudyCourse.ENGLISH_LEGACY.id) R.string.legacy_course_name else R.string.skills_course_name
)

@Composable
internal fun MainLanguagePicker(enabled: Boolean) {
    val select = LocalSelectLanguage.current ?: return
    val selection = LocalLanguageSelection.current
    Text(appString(R.string.main_language), style = MaterialTheme.typography.titleLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(null to R.string.follow_system, "pt-BR" to R.string.portuguese_option, "en" to R.string.english_option)
            .forEach { (tag, label) ->
                FilterChip(
                    selected = selection == tag, onClick = { select(tag) },
                    enabled = enabled, label = { Text(appString(label)) },
                )
            }
    }
}

@Composable
internal fun studyLanguageName(code: String): String = appString(when (code) {
    "pt" -> R.string.language_portuguese
    "es" -> R.string.language_spanish
    else -> R.string.language_english
})


// Existing attempts, diagnostics, and importer messages use literal Portuguese text.
private val noticeResources = mapOf(
    "Não foi possível concluir esta ação." to R.string.notice_action_failed,
    "Não foi possível salvar. Tente novamente antes de sair desta tela." to R.string.notice_save_failed,
    "Não foi possível atualizar os dados locais." to R.string.notice_refresh_failed,
    "Não foi possível listar os aplicativos. Volte e tente novamente." to R.string.notice_apps_failed,
    "Personalização salva neste aparelho." to R.string.notice_identity_saved,
    "Preferências salvas neste aparelho." to R.string.notice_preferences_saved,
    "Autoavaliação salva. Esta produção não concede bônus." to R.string.notice_assessment_saved,
    "Rascunho salvo neste aparelho." to R.string.notice_draft_saved,
    "Baralho importado. Você pode estudar sem conexão." to R.string.notice_deck_received,
    "A importação não foi concluída. Reabra o arquivo para tentar novamente." to R.string.notice_deck_import_failed,
    "Não foi possível preparar o baralho." to R.string.notice_deck_prepare_failed,
    "Preparando baralho" to R.string.notice_deck_preparing,
    "Confira o baralho" to R.string.notice_deck_preview,
    "Baralho importado" to R.string.notice_deck_imported,
    "Baixando baralho" to R.string.notice_deck_download,
    "Baralho indisponível." to R.string.notice_deck_unavailable,
    "Curso indisponível." to R.string.notice_course_unavailable,
    "Lição indisponível." to R.string.notice_lesson_unavailable,
    "Atividade indisponível." to R.string.notice_application_unavailable,
    "Conclua o checkpoint desta unidade." to R.string.notice_application_locked,
    "Conclua a lição anterior para avançar." to R.string.notice_lesson_locked,
    "Você escolheu só estudar, sem acrescentar tempo ao saldo." to R.string.notice_bonus_study_only,
    "O teto compartilhado de seis bônus já foi atingido." to R.string.notice_bonus_limit_reached,
    "O teto compartilhado de seis bônus foi atingido." to R.string.notice_bonus_limit_already_used,
    "Esta sessão foi iniciada sem elegibilidade para bônus." to R.string.notice_bonus_not_eligible_at_start,
    "Este baralho tem menos de cinco atividades utilizáveis." to R.string.notice_bonus_too_few_cards,
    "São necessários pelo menos quatro resultados positivos em cinco." to R.string.notice_bonus_four_correct,
    "São necessários pelo menos quatro acertos em cinco." to R.string.notice_bonus_four_correct_legacy,
    "Esta sessão não tem elegibilidade para bônus." to R.string.notice_bonus_not_eligible,
    "Esta lição não está mais disponível." to R.string.notice_return_no_lesson,
    "O retorno desta lição já foi tratado." to R.string.notice_return_handled,
    "Conclua a lição e revise a última resposta." to R.string.notice_return_review,
    "Esta lição expirou. Inicie outra." to R.string.notice_return_expired,
    "Acerte pelo menos 4 questões em uma nova lição para liberar tempo." to R.string.notice_return_four_correct,
    "Esta lição não liberou tempo: prática livre ou limite de bônus atingido." to R.string.notice_return_no_bonus,
    "Controle pausado. Retome o controle no Acclivitas antes de acessar a rede social." to R.string.notice_return_paused,
    "O aplicativo de origem não está mais selecionado." to R.string.notice_return_unselected,
    "O horário de foco continua ativo. Seu bônus foi preservado." to R.string.notice_return_focus,
    "O saldo disponível já foi utilizado. Faça outra lição." to R.string.notice_return_exhausted,
    "Horário de foco diário atualizado." to R.string.notice_focus_updated,
    "Horário de foco desativado." to R.string.notice_focus_disabled,
    "Novo dia: cota renovada, sem acumular bônus." to R.string.notice_quota_renewed,
    "Explicação do acesso aceita pelo usuário." to R.string.notice_access_disclosure_accepted,
    "Perfil selecionado; toque em iniciar para retomar o controle." to R.string.notice_time_mode_selected,
    "Controle iniciado." to R.string.notice_limits_started,
    "Controle pausado." to R.string.notice_limits_paused,
    "Saldo esgotado: acesso restrito até uma lição aprovada." to R.string.notice_quota_exhausted,
    "Lição para liberar tempo iniciada." to R.string.notice_bonus_lesson_started,
    "Prática de inglês iniciada, sem bônus." to R.string.notice_free_english_practice_started,
    "Retorno autorizado ao aplicativo de origem." to R.string.notice_return_allowed,
    "Demonstração reiniciada com 60 segundos. Controle pausado." to R.string.notice_demo_reset,
    "Não foi possível confirmar a conexão segura com o AnkiWeb. Tente novamente mais tarde." to R.string.notice_anki_ssl_failed,
    "Não foi possível carregar o AnkiWeb. Verifique a conexão ou use o navegador." to R.string.notice_anki_connection_failed,
)

@Composable
internal fun appNotice(message: String): String =
    noticeResources[message]?.let { appString(it) } ?: message
