package com.edgarleyvagzz.lectormd

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgarleyvagzz.lectormd.nucleo.Fuente
import com.edgarleyvagzz.lectormd.nucleo.Paleta
import com.edgarleyvagzz.lectormd.nucleo.Preferencias
import com.edgarleyvagzz.lectormd.nucleo.RegistroDocumento
import kotlin.math.roundToInt

// =====================================================================
// === MÓDULO: PANELES, MENÚ Y BARRA INFERIOR ==========================
// Todo lo que aparece sobre el documento: barra, menú principal y los
// paneles de abrir, tipografía, colores y "Acerca de".
// =====================================================================

enum class Panel { NINGUNO, MENU, ABRIR, TIPOGRAFIA, COLORES, ACERCA, LICENCIAS }

/** Opciones del menú principal, en el orden definido. [activa] = false se muestra atenuada. */
enum class OpcionMenu(val etiqueta: String, val icono: Int, val activa: Boolean) {
    ABRIR("Abrir documento", R.drawable.ic_carpeta, true),
    TIPOGRAFIA("Ajustar tipografía", R.drawable.ic_tipografia, true),
    COLORES("Ajustar colores", R.drawable.ic_paleta, true),
    INICIAR_LECTURA("Iniciar lectura", R.drawable.ic_hablar, false),   // Etapa 2
    INDICE("Mostrar índice", R.drawable.ic_indice, false),             // Etapa 3
    MARCADORES("Mostrar marcadores", R.drawable.ic_marcador, false),   // Etapa 3
    IMAGENES("Ver imágenes", R.drawable.ic_imagenes, false),           // Etapa 3
    CERRAR("Cerrar documento", R.drawable.ic_cerrar_documento, true),
    ACERCA("Acerca de", R.drawable.ic_acerca, true)
}

// ---------------------------------------------------------------------
// Barra inferior: lupa (izquierda, aún sin función), menú (centro).
// El botón de pausa/play (derecha) llegará con la voz, en la Etapa 2.
// ---------------------------------------------------------------------
@Composable
fun BarraInferior(c: ColoresUi, alMenu: () -> Unit) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.barra)
            .windowInsetsPadding(insets)
            .height(56.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lupa),
            contentDescription = "Buscar (próximamente)",
            tint = c.textoMenu,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 28.dp)
                .size(28.dp)
                .alpha(0.4f)
        )
        Icon(
            painter = painterResource(R.drawable.ic_menu),
            contentDescription = "Menú",
            tint = c.textoMenu,
            modifier = Modifier
                .align(Alignment.Center)
                .clip(CircleShape)
                .clickable(onClick = alMenu)
                .padding(12.dp)
                .size(32.dp)
        )
    }
}

@Composable
fun MensajeError(texto: String, c: ColoresUi, alCerrar: () -> Unit) {
    Text(
        text = "$texto  (toca para cerrar)",
        color = c.textoMenu,
        modifier = Modifier
            .fillMaxWidth()
            .background(c.barra)
            .border(BorderStroke(1.dp, Naranja))
            .clickable(onClick = alCerrar)
            .padding(12.dp)
    )
}

// ---------------------------------------------------------------------
// Contenedor común de los paneles (esquinas redondeadas, borde fino)
// ---------------------------------------------------------------------
@Composable
private fun PanelContenedor(c: ColoresUi, modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.pointerInput(Unit) { detectTapGestures { } },
        shape = RoundedCornerShape(14.dp),
        color = c.barra,
        contentColor = c.textoMenu,
        border = BorderStroke(1.dp, c.textoMenu.copy(alpha = 0.6f)),
        shadowElevation = 8.dp
    ) {
        Column(content = contenido)
    }
}

