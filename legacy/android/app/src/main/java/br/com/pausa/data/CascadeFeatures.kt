package br.com.pausa.data

import br.com.pausa.core.StudyItem
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

internal object CascadeFeatures {
    private val word = Regex("[\\p{L}\\p{N}_]+")
    private val numbers = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty thirty forty fifty sixty seventy eighty ninety hundred thousand".split(" ").toSet()
    private val pronouns = "i you he she it we they me him her us them my your his its our their".split(" ").toSet()
    private val times = "yesterday today tomorrow ago last next now will would was were did had".split(" ").toSet()
    private val negatives = "no not never none nobody nothing neither without cannot".split(" ").toSet()
    private val negativeContraction = Regex("[\\p{L}\\p{N}_]+n't\\b")

    fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
        .uppercase(Locale.ROOT).lowercase(Locale.ROOT).replace('’', '\'')
        .trim().replace(Regex("\\s+", RegexOption.IGNORE_CASE), " ")

    private fun tokens(value: String) = word.findAll(value).map { it.value }.toSet()

    private data class Span(val a: Int, val b: Int, val size: Int)
    private data class Region(val a: Int, val aEnd: Int, val b: Int, val bEnd: Int)

    // SequenceMatcher with autojunk disabled, matching Python's first longest block tie-break.
    private fun similarity(left: String, right: String): Double {
        val a = left.codePoints().toArray()
        val b = right.codePoints().toArray()
        if (a.isEmpty() && b.isEmpty()) return 1.0
        val positions = b.indices.groupBy { b[it] }
        val queue = ArrayDeque<Region>()
        queue.add(Region(0, a.size, 0, b.size))
        var matched = 0
        while (queue.isNotEmpty()) {
            val region = queue.removeLast()
            var previous = emptyMap<Int, Int>()
            var best = Span(0, 0, 0)
            for (i in region.a until region.aEnd) {
                val current = mutableMapOf<Int, Int>()
                for (j in positions[a[i]].orEmpty()) {
                    if (j < region.b) continue
                    if (j >= region.bEnd) break
                    val size = (previous[j - 1] ?: 0) + 1
                    current[j] = size
                    if (size > best.size) best = Span(i - size + 1, j - size + 1, size)
                }
                previous = current
            }
            if (best.size == 0) continue
            matched += best.size
            if (region.a < best.a && region.b < best.b) queue.add(Region(region.a, best.a, region.b, best.b))
            if (best.a + best.size < region.aEnd && best.b + best.size < region.bEnd) {
                queue.add(Region(best.a + best.size, region.aEnd, best.b + best.size, region.bEnd))
            }
        }
        return 2.0 * matched / (a.size + b.size)
    }

    private fun overlap(a: Set<String>, b: Set<String>) =
        (a intersect b).size.toDouble() / (a union b).size.coerceAtLeast(1)
    private fun flag(value: Boolean) = if (value) 1.0 else 0.0

    fun vector(item: StudyItem, rawAnswer: String, referenceEmbedding: FloatArray, answerEmbedding: FloatArray): DoubleArray {
        val reference = normalize(item.reference)
        val answer = normalize(rawAnswer)
        val variants = item.accepted.ifEmpty { listOf(item.reference) }.map(::normalize)
        val a = tokens(reference)
        val b = tokens(answer)
        val objective = tokens(normalize(item.objective.orEmpty()))
        fun numberSet(words: Set<String>) = words.filter { it in numbers || it.all(Char::isDigit) }.toSet()
        fun negative(value: String, words: Set<String>) = words.any { it in negatives } || negativeContraction.containsMatchIn(value)
        fun length(value: String) = value.codePointCount(0, value.length)
        fun wordCount(value: String) = if (value.isEmpty()) 0 else value.count { it == ' ' } + 1
        val shared = (a intersect b).size.toDouble()
        val values = doubleArrayOf(flag(reference == answer), similarity(reference, answer),
            variants.maxOf { similarity(it, answer) }, overlap(a, b), variants.maxOf { overlap(tokens(it), b) },
            length(answer).toDouble() / length(reference).coerceAtLeast(1),
            wordCount(answer).toDouble() / wordCount(reference).coerceAtLeast(1),
            flag(numberSet(a) != numberSet(b)), flag(negative(reference, a) != negative(answer, b)),
            flag((a intersect pronouns) != (b intersect pronouns)), flag((a intersect times) != (b intersect times)),
            shared / a.size.coerceAtLeast(1), shared / b.size.coerceAtLeast(1),
            flag("quantidade" in objective && "opcional" !in objective), (a - b).size.toDouble(), (b - a).size.toDouble())
        require(referenceEmbedding.size == 384 && answerEmbedding.size == 384)
        return values + DoubleArray(384) { abs(referenceEmbedding[it] - answerEmbedding[it]).toDouble() } +
            DoubleArray(384) { (referenceEmbedding[it] * answerEmbedding[it]).toDouble() }
    }
}
