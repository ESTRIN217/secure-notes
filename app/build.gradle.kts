import java.util.Properties
import java.io.FileInputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import org.gradle.api.tasks.testing.Test

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("key.properties")
if (keystorePropertiesFile.exists()) {
	keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

// Versión real de llama.cpp para la pantalla Acerca de (AboutScreen). Fuente de verdad: el
// CMakeLists.txt del motor, que sigue externo en el checkout `$HOME/llama.cpp` (solo este host).
// Si no existe (p. ej. CI/GitHub, que no compila :app), vale "local" en lugar de romper la build.
val llamaCppVersion: String = run {
  val cmakeFile = file("${System.getProperty("user.home")}/llama.cpp/CMakeLists.txt")
  if (!cmakeFile.exists()) return@run "local"
  val cmake = cmakeFile.readText()
  fun part(name: String) =
    Regex("""set\(LLAMA_VERSION_$name\s+(\d+)\)""").find(cmake)?.groupValues?.get(1) ?: "0"
  val isDev = !Regex("""option\(LLAMA_BUILD_IS_DEV[^)]*\bOFF\b""").containsMatchIn(cmake)
  "${part("MAJOR")}.${part("MINOR")}.${part("PATCH")}" + if (isDev) "-dev" else ""
}

android {
  namespace = "com.example"
  buildToolsVersion = "37.0.0"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  flavorDimensions += "distribution"
  productFlavors {
    create("full") {
      dimension = "distribution"
      isDefault = true
      buildConfigField("Boolean", "HAS_ON_DEVICE_AI", "true")
      buildConfigField("Boolean", "HAS_GOOGLE_DRIVE", "true")
      buildConfigField("Boolean", "HAS_UPDATER", "true")
      buildConfigField("String", "LLAMA_CPP_VERSION", "\"$llamaCppVersion\"")
    }
    create("independent") {
      dimension = "distribution"
      buildConfigField("Boolean", "HAS_ON_DEVICE_AI", "false")
      buildConfigField("Boolean", "HAS_GOOGLE_DRIVE", "false")
      buildConfigField("Boolean", "HAS_UPDATER", "false")
      buildConfigField("String", "LLAMA_CPP_VERSION", "\"n/a\"")
    }
  }

  defaultConfig {
    applicationId = "com.estrin217.securenotes"
    minSdk = 28
    targetSdk = 37
    versionCode = 8
    versionName = "4.3.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      storeFile = keystoreProperties.getProperty("storeFile")?.let{ rootProject.file(it) } 
      storePassword = keystoreProperties.getProperty("storePassword")
      keyAlias = keystoreProperties.getProperty("keyAlias")
      keyPassword = keystoreProperties.getProperty("keyPassword")
    }
    
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // En el buildserver de F-Droid (y en CI) no existe key.properties: el APK se construye
      // sin firmar y la tienda lo firma después con su clave. En este host sí se firma.
      if (keystorePropertiesFile.exists()) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      if (keystorePropertiesFile.exists()) {
        signingConfig = signingConfigs.getByName("release")
      }
      versionNameSuffix = "-Beta.${LocalDate.now().format(DateTimeFormatter.ofPattern("ddMMyyyy"))}"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  packaging {
    jniLibs {
      useLegacyPackaging = true
    }
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
  jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED")
}

androidComponents {
  onVariants { variant ->
    val appName = "Secure-Notes"
    val flavor = variant.flavorName?.takeIf { it.isNotEmpty() } ?: "noFlavor"
    val buildType = variant.buildType ?: "unknown"
    val architecture = "arm64-v8a"
    val newFileName = "${appName}-${flavor}-${buildType}-${architecture}.apk"

    variant.outputs.forEach { output ->
      if (output is com.android.build.api.variant.impl.VariantOutputImpl) {
        output.outputFileName.set(newFileName)
      }
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

// `:lib` (binding nativo de llama.cpp) está vendorizado en el repo. `settings.gradle.kts` lo
// se excluye en tareas `independent`-only (`settings.gradle.kts`) para no exigir NDK/CMake.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // :lib (llama.cpp on-device) solo en flavor full; independent compila sin motor nativo.
  // Si :lib no se incluyó (tareas independent-only en CI), no se declara la dependencia.
  rootProject.findProject(":lib")?.let { "fullImplementation"(it) }
  implementation(project(":visor-pdf"))
  // El catálogo de temas que la app y el editor de código comparten (spec 025). Tres módulos y una sola
  // dirección: `:app` -> `:editor-markup` -> `:tema`.
  implementation(project(":tema"))
  implementation(project(":editor-markup"))
  implementation(project(":visor-media"))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.window.size)
  implementation(libs.androidx.compose.material3.adaptive)
  implementation(libs.androidx.compose.material3.adaptive.navigation)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.coil.video)
  implementation(libs.coil.network.okhttp)
  implementation(libs.coil.svg)
  // El motor de GFM de TODA superficie de Markdown de la app: spec 017 lo construyó para el chat, la 018
  // lo extió a la pantalla legal y a las dos de novedades, y la 019 a la vista previa del editor de código.
  // Vive en `:markdown` porque lo necesitan dos módulos y entre ellos la dependencia va **en un solo
  // sentido**. Sus seis piezas ya venian en el APK como dependencia `runtime` de compose-markdown, que la
  // 018 retira: se declaran en el módulo porque `runtime` no llega al classpath de compilacion.
  // Cero jars nuevos (RNF-48, RNF-53, RNF-57).
  implementation(project(":markdown"))
  implementation(libs.latex.base)
  implementation(libs.latex.parser)
  implementation(libs.latex.renderer)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
  implementation(libs.shizuku.api)
  implementation(libs.shizuku.provider)
  // Google Drive / auth: solo flavor full.
  "fullImplementation"(libs.androidx.credentials)
  "fullImplementation"(libs.androidx.credentials.play.services.auth)
  "fullImplementation"(libs.googleid)
  "fullImplementation"(libs.play.services.auth)
  implementation(libs.androidx.security.crypto)
  implementation(libs.androidx.work.ktx)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.biometric.compose)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testRuntimeOnly(libs.junit.jupiter.engine)
  testRuntimeOnly(libs.junit.platform.launcher)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.org.json)
  testImplementation(libs.robolectric)
  testImplementation(libs.robolectric.junit.platform)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}
