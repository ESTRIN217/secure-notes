package com.example.ui.settings

/**
 * Spec 113. Visibilidad y resolución de destinos que dependen de la variante de distribución.
 *
 * La variante `independent` (la que se publica en F-Droid e IzzyOnDroid) no lleva updater propio:
 * `full` lo conserva. Todo se decide aquí con datos puros para poder probarlo sin `Context` ni
 * Robolectric.
 */
val UPDATER_DESTINATIONS: Set<SettingsDestination> = setOf(
    SettingsDestination.UPDATE,
    SettingsDestination.UPDATE_DETAIL,
    SettingsDestination.CHANGELOG
)

/** `true` si el destino pertenece al flujo de actualizaciones propio. */
fun isUpdaterDestination(destination: SettingsDestination): Boolean =
    destination in UPDATER_DESTINATIONS

/**
 * Entradas visibles del catálogo de Ajustes. Con updater se conserva el catálogo completo; sin él
 * se oculta solo «Actualizaciones» y permanece «Acerca de» en el grupo de información.
 */
fun settingsCategories(hasUpdater: Boolean): List<SettingsCategoryInfo> =
    if (hasUpdater) CATEGORIES
    else CATEGORIES.filterNot { isUpdaterDestination(it.destination) }

/**
 * Destino efectivo al abrir Ajustes o recibir un deep link. Sin updater, cualquier destino de
 * actualizaciones cae al hub igual que un extra desconocido (RF-324).
 */
fun resolveSettingsDestination(
    destination: SettingsDestination,
    hasUpdater: Boolean
): SettingsDestination =
    if (!hasUpdater && isUpdaterDestination(destination)) SettingsDestination.HUB else destination
