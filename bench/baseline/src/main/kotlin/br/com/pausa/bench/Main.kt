package br.com.pausa.bench

import br.com.pausa.core.*
import java.util.Base64

// Tab-separated base64 fields keep this bridge independent of a second JSON implementation.
fun main() {
    fun decode(value: String) = String(Base64.getDecoder().decode(value), Charsets.UTF_8)
    println("READY")
    System.out.flush()
    System.`in`.bufferedReader().lineSequence().forEach { line ->
        try {
            val fields = line.split('\t')
            require(fields.size in 5..6)
            val accepted = fields[4].split(',').map(::decode)
            val item = StudyItem(decode(fields[0]), ExerciseKind.TEXT, "Bancada", decode(fields[1]),
                accepted, explanation = "Comparação explícita do core", language = fields.getOrNull(5)?.let(::decode))
            require(decode(fields[3]) == "TEXT")
            println(StudyRules.correct(item, StudyAnswer.Text(decode(fields[2]))))
        } catch (_: Exception) {
            println("ERROR")
        }
        System.out.flush()
    }
}
