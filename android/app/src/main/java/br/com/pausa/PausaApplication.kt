package br.com.pausa

import android.app.Application
import androidx.room.Room
import br.com.pausa.data.MIGRATION_6_7
import br.com.pausa.data.MIGRATION_5_6
import br.com.pausa.data.MIGRATION_4_5
import br.com.pausa.data.MIGRATION_3_4
import br.com.pausa.data.MIGRATION_2_3
import br.com.pausa.data.MIGRATION_1_2
import br.com.pausa.data.PausaDatabase
import br.com.pausa.core.MainLanguage
import br.com.pausa.data.CourseBank
import br.com.pausa.data.QuestionBank
import br.com.pausa.data.StudyRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

class PausaApplication : Application() {
    lateinit var graph: AppGraph
        private set
    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}

class AppGraph(application: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val startupError = MutableStateFlow<String?>(null)
    val database = Room.databaseBuilder(application, PausaDatabase::class.java, "pausa.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build()
    internal val languagePreferences = AppLanguagePreferences(application)
    val bank = QuestionBank.load(application)
    val course = CourseBank.load(application, bank)
    val cascadeCorrection = br.com.pausa.data.CascadeCorrection(application)
    val repository = StudyRepository(database, bank, course = course, semanticCorrection = cascadeCorrection,
        initialMainLanguage = MainLanguage.resolve(languagePreferences.selection.value, application.resources.configuration.locales[0].toLanguageTag()))

    init {
        scope.launch(Dispatchers.IO) {
            try {
                // A process restart invalidates temporary downloads/imports, never published media.
                application.cacheDir.listFiles()?.filter {it.name.startsWith("anki-stage-") || it.name.startsWith("anki-download-")}?.forEach {it.deleteRecursively()}
                repository.initialize()
            }
            catch (error: Exception) {
                if (error is CancellationException) throw error
                startupError.value = "Não foi possível abrir os dados locais. Feche e abra o Acclivitas para tentar novamente."
            }
        }
    }
}
