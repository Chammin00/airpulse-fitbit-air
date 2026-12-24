package com.airpulse.fitbit.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiCoachClient {

    private const val MODEL = "gemini-2.5-flash"

    suspend fun askCoach(
        apiKey: String,
        userPrompt: String,
        snapshot: TelemetrySnapshot,
        scores: ComputedScores,
        config: UserConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Add your Gemini API key in Customize → AI Coach first.")
            )
        }

        val trendSummary = snapshot.weeklyTrend.joinToString("; ") { d ->
            "${d.dayLabel}: HRV=${d.hrvMs}ms RHR=${d.restingHr}bpm Sleep=${d.sleepMinutes}m Rec=${d.recoveryScore}%"
        }

        val systemContext = """
            You are AirPulse Coach, a concise, high-precision athletic & recovery coach analyzing Google Fitbit Air wearable telemetry.
            Keep answers direct, practical, and formatted in short bullet points (max 120 words unless asked for detail). Never give medical diagnoses.

            LIVE TELEMETRY (${if (snapshot.isDemoData) "DEMO MODE" else "HEALTH CONNECT LIVE"}):
            - Recovery: ${scores.recoveryScore}% (${scores.recoveryTier}) | Bio-Battery: ${scores.bioBattery}%
            - Autonomic Signal: ${scores.autonomic.call.badge} (HRV Z-score: ${"%.2f".format(scores.autonomic.hrvZScore)}, HRV delta: ${scores.autonomic.hrvDeltaMs}ms vs 7d avg ${scores.autonomic.baselineHrvMs}ms, RHR delta: ${scores.autonomic.rhrDeltaBpm}bpm vs 7d avg ${scores.autonomic.baselineRhrBpm}bpm)
            - Vitals: HR ${snapshot.currentHr}bpm, RHR ${snapshot.restingHr}bpm, HRV ${snapshot.hrvMs}ms, SpO2 ${"%.1f".format(snapshot.spo2Percent)}%
            - Sleep: ${snapshot.sleepTotalMinutes}m total (Deep ${snapshot.sleepDeepMinutes}m, REM ${snapshot.sleepRemMinutes}m, Light ${snapshot.sleepLightMinutes}m, Awake ${snapshot.sleepAwakeMinutes}m), Efficiency ${scores.sleepEfficiency}%, Sleep Debt ${scores.sleepDebtMinutes}m (Target ${"%.1f".format(config.sleepTargetHours)}h)
            - Activity: Strain ${"%.1f".format(scores.strainScore)} / ${"%.1f".format(config.strainTarget)}, Steps ${snapshot.steps} / ${config.stepGoal}, Active Burn ${snapshot.activeCalories} kcal
            - Circadian: Peak Focus ${scores.circadian.peakFocusWindow}, Caffeine Cutoff ${scores.circadian.caffeineCutoff}, Optimal Bedtime ${scores.circadian.optimalBedtime}
            - 7-Day Trend: $trendSummary
        """.trimIndent()

        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$cleanKey"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 25000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val payload = JSONObject().apply {
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemContext)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.5)
                    put("maxOutputTokens", 450)
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull() ?: "HTTP $code error from Gemini API"
                return@withContext Result.failure(RuntimeException(errMsg))
            }

            val root = JSONObject(body)
            val text = root
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()

            if (text.isNullOrBlank()) {
                Result.failure(RuntimeException("Empty response from Gemini."))
            } else {
                Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
