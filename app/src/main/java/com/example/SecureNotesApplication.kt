package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.svg.SvgDecoder
import com.example.crash.CrashNotifier
import com.example.crash.CrashReporter
import com.example.data.ai.AiModelHost
import com.example.data.ai.ModelDownloader
import com.example.perf.DevicePerformanceProfile
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import java.util.concurrent.atomic.AtomicInteger
import okio.Path.Companion.toOkioPath

/**
 * Contenedor de dependencias de alcance "proceso".
 *
 * - [aiModelHost] es lo único que puede materializar el motor de IA: se construye una vez y
 *   solo toca el disco/los pesos cuando alguien lo adquiere.
 * - [performanceProfile] se detecta una vez y se comparte con la UI y los ViewModels.
 */
class SecureNotesApplication : Application(), SingletonImageLoader.Factory, ViewModelStoreOwner {

    private val startedActivities = AtomicInteger(0)
    private val sharedNotesStore = ViewModelStore()

    override val viewModelStore: ViewModelStore
        get() = sharedNotesStore


    /** Epoch ms de arranque del proceso: ancla para «creada en este proceso» (spec 038, RF-274/RF-276). */
    val processStartedAt: Long = System.currentTimeMillis()

    val performanceProfile: DevicePerformanceProfile by lazy { DevicePerformanceProfile.detect(this) }

    val aiModelHost: AiModelHost by lazy { AiModelHost(this) }

    /** Descarga de modelos compartida por proceso: un solo estado y una sola descarga activa. */
    val modelDownloader: ModelDownloader by lazy { ModelDownloader(this) }

    /** `true` mientras haya al menos una Activity visible (evita tirar el modelo al rotar). */
    fun hasVisibleActivity(): Boolean = startedActivities.get() > 0

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Spec 020/103: antes que los proveedores de contenido y que onCreate, para cubrir también
        // los fallos de la inicialización temprana. Es la única pieza global del registro de fallos.
        CrashReporter.instalar(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Spec 020, RF-119: el canal existe antes de anunciar; notify() sobre un canal inexistente
        // es un no-op silencioso. Nada más del arranque cambia (RNF-69).
        CrashNotifier.crearCanal(this)
        CrashNotifier.anunciar(this)
        registerActivityLifecycleCallbacks(VisibilityCallbacks())
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val profile = performanceProfile
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory())
                add(SvgDecoder.Factory())
            }
            // Caché de memoria: solo bitmaps ya decodificados y con tamaño controlado por el
            // heap de la app (evita presión de memoria al pasar fotos en la lista de notas).
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizeBytes(profile.imageMemoryCacheBytes)
                    .strongReferencesEnabled(true)
                    .build()
            }
            // OBLIGATORIO .directory(): DiskCache.Builder.build() hace checkNotNull(directory),
            // y Coil solo aplica su directorio por defecto si NO le pasas una factory diskCache.
            // Sin esto la caché se resuelve perezosamente en la primera petición y revienta con
            // IllegalStateException("directory == null"): sin crash, pero ninguna imagen carga.
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(profile.imageDiskCacheBytes)
                    .build()
            }
            .precision(profile.imagePrecision)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    private inner class VisibilityCallbacks : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) {
            startedActivities.incrementAndGet()
        }
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) {
            val remaining = startedActivities.decrementAndGet()
            if (remaining <= 0) Log.i(TAG, "app oculta: los pesos de IA pueden liberarse")
        }
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private companion object {
        const val TAG = "SecureNotesApp"
    }
}
