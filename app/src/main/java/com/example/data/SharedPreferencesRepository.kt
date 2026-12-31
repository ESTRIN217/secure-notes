package com.example.data

import android.content.Context
import android.os.Build
import com.estrin217.tema.AppTheme
import com.example.AppConstants
import com.example.DarkModeOption
import com.example.data.theme.resolveStoredTheme
import com.example.data.theme.supportsDynamicColors

class SharedPreferencesRepository(context: Context) : PreferencesRepository {

    private val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)

    override fun getDarkModeOption(): DarkModeOption {
        return try {
            DarkModeOption.valueOf(
                prefs.getString(AppConstants.DARK_MODE_OPTION_KEY, DarkModeOption.SYSTEM.name)
                    ?: DarkModeOption.SYSTEM.name
            )
        } catch (e: Exception) {
            val oldBool = prefs.getBoolean(AppConstants.DARK_MODE_KEY, false)
            prefs.edit().remove(AppConstants.DARK_MODE_KEY).apply()
            if (oldBool) DarkModeOption.ON else DarkModeOption.SYSTEM
        }
    }

    override fun setDarkModeOption(option: DarkModeOption) {
        prefs.edit().putString(AppConstants.DARK_MODE_OPTION_KEY, option.name).apply()
    }

    /**
     * El tema guardado, o el que le toba a quien ya usaba la app (spec 025, RF-163, RF-164).
     *
     * El interruptor antiguo solo se mira si **no** hay tema guardado, y solo se lee: la migración está en
     * `resolveStoredTheme`, que es pura, y aquí solo hay que darle los dos valores.
     */
    override fun getAppTheme(): AppTheme {
        val guardado = prefs.getString(AppConstants.THEME_ID_KEY, null)
        val antiguo = if (prefs.contains(AppConstants.DYNAMIC_COLORS_KEY)) {
            prefs.getBoolean(AppConstants.DYNAMIC_COLORS_KEY, true)
        } else {
            null
        }
        return resolveStoredTheme(guardado, antiguo, supportsDynamicColors(Build.VERSION.SDK_INT))
    }

    override fun setAppTheme(theme: AppTheme) {
        prefs.edit().putString(AppConstants.THEME_ID_KEY, theme.id).apply()
    }

    override fun getLanguage(): String {
        return prefs.getString(AppConstants.LANGUAGE_KEY, "") ?: ""
    }

    override fun setLanguage(locale: String) {
        prefs.edit().putString(AppConstants.LANGUAGE_KEY, locale).apply()
    }

    override fun getAiEnabled(): Boolean {
        return prefs.getBoolean(AppConstants.AI_ENABLED_KEY, false)
    }

    override fun setAiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(AppConstants.AI_ENABLED_KEY, enabled).apply()
    }

    override fun getAiBackend(): String {
        return prefs.getString(AppConstants.AI_BACKEND_KEY, "ollama") ?: "ollama"
    }

    override fun setAiBackend(backend: String) {
        prefs.edit().putString(AppConstants.AI_BACKEND_KEY, backend).apply()
    }

    override fun getAiEndpointUrl(): String {
        return prefs.getString(AppConstants.AI_ENDPOINT_URL_KEY, "http://192.168.1.100:11434") ?: "http://192.168.1.100:11434"
    }

    override fun setAiEndpointUrl(url: String) {
        prefs.edit().putString(AppConstants.AI_ENDPOINT_URL_KEY, url).apply()
    }

    override fun getAiModelName(): String {
        return prefs.getString(AppConstants.AI_MODEL_NAME_KEY, "llama3.2") ?: "llama3.2"
    }

    override fun setAiModelName(model: String) {
        prefs.edit().putString(AppConstants.AI_MODEL_NAME_KEY, model).apply()
    }

    override fun getAiOnDeviceModelPath(): String {
        return prefs.getString(AppConstants.AI_ONDEVICE_MODEL_PATH_KEY, "") ?: ""
    }

    override fun setAiOnDeviceModelPath(path: String) {
        prefs.edit().putString(AppConstants.AI_ONDEVICE_MODEL_PATH_KEY, path).apply()
    }

    override fun getAiSystemPrompt(): String {
        return prefs.getString(AppConstants.AI_SYSTEM_PROMPT_KEY, "") ?: ""
    }

    override fun setAiSystemPrompt(prompt: String) {
        prefs.edit().putString(AppConstants.AI_SYSTEM_PROMPT_KEY, prompt).apply()
    }

    override fun getAiTemperature(): Float {
        return prefs.getFloat(AppConstants.AI_TEMPERATURE_KEY, 0.7f)
    }

    override fun setAiTemperature(value: Float) {
        prefs.edit().putFloat(AppConstants.AI_TEMPERATURE_KEY, value).apply()
    }

    override fun getAiTopK(): Int {
        return prefs.getInt(AppConstants.AI_TOP_K_KEY, 40)
    }

    override fun setAiTopK(value: Int) {
        prefs.edit().putInt(AppConstants.AI_TOP_K_KEY, value).apply()
    }

    override fun getAiTopP(): Float {
        return prefs.getFloat(AppConstants.AI_TOP_P_KEY, 0.9f)
    }

    override fun setAiTopP(value: Float) {
        prefs.edit().putFloat(AppConstants.AI_TOP_P_KEY, value).apply()
    }

    override fun getAiRepetitionPenalty(): Float {
        return prefs.getFloat(AppConstants.AI_REPETITION_PENALTY_KEY, 1.1f)
    }

    override fun setAiRepetitionPenalty(value: Float) {
        prefs.edit().putFloat(AppConstants.AI_REPETITION_PENALTY_KEY, value).apply()
    }

    override fun getAiMaxTokens(): Int {
        return prefs.getInt(AppConstants.AI_MAX_TOKENS_KEY, 256)
    }

    override fun setAiMaxTokens(value: Int) {
        prefs.edit().putInt(AppConstants.AI_MAX_TOKENS_KEY, value).apply()
    }

    override fun getFavoriteModels(): Set<String> =
        prefs.getString(AppConstants.AI_FAVORITE_MODELS_KEY, "")
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

    override fun setFavoriteModels(ids: Set<String>) {
        prefs.edit().putString(AppConstants.AI_FAVORITE_MODELS_KEY, ids.joinToString("\n")).apply()
    }

    override fun getHiddenModels(): Set<String> =
        prefs.getString(AppConstants.AI_HIDDEN_MODELS_KEY, "")
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

    override fun setHiddenModels(ids: Set<String>) {
        prefs.edit().putString(AppConstants.AI_HIDDEN_MODELS_KEY, ids.joinToString("\n")).apply()
    }

    // Patrón literal de favoritos/ocultos (spec 033): `\n`-join, split-trim-filter bajo la clave nueva (D3).
    override fun getDisabledTools(): Set<String> =
        prefs.getString(AppConstants.AI_DISABLED_TOOLS_KEY, "")
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

    override fun setDisabledTools(names: Set<String>) {
        prefs.edit().putString(AppConstants.AI_DISABLED_TOOLS_KEY, names.joinToString("\n")).apply()
    }

    override fun getModelContextLengths(): Map<String, Long> =
        com.example.data.ai.parseContextLengths(prefs.getString(AppConstants.AI_MODEL_CONTEXT_LENGTHS_KEY, "") ?: "")

    override fun setModelContextLengths(map: Map<String, Long>) {
        prefs.edit().putString(AppConstants.AI_MODEL_CONTEXT_LENGTHS_KEY, com.example.data.ai.serializeContextLengths(map)).apply()
    }
}
