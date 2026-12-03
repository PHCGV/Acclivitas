package br.com.pausa

import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudyRules
import br.com.pausa.data.CascadeCorrection
import br.com.pausa.data.StudyCodec
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CascadeDeviceTest {
    @Test fun captureOfflineCorrections() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File(context.filesDir, "llm-device-input.json")
        val model = File(context.filesDir, "cascade-device-package.zip")
        val correction = CascadeCorrection(context)
        assumeTrue(input.isFile && (correction.hasBundledModel || model.isFile))
        val batch = JSONObject(input.readText())
        if (!correction.hasBundledModel) correction.import(Uri.fromFile(model))
        val manifest = context.assets.open("cascade/manifest.json").bufferedReader().use { JSONObject(it.readText()) }
        val rows = JSONArray()
        val cases = batch.getJSONArray("cases")
        for (index in 0 until cases.length()) {
            val case = cases.getJSONObject(index)
            val item = StudyItem("course:device:" + case.getString("id"), ExerciseKind.TEXT, "Avaliação",
                case.getString("reference"), StudyCodec.strings(case.getJSONArray("accepted")),
                explanation = "", objective = case.getString("objective"), language = case.getString("language"))
            val answer = case.getString("answer")
            val start = SystemClock.elapsedRealtime()
            val direct = StudyRules.correct(item, StudyAnswer.Text(answer))
            val decision = if (direct) null else correction.evaluate(item, answer, diagnostic = true)
            val elapsed = (SystemClock.elapsedRealtime() - start) / 1000.0
            rows.put(JSONObject().put("case_id", case.getString("id")).put("version", case.getInt("version"))
                .put("elapsed_s", elapsed).put("pss_kib", Debug.getPss()).put("rules_accepted", direct)
                .put("status", if (direct || decision != null) "ok" else "unavailable")
                .put("raw", decision?.let { JSONObject().put("parecer", it.verdict)
                    .put("explicacao_pt", it.explanation).toString() }))
        }
        File(context.filesDir, "llm-device-output.json").writeText(JSONObject()
            .put("snapshot_sha256", batch.getString("snapshot_sha256"))
            .put("sha256", manifest.getString("sha256"))
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
            .put("rows", rows).toString())
        Unit
    }
}
