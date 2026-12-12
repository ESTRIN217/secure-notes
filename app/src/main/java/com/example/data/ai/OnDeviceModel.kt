package com.example.data.ai

data class OnDeviceModel(
    val id: String,
    val displayName: String,
    /** Etiqueta nominal publicada por el autor (p. ej. «1.5B»); obligatoria, no se deriva (spec 040 RF-288). */
    val paramsLabel: String,
    val minRamMb: Long,
    val recommendedRamMb: Long,
    val fileSizeMb: Int,
    val huggingFaceRepo: String,
    val ggufFileName: String,
    val minApiLevel: Int = 24,
    val requiresAbi: String = "arm64-v8a",
    /**
     * Capacidades declaradas por el modelo (spec 054): solo texto por defecto. El catálogo
     * marca herramientas cuando la plantilla del GGUF publicado las declara (RF-528).
     */
    val capabilities: Set<ModelCapability> = TEXT_ONLY
) {
    /** Human readable origin, e.g. `huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF`. */
    val sourceLabel: String get() = "$HUGGING_FACE_HOST/$huggingFaceRepo"

    /** Direct `.gguf` download endpoint. */
    val downloadUrl: String get() = "$HUGGING_FACE_HOST/$huggingFaceRepo/resolve/main/$ggufFileName"

    /** Model page with license / card info. */
    val sourcePageUrl: String get() = "$HUGGING_FACE_HOST/$huggingFaceRepo/blob/main/$ggufFileName"

    /** Quantization parsed out of the file name, e.g. `Q4_K_M`. */
    val quantLabel: String get() = ggufFileName.toQuantLabel()
}

const val HUGGING_FACE_HOST = "https://huggingface.co"

private val QUANT_REGEX = Regex("q(\\d(?:_[a-z0-9]+)*)\\.(?:gguf|ggml)", RegexOption.IGNORE_CASE)

/** Turns `…-Q4_K_M.gguf` into `Q4_K_M`, `…-q4.gguf` into `Q4`, unknown names into an empty string. */
private fun String.toQuantLabel(): String {
    val suffix = QUANT_REGEX.find(this)?.groupValues?.get(1) ?: return ""
    return "Q${suffix.uppercase()}"
}

