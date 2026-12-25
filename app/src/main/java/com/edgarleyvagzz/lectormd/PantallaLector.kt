package com.edgarleyvagzz.lectormd

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.edgarleyvagzz.lectormd.nucleo.Tema

// =====================================================================
// === MÓDULO: PANTALLA PRINCIPAL ======================================
// Une el documento, la barra inferior y los paneles. Aplica el tema y
// las preferencias (colores, tipografía, tamaño) y cuida que los íconos
// de las barras del sistema se vean sobre el color elegido.
// =====================================================================
@Composable
fun PantallaLector(vm: LectorViewModel) {
    val sistemaOscuro = isSystemInDarkTheme()
    val prefs = vm.preferencias
    val c = remember(prefs, sistemaOscuro) { coloresUi(prefs, sistemaOscuro) }
    val esquema = remember(c) {
        val base = if (c.oscuro) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = Azul,
            background = c.fondo,
            onBackground = c.texto,
            surface = c.barra,
            onSurface = c.textoMenu,
            surfaceContainer = c.barra,
            surfaceContainerHigh = c.barra
        )
    }

    AjustarBarrasDelSistema(c)

    MaterialTheme(colorScheme = esquema) {
        val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) vm.abrir(uri)
        }
        var panel by rememberSaveable { mutableStateOf(Panel.NINGUNO) }
        val estado = vm.estado
        val mensaje = vm.mensaje
        val insetsDocumento = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

        BackHandler(enabled = panel != Panel.NINGUNO) { panel = Panel.NINGUNO }

        fun elegir(opcion: OpcionMenu) {
            when (opcion) {
                OpcionMenu.ABRIR -> panel = Panel.ABRIR
                OpcionMenu.TIPOGRAFIA -> panel = Panel.TIPOGRAFIA
                OpcionMenu.COLORES -> panel = Panel.COLORES
                OpcionMenu.CERRAR -> {
                    panel = Panel.NINGUNO
                    vm.cerrarDocumento()
                }
                OpcionMenu.ACERCA -> panel = Panel.ACERCA
                else -> Unit
            }
        }

        Column(modifier = Modifier.fillMaxSize().background(c.fondo)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(insetsDocumento)
            ) {
                when (estado) {
                    is EstadoLector.Cargando ->
                        Text("Cargando…", color = c.texto, modifier = Modifier.align(Alignment.Center))
                    is EstadoLector.Listo -> {
                        val inicial = remember(estado.documento) { vm.posicionActual() }
                        val estilo = EstiloLectura(prefs.tamano.toFloat(), familiaDe(prefs.fuente), c.texto)
                        VistaDocumento(estado.documento, inicial, estilo) { bloque, fraccion ->
                            vm.actualizarPosicion(bloque, fraccion)
                        }
                    }
                }

                if (panel != Panel.NINGUNO) {
                    // Capa transparente: tocar fuera de un panel lo cierra.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { panel = Panel.NINGUNO }
                    )
                    val abajo = Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth()
                    when (panel) {
                        Panel.MENU -> PanelMenu(
                            c = c,
                            alElegir = { opcion -> elegir(opcion) },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).fillMaxWidth(0.72f)
                        )
                        Panel.ABRIR -> PanelAbrir(
                            c = c,
                            recientes = vm.recientes,
                            alExaminar = {
                                panel = Panel.NINGUNO
                                selector.launch(arrayOf("*/*"))
                            },
                            alAbrir = { registro ->
                                panel = Panel.NINGUNO
                                vm.abrirReciente(registro)
                            },
                            alQuitar = { registro -> vm.quitarReciente(registro) },
                            modifier = abajo
                        )
                        Panel.TIPOGRAFIA -> PanelTipografia(
                            c = c,
                            p = prefs,
                            alTamano = { vm.cambiarTamano(it) },
                            alFuente = { vm.cambiarFuente(it) },
                            modifier = abajo
                        )
                        Panel.COLORES -> PanelColores(
                            c = c,
                            alTexto = { vm.aplicarColorTexto(it) },
                            alFondo = { vm.aplicarColorFondo(it) },
                            alModoOscuro = { vm.modoOscuro() },
                            alModoClaro = { vm.modoClaro() },
                            modifier = abajo
                        )
                        Panel.ACERCA -> PanelAcerca(
                            c = c,
                            alLicencias = { panel = Panel.LICENCIAS },
                            modifier = abajo
                        )
                        Panel.LICENCIAS -> PanelLicencias(c = c, modifier = abajo)
                        Panel.NINGUNO -> Unit
                    }
                }
            }

            if (mensaje != null) {
                MensajeError(mensaje, c) { vm.descartarMensaje() }
            }

            BarraInferior(c) {
                // Tocar el menú con otro panel abierto cierra ese panel y abre el menú;
                // tocarlo con el menú abierto lo cierra.
                panel = if (panel == Panel.MENU) Panel.NINGUNO else Panel.MENU
            }
        }
    }
}

// ---------------------------------------------------------------------
// Íconos de la barra de estado y de navegación: claros u oscuros según
// el color de fondo elegido (si no, podrían volverse invisibles).
// ---------------------------------------------------------------------
@Composable
private fun AjustarBarrasDelSistema(c: ColoresUi) {
    val vista = LocalView.current
    if (vista.isInEditMode) return
    SideEffect {
        val ventana = vista.context.buscarActividad()?.window
        if (ventana != null) {
            val control = WindowCompat.getInsetsController(ventana, vista)
            control.isAppearanceLightStatusBars = Tema.esClaro(c.fondoArgb)
            control.isAppearanceLightNavigationBars = Tema.esClaro(c.barraArgb)
            if (Build.VERSION.SDK_INT >= 29) {
                ventana.isNavigationBarContrastEnforced = false
            }
        }
    }
}

private fun Context.buscarActividad(): Activity? {
    var actual: Context? = this
    while (actual is ContextWrapper) {
        if (actual is Activity) return actual
        actual = actual.baseContext
    }
    return null
}
