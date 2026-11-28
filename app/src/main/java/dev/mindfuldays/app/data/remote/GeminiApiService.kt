package dev.mindfuldays.app.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dev.mindfuldays.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<Content>
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: ContentResponse?
)

@JsonClass(generateAdapter = true)
data class ContentResponse(
    val parts: List<PartResponse>?
)

@JsonClass(generateAdapter = true)
data class PartResponse(
    val text: String?
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class GeminiApiService {
    private val api: GeminiApi by lazy {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApi::class.java)
    }

    suspend fun generateReflection(
        attitudeTitle: String,
        languageCode: String = "en"
    ): String = generateReflectionPackage(attitudeTitle, languageCode).reflection

    suspend fun generateReflectionPackage(
        attitudeTitle: String,
        languageCode: String = "en"
    ): GeminiReflection = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext offlinePackage(attitudeTitle, isFallback = true)
        }

        try {
            val prompt = "In English, for the mindfulness attitude '$attitudeTitle', return exactly four short lines using these labels: REFLECTION: (one or two inspiring sentences), PRACTICE: (one practical exercise under 2 minutes), WORD: (one mindfulness word), MEANING: (one short definition). Do not include markdown."

            val request = GeminiRequest(
                contents = listOf(
                    Content(
                        parts = listOf(Part(text = prompt))
                    )
                )
            )

            val response = api.generateContent(apiKey, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!text.isNullOrBlank()) {
                parsePackage(text.trim(), attitudeTitle)
            } else {
                offlinePackage(attitudeTitle, isFallback = true)
            }
        } catch (_: Exception) {
            android.util.Log.e("GeminiApiService", "Gemini request failed; using the offline reflection.")
            offlinePackage(attitudeTitle, isFallback = true)
        }
    }

    private fun parsePackage(text: String, title: String): GeminiReflection {
        fun line(label: String, fallback: String) = text.lineSequence()
            .firstOrNull { it.trim().startsWith("$label:", ignoreCase = true) }
            ?.substringAfter(':')?.trim()?.takeIf(String::isNotBlank) ?: fallback
        val fallback = offlinePackage(title)
        return GeminiReflection(
            reflection = line("REFLECTION", fallback.reflection),
            recommendation = line("PRACTICE", fallback.recommendation),
            word = line("WORD", fallback.word),
            meaning = line("MEANING", fallback.meaning)
        )
    }

    private fun offlinePackage(attitudeTitle: String, isFallback: Boolean = false) = GeminiReflection(
        reflection = "Meet this moment with openness. $attitudeTitle can begin with one gentle breath.",
        recommendation = "Pause for one minute and notice three sensations without judging them.",
        word = "Presence",
        meaning = "Giving your attention to what is happening right now.",
        isFallback = isFallback
    )

}

data class GeminiReflection(
    val reflection: String,
    val recommendation: String,
    val word: String,
    val meaning: String,
    val isFallback: Boolean = false
)
