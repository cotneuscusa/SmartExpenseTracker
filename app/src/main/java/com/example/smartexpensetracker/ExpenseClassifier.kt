package com.example.smartexpensetracker

import android.content.Context
import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.ln

data class ClassificationResult(
    val category: String,
    val confidence: Double
)

class ExpenseClassifier(context: Context) {

    private val vocabulary = mutableMapOf<String, Int>()
    private lateinit var categories: List<String>
    private lateinit var idf: DoubleArray
    private lateinit var coefficients: Array<DoubleArray>
    private lateinit var intercepts: DoubleArray

    init {
        val jsonText = context.assets.open("expense_classifier.json")
            .bufferedReader()
            .use { it.readText() }

        val json = JSONObject(jsonText)

        categories = json.getJSONArray("categories").let { array ->
            List(array.length()) { array.getString(it) }
        }

        val vocabJson = json.getJSONObject("vocabulary")
        val keys = vocabJson.keys()

        while (keys.hasNext()) {
            val key = keys.next()
            vocabulary[key] = vocabJson.getInt(key)
        }

        idf = json.getJSONArray("idf").let { array ->
            DoubleArray(array.length()) { array.getDouble(it) }
        }

        coefficients = json.getJSONArray("coefficients").let { array ->
            Array(array.length()) { row ->
                val values = array.getJSONArray(row)
                DoubleArray(values.length()) { col ->
                    values.getDouble(col)
                }
            }
        }

        intercepts = json.getJSONArray("intercepts").let { array ->
            DoubleArray(array.length()) { array.getDouble(it) }
        }
    }

    fun classify(text: String): ClassificationResult {
        val tokens = Regex("[a-z0-9]+")
            .findAll(text.lowercase())
            .map { it.value }
            .toList()

        val termCounts = mutableMapOf<String, Int>()

        tokens.forEach { token ->
            termCounts[token] = (termCounts[token] ?: 0) + 1
        }

        // Include adjacent word pairs, matching the trained bigram model.
        for (index in 0 until tokens.size - 1) {
            val bigram = "${tokens[index]} ${tokens[index + 1]}"
            termCounts[bigram] = (termCounts[bigram] ?: 0) + 1
        }

        val vector = DoubleArray(idf.size)
        var squaredNorm = 0.0

        termCounts.forEach { (term, count) ->
            val index = vocabulary[term] ?: return@forEach

            val tf = 1.0 + ln(count.toDouble())
            val weight = tf * idf[index]

            vector[index] = weight
            squaredNorm += weight * weight
        }

        val norm = kotlin.math.sqrt(squaredNorm)

        if (norm > 0.0) {
            for (index in vector.indices) {
                vector[index] /= norm
            }
        }

        val scores = DoubleArray(categories.size) { categoryIndex ->
            var score = intercepts[categoryIndex]

            for (featureIndex in vector.indices) {
                score += vector[featureIndex] *
                        coefficients[categoryIndex][featureIndex]
            }

            score
        }

        // Convert Logistic Regression scores into probabilities.
        val maxScore = scores.maxOrNull() ?: 0.0
        val probabilities = scores.map {
            exp(it - maxScore)
        }

        val probabilitySum = probabilities.sum()

        val bestIndex = probabilities.indices.maxByOrNull {
            probabilities[it]
        } ?: 0

        return ClassificationResult(
            category = categories[bestIndex],
            confidence = probabilities[bestIndex] / probabilitySum
        )
    }
}