val MODEL_CATALOG = listOf(
    // ── SmolLM ────────────────────────────────────────
    OnDeviceModel(
        id = "smollm2-360m",
        displayName = "SmolLM2 360M",
        paramsLabel = "360M",
        minRamMb = 512,
        recommendedRamMb = 1024,
        fileSizeMb = 258,
        huggingFaceRepo = "hugging-quants/SmolLM2-360M-Instruct-Q4_K_M-GGUF",
        ggufFileName = "smollm2-360m-instruct-q4_k_m.gguf"
    ),
    OnDeviceModel(
        id = "smollm2-1.7b",
        displayName = "SmolLM2 1.7B",
        paramsLabel = "1.7B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 1007,
        huggingFaceRepo = "hugging-quants/SmolLM2-1.7B-Instruct-Q4_K_M-GGUF",
        ggufFileName = "smollm2-1.7b-instruct-q4_k_m.gguf"
    ),
    OnDeviceModel(
        id = "smollm3-3b",
        displayName = "SmolLM3 3B",
        paramsLabel = "3B",
        minRamMb = 3072,
        recommendedRamMb = 6144,
        fileSizeMb = 1827,
        huggingFaceRepo = "bartowski/HuggingFaceTB_SmolLM3-3B-GGUF",
        ggufFileName = "HuggingFaceTB_SmolLM3-3B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    // ── Qwen ─────────────────────────────────────────
    OnDeviceModel(
        id = "qwen2.5-0.5b",
        displayName = "Qwen 2.5 0.5B",
        paramsLabel = "0.5B",
        minRamMb = 768,
        recommendedRamMb = 1536,
        fileSizeMb = 469,
        huggingFaceRepo = "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
        ggufFileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen3-0.6b",
        displayName = "Qwen3 0.6B",
        paramsLabel = "0.6B",
        minRamMb = 768,
        recommendedRamMb = 1536,
        fileSizeMb = 492,
        huggingFaceRepo = "bartowski/Qwen_Qwen3-0.6B-GGUF",
        ggufFileName = "Qwen_Qwen3-0.6B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen3.5-0.8b",
        displayName = "Qwen3.5 0.8B",
        paramsLabel = "0.8B",
        minRamMb = 1024,
        recommendedRamMb = 2048,
        fileSizeMb = 508,
        huggingFaceRepo = "unsloth/Qwen3.5-0.8B-GGUF",
        ggufFileName = "Qwen3.5-0.8B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen2.5-1.5b",
        displayName = "Qwen 2.5 1.5B",
        paramsLabel = "1.5B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 1040,
        huggingFaceRepo = "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
        ggufFileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen3.5-2b",
        displayName = "Qwen3.5 2B",
        paramsLabel = "2B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 1222,
        huggingFaceRepo = "unsloth/Qwen3.5-2B-GGUF",
        ggufFileName = "Qwen3.5-2B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen3-1.7b",
        displayName = "Qwen3 1.7B",
        paramsLabel = "1.7B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 1280,
        huggingFaceRepo = "bartowski/Qwen_Qwen3-1.7B-GGUF",
        ggufFileName = "Qwen_Qwen3-1.7B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "qwen3.5-4b",
        displayName = "Qwen3.5 4B",
        paramsLabel = "4B",
        minRamMb = 3072,
        recommendedRamMb = 6144,
        fileSizeMb = 2614,
        huggingFaceRepo = "unsloth/Qwen3.5-4B-GGUF",
        ggufFileName = "Qwen3.5-4B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    // ── Gemma ────────────────────────────────────────
    OnDeviceModel(
        id = "gemma3-1b",
        displayName = "Gemma 3 1B",
        paramsLabel = "1B",
        minRamMb = 1024,
        recommendedRamMb = 2048,
        fileSizeMb = 769,
        huggingFaceRepo = "unsloth/gemma-3-1b-it-GGUF",
        ggufFileName = "gemma-3-1b-it-Q4_K_M.gguf"
    ),
    OnDeviceModel(
        id = "gemma3-2b",
        displayName = "Gemma 3 2B",
        paramsLabel = "2B",
        minRamMb = 2048,
        recommendedRamMb = 4096,
        fileSizeMb = 1500,
        huggingFaceRepo = "unsloth/gemma-3-2b-it-GGUF",
        ggufFileName = "gemma-3-2b-it-Q4_K_M.gguf"
    ),
    OnDeviceModel(
        id = "gemma4-e2b",
        displayName = "Gemma 4 E2B",
        paramsLabel = "E2B",
        minRamMb = 2048,
        recommendedRamMb = 4096,
        fileSizeMb = 1600,
        huggingFaceRepo = "unsloth/gemma-4-E2B-it-GGUF",
        ggufFileName = "gemma-4-E2B-it-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    OnDeviceModel(
        id = "gemma2-2b",
        displayName = "Gemma 2 2B",
        paramsLabel = "2B",
        minRamMb = 2560,
        recommendedRamMb = 4096,
        fileSizeMb = 1630,
        huggingFaceRepo = "bartowski/gemma-2-2b-it-GGUF",
        ggufFileName = "gemma-2-2b-it-Q4_K_M.gguf",
        minApiLevel = 26
    ),
    OnDeviceModel(
        id = "gemma4-e4b",
        displayName = "Gemma 4 E4B",
        paramsLabel = "E4B",
        minRamMb = 6144,
        recommendedRamMb = 8192,
        fileSizeMb = 5088,
        huggingFaceRepo = "lmstudio-community/gemma-4-E4B-it-GGUF",
        ggufFileName = "gemma-4-E4B-it-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    // ── Llama ────────────────────────────────────────
    OnDeviceModel(
        id = "llama3.2-1b",
        displayName = "Llama 3.2 1B",
        paramsLabel = "1B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 770,
        huggingFaceRepo = "hugging-quants/Llama-3.2-1B-Instruct-Q4_K_M-GGUF",
        ggufFileName = "llama-3.2-1b-instruct-q4_k_m.gguf"
    ),
    OnDeviceModel(
        id = "llama3.2-3b",
        displayName = "Llama 3.2 3B",
        paramsLabel = "3B",
        minRamMb = 3072,
        recommendedRamMb = 6144,
        fileSizeMb = 1926,
        huggingFaceRepo = "hugging-quants/Llama-3.2-3B-Instruct-Q4_K_M-GGUF",
        ggufFileName = "llama-3.2-3b-instruct-q4_k_m.gguf",
        minApiLevel = 26
    ),
    // ── DeepSeek ─────────────────────────────────────
    OnDeviceModel(
        id = "deepseek-r1-distill-qwen-1.5b",
        displayName = "DeepSeek-R1-Distill-Qwen-1.5B",
        paramsLabel = "1.5B",
        minRamMb = 1536,
        recommendedRamMb = 3072,
        fileSizeMb = 1040,
        huggingFaceRepo = "unsloth/DeepSeek-R1-Distill-Qwen-1.5B-GGUF",
        ggufFileName = "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    ),
    // ── Phi ──────────────────────────────────────────
    OnDeviceModel(
        id = "phi3-mini",
        displayName = "Phi-3 Mini",
        paramsLabel = "3.8B",
        minRamMb = 2048,
        recommendedRamMb = 4096,
        fileSizeMb = 2283,
        huggingFaceRepo = "microsoft/Phi-3-mini-4k-instruct-gguf",
        ggufFileName = "phi-3-mini-4k-instruct-q4.gguf"
    ),
    OnDeviceModel(
        id = "phi3.5-mini",
        displayName = "Phi-3.5 Mini",
        paramsLabel = "3.8B",
        minRamMb = 2560,
        recommendedRamMb = 4096,
        fileSizeMb = 2283,
        huggingFaceRepo = "microsoft/Phi-3.5-mini-instruct-gguf",
        ggufFileName = "phi-3.5-mini-instruct-q4.gguf"
    ),
    OnDeviceModel(
        id = "phi4-mini",
        displayName = "Phi-4 Mini",
        paramsLabel = "3.8B",
        minRamMb = 2560,
        recommendedRamMb = 4096,
        fileSizeMb = 2376,
        huggingFaceRepo = "unsloth/Phi-4-mini-instruct-GGUF",
        ggufFileName = "Phi-4-mini-instruct-Q4_K_M.gguf",
        capabilities = TEXT_AND_TOOLS,
    )
)

fun List<OnDeviceModel>.filterForDevice(info: DeviceInfo): List<OnDeviceModel> {
    return filter { model ->
        model.minRamMb <= info.totalRamMb &&
            model.minApiLevel <= info.apiLevel &&
            (model.requiresAbi in info.supportedAbis || model.requiresAbi == "")
    }
}

fun List<OnDeviceModel>.bestForDevice(info: DeviceInfo): OnDeviceModel? {
    val compatible = filterForDevice(info)
    val best = compatible.maxByOrNull { it.fileSizeMb } ?: return null
    if (best.minRamMb < info.availableRamMb) return best
    return compatible
        .sortedByDescending { it.fileSizeMb }
        .firstOrNull { it.minRamMb < info.availableRamMb }
}
