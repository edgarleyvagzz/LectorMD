// Archivo raíz: solo declara las versiones de los complementos (plugins).
// Las versiones están fijadas a propósito para que las compilaciones sean repetibles.
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
