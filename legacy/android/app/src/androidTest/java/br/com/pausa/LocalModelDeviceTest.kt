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
import br.com.pausa.data.LocalCorrection
import br.com.pausa.data.StudyCodec
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Feed an input-only capture file through run-as on a debug build. */
@RunWith(AndroidJUnit4::class)
class LocalModelDeviceTest {
    @Test fun captureOfflineCorrections() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File(context.filesDir, "llm-device-input.json")
        assumeTrue(input.isFile)
        val batch = JSONObject(input.readText())
        val model = File(context.filesDir, "llm-device-model.litertlm")
        val sha = MessageDigest.getInstance("SHA-256")
        model.inputStream().use { stream ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                sha.update(buffer, 0, count)
            }
        }
        val correction = LocalCorrection(context)
        correction.import(Uri.fromFile(model))
        val rows = JSONArray()
        val cases = batch.getJSONArray("cases")
        for (index in 0 until cases.length()) {
            val case = cases.getJSONObject(index)
            val payload = JSONObject()
            listOf("objective", "reference", "accepted", "answer", "language", "locale", "register").forEach { key ->
                if (case.has(key)) payload.put(key, case.get(key))
            }
            val item = StudyItem("course:device:" + case.getString("id"), ExerciseKind.TEXT, "Avaliação",
                case.getString("reference"), StudyCodec.strings(case.getJSONArray("accepted")),
                explanation = "", language = case.getString("language"))
            val started = SystemClock.elapsedRealtime()
            val result = correction.evaluatePayload(payload)
            val elapsed = (SystemClock.elapsedRealtime() - started) / 1000.0
            rows.put(JSONObject().put("case_id", case.getString("id")).put("version", case.getInt("version"))
                .put("elapsed_s", elapsed).put("pss_kib", Debug.getPss())
                .put("rules_accepted", StudyRules.correct(item, StudyAnswer.Text(case.getString("answer"))))
                .put("status", if (result == null) "unavailable" else "ok")
                .put("raw", result?.let { JSONObject().put("parecer", it.verdict)
                    .put("explicacao_pt", it.explanation).toString() }))
        }
        File(context.filesDir, "llm-device-output.json").writeText(JSONObject()
            .put("snapshot_sha256", batch.getString("snapshot_sha256"))
            .put("sha256", sha.digest().joinToString("") { "%02x".format(it) })
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
            .put("rows", rows).toString())
    }
}
