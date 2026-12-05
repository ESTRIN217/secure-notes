package com.example.data.ai

/**
 * Modelos on-device que no vienen del catálogo (spec 052): se construyen a partir de los `.gguf`
 * presentes en el directorio de modelos. El nombre de fichero es la identidad estable
 * (`imported:<nombre>`), así favoritos y ocultos sobreviven a reimportar (RF-467).
 *
 * Piezas puras: no tocan disco ni `android` (RNF-262).
 */

/** Prefijo de los ids de modelos importados; no colisiona con los ids del catálogo. */
const val IMPORTED_MODEL_ID_PREFIX = "imported:"

private const val MB = 1024L * 1024L

/** Construye el modelo de un `.gguf` local. Los metadatos finos (contexto, plantilla) se leen del propio GGUF al usarlo. */
fun importedModelFrom(fileName: String, sizeBytes: Long): OnDeviceModel {
    val sizeMb = ((sizeBytes + MB - 1) / MB).toInt().coerceAtLeast(1)
    return OnDeviceModel(
        id = IMPORTED_MODEL_ID_PREFIX + fileName,
        displayName = fileName.withoutGgufExtension(),
        paramsLabel = paramsLabelFromFileName(fileName),
        minRamMb = estimateMinRamMb(sizeMb),
        recommendedRamMb = estimateRecommendedRamMb(sizeMb),
        fileSizeMb = sizeMb,
        huggingFaceRepo = "",
        ggufFileName = fileName
    )
}

fun isImportedModel(model: OnDeviceModel): Boolean =
    model.id.startsWith(IMPORTED_MODEL_ID_PREFIX)

/**
 * Catálogo primero (conserva el orden por familia) y después los importados por tamaño.
 * Un importado que repite el nombre de fichero de un modelo del catálogo no se duplica (RF-465).
 */
fun mergeOnDeviceModels(
    catalog: List<OnDeviceModel>,
    imported: List<OnDeviceModel>
): List<OnDeviceModel> {
    val catalogNames = catalog.mapTo(HashSet()) { it.ggufFileName }
    return catalog + imported.filter { it.ggufFileName !in catalogNames }.sortedBy { it.fileSizeMb }
}

/** Resuelve la ruta persistida (absoluta) contra la lista combinada por nombre de fichero. */
fun resolveModelByPath(models: List<OnDeviceModel>, path: String): OnDeviceModel? {
    if (path.isBlank()) return null
    val fileName = path.substringAfterLast('/')
    return models.firstOrNull { it.ggufFileName == fileName }
}

/** Nombre libre dentro del directorio: `modelo.gguf` → `modelo (2).gguf` (RF-466). */
fun uniqueFileName(taken: Set<String>, requested: String): String {
    if (requested !in taken) return requested
    val dot = requested.lastIndexOf('.')
    val base = if (dot > 0) requested.substring(0, dot) else requested
    val extension = if (dot > 0) requested.substring(dot) else ""
    var index = 2
    while ("$base ($index)$extension" in taken) index++
    return "$base ($index)$extension"
}

/** RAM mínima estimada: tamaño del fichero más margen de motor/KV, redondeada a 256 MB. */
fun estimateMinRamMb(fileSizeMb: Int): Long {
    val withOverhead = fileSizeMb + 512L
    return ((withOverhead + 255) / 256) * 256
}

fun estimateRecommendedRamMb(fileSizeMb: Int): Long = estimateMinRamMb(fileSizeMb) * 2

private val PARAMS_REGEX = Regex("[Ee]?\\d+(?:\\.\\d+)?[BbMm]")

/** «Qwen3.5-2B-…» → `2B`, «gemma-4-E4B-…» → `E4B`; sin pista en el nombre, `GGUF`. */
fun paramsLabelFromFileName(fileName: String): String =
    PARAMS_REGEX.find(fileName)?.value?.uppercase() ?: "GGUF"

private fun String.withoutGgufExtension(): String =
    if (endsWith(".gguf", ignoreCase = true)) dropLast(5) else this
