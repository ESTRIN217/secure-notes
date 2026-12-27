package com.example.ui.theme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.SecureNotesApplication
import com.example.ui.viewmodel.ThemeViewModel
import com.example.ui.viewmodel.themeViewModelFactory
/**
 * El tema de toda la app, compartido entre pantallas (spec 108).
 *
 * El `ViewModel` vive en el store del proceso (`SecureNotesApplication`), igual que el de notas
 * (spec 044). Así, cuando Ajustes cambia el tema, el flujo compartido emite el tema nuevo y cualquier
 * Activity que lo observe lo pinta al reanudarse o recomponerse, sin reiniciar la app.
 */
@Composable
internal fun rememberSharedThemeViewModel(): ThemeViewModel {
    val application = LocalContext.current.applicationContext as SecureNotesApplication
    return viewModel(
        viewModelStoreOwner = application,
        factory = themeViewModelFactory(application),
    )
}
