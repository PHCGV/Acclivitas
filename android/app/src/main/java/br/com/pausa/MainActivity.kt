package br.com.pausa

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.pausa.monitor.MonitorRuntime
import br.com.pausa.ui.PausaApp
import br.com.pausa.ui.PausaViewModel
import kotlinx.coroutines.flow.MutableStateFlow

open class MainActivity : ComponentActivity() {
    private val restrictionRequests = MutableStateFlow<RestrictionRequest?>(null)
    private val quizRequests = MutableStateFlow(0)
    private lateinit var model: PausaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = viewModelFactory { initializer { PausaViewModel(application) } }
        model = ViewModelProvider(this, factory)[PausaViewModel::class.java]
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_QUIZ, false)) quizRequests.value++
        readRestriction(intent)
        setContent { PausaApp(model, quizRequests, restrictionRequests) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readRestriction(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_QUIZ, false)) quizRequests.value++
    }

    override fun onResume() {
        super.onResume()
        if (::model.isInitialized) model.refresh()
        if (this is RestrictionActivity) MonitorRuntime.acknowledgedRestriction = restrictionRequests.value?.id
    }

    private fun readRestriction(intent: Intent) {
        // Only the non-exported activity accepts a navigation origin.
        if (this !is RestrictionActivity) return
        val origin = intent.getStringExtra(RestrictionActivity.EXTRA_ORIGIN) ?: return
        val id = intent.getStringExtra(RestrictionActivity.EXTRA_REQUEST) ?: return
        restrictionRequests.value = RestrictionRequest(id, origin)
    }

    companion object { const val EXTRA_OPEN_QUIZ = "br.com.pausa.OPEN_QUIZ" }
}

data class RestrictionRequest(val id: String, val origin: String)

class RestrictionActivity : MainActivity() {
    companion object {
        const val EXTRA_ORIGIN = "br.com.pausa.ORIGIN"
        const val EXTRA_REQUEST = "br.com.pausa.RESTRICTION_REQUEST"
    }
}
