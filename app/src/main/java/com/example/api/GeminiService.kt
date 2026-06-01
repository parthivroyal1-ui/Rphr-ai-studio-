package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Generates a structural storyboard breakdown and narrative details for a text-to-video generation.
     */
    suspend fun generateVideoStoryboard(
        prompt: String,
        style: String,
        durationSeconds: Int,
        musicStyle: String,
        language: String // "en" or "te"
    ): StoryboardResult = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "No valid Gemini API Key found in BuildConfig. Using high-fidelity local procedural generation.")
            return@withContext getFallbackStoryboard(prompt, style, durationSeconds, musicStyle, language)
        }

        val systemInstruction = """
            You are the core Director Model of Google Flow AI Text-to-Video engine.
            Your task is to take a prompt, video style, and settings and design a detailed scene-by-scene cinematography storyboard, visual description, background music score roadmap, and sync-locked voiceover script.
            You must return a valid, unescaped JSON object EXACTLY containing these keys:
            - "scenelist": An array of strings where each string is a highly descriptive, cinematic visual scene direction (e.g. "Scene 1 (0-3s): Close-up of a glowing neon flower blooming in slow motion..."). Generate between 3 and 5 scenes depending on duration.
            - "voiceover": A single string containing the narration text to be spoken by a voice artist that fits the specified language.
            - "musiccue": A description of how the background music tracks should swell and match the visual actions.
            Ensure the JSON is well-formed, valid, and contains nothing else (no ```json codeblocks, just raw JSON).
        """.trimIndent()

        val promptPayloadText = """
            PROMPT: $prompt
            STYLE: $style
            DURATION: $durationSeconds seconds
            MUSIC CHOICE: $musicStyle
            VOICEOVER LANGUAGE: ${if (language == "te") "Telugu (తెలుగు)" else "English"}
            
            Generate the JSON storyboard.
        """.trimIndent()

        try {
            // Build direct REST API request body using org.json
            val root = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            contentObj.put("role", "user")
            
            val parts = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", promptPayloadText)
            parts.put(partObj)
            
            contentObj.put("parts", parts)
            contents.put(contentObj)
            root.put("contents", contents)

            // System instructions
            val systemInsObj = JSONObject()
            val systemParts = JSONArray()
            val systemPartObj = JSONObject()
            systemPartObj.put("text", systemInstruction)
            systemParts.put(systemPartObj)
            systemInsObj.put("parts", systemParts)
            root.put("systemInstruction", systemInsObj)

            // Config for JSON response format
            val generationConfig = JSONObject()
            val responseFormat = JSONObject()
            responseFormat.put("responseMimeType", "application/json")
            generationConfig.put("responseFormat", responseFormat)
            generationConfig.put("temperature", 0.75)
            root.put("generationConfig", generationConfig)

            val requestBodyJson = root.toString()
            val requestBody = requestBodyJson.toRequestBody("application/json".toMediaType())

            val url = "$BASE_URL/$MODEL_NAME:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "API call failed with code ${response.code}: $errBody")
                    return@withContext getFallbackStoryboard(prompt, style, durationSeconds, musicStyle, language)
                }

                val respBody = response.body?.string() ?: ""
                val respJson = JSONObject(respBody)
                val candidates = respJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    val resParts = content?.optJSONArray("parts")
                    if (resParts != null && resParts.length() > 0) {
                        val textResponse = resParts.getJSONObject(0).optString("text") ?: ""
                        Log.d(TAG, "Raw text response from Gemini: $textResponse")
                        
                        // Parse the JSON text returned by Gemini
                        val cleanText = textResponse.trim().removeSurrounding("```json", "```").trim()
                        val resultJson = JSONObject(cleanText)
                        
                        val scenesArray = resultJson.optJSONArray("scenelist")
                        val scenes = mutableListOf<String>()
                        if (scenesArray != null) {
                            for (i in 0 until scenesArray.length()) {
                                scenes.add(scenesArray.getString(i))
                            }
                        }
                        
                        val voiceover = resultJson.optString("voiceover") ?: ""
                        val musiccue = resultJson.optString("musiccue") ?: ""
                        
                        return@withContext StoryboardResult(
                            scenes = if (scenes.isEmpty()) listOf("Scene 1: $prompt") else scenes,
                            voiceoverText = voiceover,
                            musicCue = musiccue,
                            isLocalFallback = false
                        )
                    }
                }
                return@withContext getFallbackStoryboard(prompt, style, durationSeconds, musicStyle, language)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating Gemini storyboard, falling back", e)
            return@withContext getFallbackStoryboard(prompt, style, durationSeconds, musicStyle, language)
        }
    }

    private fun getFallbackStoryboard(
        prompt: String,
        style: String,
        durationSeconds: Int,
        musicStyle: String,
        language: String
    ): StoryboardResult {
        val scenes = mutableListOf<String>()
        val voiceover: String
        val music: String

        if (language == "te") {
            scenes.add("రంగం 1: $style శైలిలో అద్భుతమైన ప్రారంభం. మీ భావన: \"$prompt\"")
            scenes.add("రంగం 2: వివరణాత్మక కదలికలతో కథనం ముందుకు సాగుతుంది, నేపథ్య సంగీతం స్వరాలు మారుస్తుంది.")
            scenes.add("రంగం 3: ముగింపు రంగం. అద్భుతమైన కాంతి కళలు, ఉత్కంఠభరిత దృశ్యాలు ప్రదర్శించబడతాయి.")
            
            voiceover = "సృజనాత్మకతకు రూపం ఈ అద్భుత దృశ్యం. $style శైలిలో నిర్మించబడిన ఈ చిత్రం నిశ్శబ్ద అందాలను మరియు కళాత్మక కదలికలను మన ముందుకు తెస్తోంది. మీ ఆలోచన నిజమైంది."
            music = "చిన్మయ ఆదిత్య లేదా ప్రసన్న రాగాలు, మెల్లని మరియు మనోహరమైన నేపథ్య ధ్వని."
        } else {
            scenes.add("Scene 1 (Intro): Establishing shot in gorgeous $style style. Bringing your concept to life: \"$prompt\"")
            scenes.add("Scene 2 (Midpoint): Dynamic panning visual showing details and intricate physics, enhanced by rich $musicStyle atmospheres.")
            scenes.add("Scene 3 (Climax): Camera dollying forward as the focal points transition smoothly in high resolution.")
            
            voiceover = "Witness the realization of imagination. Sculpted meticulously in $style style, every pixel breathes form, weight, and emotion into your original prompt. Experience flow in motion."
            music = "Sustained and growing orchestrations matching the cinematic pace, transitioning to a melodic crescendo."
        }

        return StoryboardResult(
            scenes = scenes,
            voiceoverText = voiceover,
            musicCue = music,
            isLocalFallback = true
        )
    }
}

data class StoryboardResult(
    val scenes: List<String>,
    val voiceoverText: String,
    val musicCue: String,
    val isLocalFallback: Boolean
)