// ---------------------------------------------------------------------
// Menú principal
// ---------------------------------------------------------------------
@Composable
fun PanelMenu(c: ColoresUi, alElegir: (OpcionMenu) -> Unit, modifier: Modifier) {
    PanelContenedor(c, modifier) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            for (opcion in OpcionMenu.values()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (opcion.activa) 1f else 0.4f)
                        .clickable(enabled = opcion.activa) { alElegir(opcion) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(opcion.icono),
                        contentDescription = null,
                        tint = c.textoMenu,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(text = opcion.etiqueta, color = c.textoMenu, fontSize = 16.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Abrir documento: "Examinar archivos…" y la lista de recientes
// ---------------------------------------------------------------------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelAbrir(
    c: ColoresUi,
    recientes: List<RegistroDocumento>,
    alExaminar: () -> Unit,
    alAbrir: (RegistroDocumento) -> Unit,
    alQuitar: (RegistroDocumento) -> Unit,
    modifier: Modifier
) {
    PanelContenedor(c, modifier) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = alExaminar).padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_carpeta), null, tint = Azul, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Examinar archivos…", color = Azul, fontSize = 17.sp)
            }
            HorizontalDivider(color = c.textoMenu.copy(alpha = 0.4f))
            Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_reciente), null, tint = c.textoMenu, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Recientes.", color = c.textoMenu, fontSize = 14.sp)
            }
            if (recientes.isEmpty()) {
                Text(
                    text = "Aún no hay documentos recientes.",
                    color = c.textoMenu,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            for (registro in recientes) key(registro.huella) {
                var menuAbierto by remember { mutableStateOf(false) }
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = { alAbrir(registro) }, onLongClick = { menuAbierto = true })
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_documento), null,
                            tint = c.textoMenu, modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = registro.nombre,
                            color = c.textoMenu,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                        DropdownMenuItem(
                            text = { Text("Quitar de la lista", color = c.textoMenu) },
                            leadingIcon = {
                                Icon(painterResource(R.drawable.ic_papelera), null, tint = Naranja)
                            },
                            onClick = {
                                menuAbierto = false
                                alQuitar(registro)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Tipografía: tamaño (deslizador sin valor numérico) y tres familias
// ---------------------------------------------------------------------
@Composable
fun PanelTipografia(
    c: ColoresUi,
    p: Preferencias,
    alTamano: (Int) -> Unit,
    alFuente: (Fuente) -> Unit,
    modifier: Modifier
) {
    PanelContenedor(c, modifier) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A", color = c.textoMenu, fontSize = 14.sp, fontFamily = familiaDe(p.fuente))
                Slider(
                    value = p.tamano.toFloat(),
                    onValueChange = { alTamano(it.roundToInt()) },
                    valueRange = Ajustes.TAMANO_MIN_SP.toFloat()..Ajustes.TAMANO_MAX_SP.toFloat(),
                    steps = Ajustes.TAMANO_MAX_SP - Ajustes.TAMANO_MIN_SP - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = Azul,
                        activeTrackColor = Azul,
                        inactiveTrackColor = c.textoMenu.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Text("A", color = c.textoMenu, fontSize = 28.sp, fontFamily = familiaDe(p.fuente))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (fuente in Fuente.values()) {
                    val elegida = fuente == p.fuente
                    Text(
                        text = fuente.etiqueta,
                        color = if (elegida) Azul else c.textoMenu,
                        fontWeight = if (elegida) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = familiaDe(fuente),
                        fontSize = 17.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { alFuente(fuente) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Colores: elegir un círculo y aplicarlo al texto o al fondo
// ---------------------------------------------------------------------
@Composable
fun PanelColores(
    c: ColoresUi,
    alTexto: (Int) -> Unit,
    alFondo: (Int) -> Unit,
    alModoOscuro: () -> Unit,
    alModoClaro: () -> Unit,
    modifier: Modifier
) {
    var elegido by rememberSaveable { mutableStateOf<Int?>(null) }
    PanelContenedor(c, modifier) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { elegido?.let(alTexto) }) {
                    Text("Aplicar a texto", color = c.textoMenu, fontSize = 15.sp)
                }
                TextButton(onClick = { elegido?.let(alFondo) }) {
                    Text("Aplicar a fondo", color = c.textoMenu, fontSize = 15.sp)
                }
            }
            FilaColores(c, Paleta.OSCUROS, elegido) { elegido = it }
            Spacer(modifier = Modifier.height(12.dp))
            FilaColores(c, Paleta.CLAROS, elegido) { elegido = it }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = alModoOscuro) { Text("Modo oscuro", color = c.textoMenu, fontSize = 15.sp) }
                TextButton(onClick = alModoClaro) { Text("Modo claro", color = c.textoMenu, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
private fun FilaColores(c: ColoresUi, colores: List<Int>, elegido: Int?, alElegir: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (argb in colores) {
            val seleccionado = elegido == argb
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .border(
                        width = if (seleccionado) 4.dp else 1.dp,
                        color = if (seleccionado) Azul else c.textoMenu.copy(alpha = 0.6f),
                        shape = CircleShape
                    )
                    .padding(if (seleccionado) 4.dp else 1.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .clickable { alElegir(argb) }
            )
        }
    }
}

// ---------------------------------------------------------------------
// Acerca de y licencias
// ---------------------------------------------------------------------
@Composable
fun PanelAcerca(c: ColoresUi, alLicencias: () -> Unit, modifier: Modifier) {
    val contexto = LocalContext.current
    val version = remember { versionInstalada(contexto) }
    val huella = remember { huellaDeFirma(contexto) }
    PanelContenedor(c, modifier) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_acerca),
                contentDescription = null,
                tint = c.textoMenu,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text("Acerca de:", color = c.textoMenu, fontSize = 13.sp)
                Text("LectorMD", color = c.textoMenu, fontSize = 28.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Versión: $version", color = c.textoMenu, fontSize = 14.sp)
                // Autor y sitio web se escriben en Ajustes.kt (bloque ACERCA DE).
                if (Ajustes.AUTOR.isNotBlank()) {
                    Text("Autor: ${Ajustes.AUTOR}", color = c.textoMenu, fontSize = 14.sp)
                }
                if (Ajustes.SITIO_WEB.isNotBlank()) {
                    Text("Sitio web: ${Ajustes.SITIO_WEB}", color = c.textoMenu, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Firma (SHA-256):", color = c.textoMenu, fontSize = 11.sp)
                Text(huella, color = c.textoMenu, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                TextButton(onClick = alLicencias) {
                    Text("Licencias de terceros", color = Azul, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun PanelLicencias(c: ColoresUi, modifier: Modifier) {
    PanelContenedor(c, modifier) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Licencias de terceros", color = c.textoMenu, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            val lineas = listOf(
                "Kotlin, AndroidX y Jetpack Compose: Apache License 2.0.",
                "commonmark-java: licencia BSD de 2 cláusulas.",
                "Inter (tipografía Moderna): SIL Open Font License 1.1, © The Inter Project Authors.",
                "Merriweather (tipografía Elegante): SIL Open Font License 1.1, © The Merriweather Project Authors.",
                "JetBrains Mono (tipografía Consola): SIL Open Font License 1.1, © The JetBrains Mono Project Authors.",
                "El texto completo de las licencias de las tipografías viene dentro de la app (carpeta assets/licencias)."
            )
            for (linea in lineas) {
                Text(linea, color = c.textoMenu, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
    }
}
