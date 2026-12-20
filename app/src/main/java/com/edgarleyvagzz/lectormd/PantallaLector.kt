package com.edgarleyvagzz.lectormd

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.edgarleyvagzz.lectormd.nucleo.Bloque
import com.edgarleyvagzz.lectormd.nucleo.Documento
import com.edgarleyvagzz.lectormd.nucleo.Posicion
import com.edgarleyvagzz.lectormd.nucleo.RegistroDocumento
import com.edgarleyvagzz.lectormd.nucleo.TipoBloque
import com.edgarleyvagzz.lectormd.nucleo.Tramo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

// =====================================================================
// === MÓDULO: PANTALLA PROVISIONAL (ETAPA 1B) =========================
// Lista de bloques + una barra inferior TEMPORAL con botones de prueba
// (Info, Recientes, Cerrar, Abrir). En la Etapa 1C se reemplaza por la
// barra, el menú y los paneles reales.
// =====================================================================
@Composable
fun PantallaLector(vm: LectorViewModel) {
    val esquema = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = esquema) {
        val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) vm.abrir(uri)
        }
        var verInfo by rememberSaveable { mutableStateOf(false) }
        var verRecientes by rememberSaveable { mutableStateOf(false) }
        val estado = vm.estado
        val mensaje = vm.mensaje

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (estado) {
                        is EstadoLector.Cargando ->
                            Text("Cargando…", modifier = Modifier.align(Alignment.Center))
                        is EstadoLector.Listo -> {
                            val inicial = remember(estado.documento) { vm.posicionActual() }
                            VistaDocumento(estado.documento, inicial) { bloque, fraccion ->
                                vm.actualizarPosicion(bloque, fraccion)
                            }
                        }
                    }
                }
                if (mensaje != null) {
                    MensajeError(mensaje) { vm.descartarMensaje() }
                }
                val nombre = if (estado is EstadoLector.Listo) estado.nombre else ""
                BarraTemporal(
                    nombre = nombre,
                    alInfo = { verInfo = true },
                    alRecientes = { verRecientes = true },
                    alCerrar = { vm.cerrarDocumento() },
                    alAbrir = { selector.launch(arrayOf("*/*")) }
                )
            }
        }

        if (verInfo) {
            DialogoInfo { verInfo = false }
        }
        if (verRecientes) {
            DialogoRecientes(
                recientes = vm.recientes,
                alAbrir = { registro ->
                    verRecientes = false
                    vm.abrirReciente(registro)
                },
                alQuitar = { registro -> vm.quitarReciente(registro) },
                alCerrar = { verRecientes = false }
            )
        }
    }
}

@Composable
private fun BarraTemporal(
    nombre: String,
    alInfo: () -> Unit,
    alRecientes: () -> Unit,
    alCerrar: () -> Unit,
    alAbrir: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 3.dp) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(
                text = nombre,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = alInfo) { Text("Info") }
                TextButton(onClick = alRecientes) { Text("Recientes") }
                TextButton(onClick = alCerrar) { Text("Cerrar") }
                Button(onClick = alAbrir) { Text("Abrir") }
            }
        }
    }
}

@Composable
private fun DialogoInfo(alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val huella = remember { huellaDeFirma(contexto) }
    val version = remember { versionInstalada(contexto) }
    AlertDialog(
        onDismissRequest = alCerrar,
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } },
        title = { Text("LectorMD") },
        text = {
            Column {
                Text("Versión $version")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Huella de la firma (SHA-256):", style = MaterialTheme.typography.bodySmall)
                Text(text = huella, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    )
}

@Composable
private fun DialogoRecientes(
    recientes: List<RegistroDocumento>,
    alAbrir: (RegistroDocumento) -> Unit,
    alQuitar: (RegistroDocumento) -> Unit,
    alCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } },
        title = { Text("Recientes") },
        text = {
            if (recientes.isEmpty()) {
                Text("Aún no hay documentos recientes.")
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    for (registro in recientes) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = registro.nombre,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { alAbrir(registro) }
                                    .padding(vertical = 10.dp)
                            )
                            TextButton(onClick = { alQuitar(registro) }) { Text("Quitar") }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun MensajeError(texto: String, alCerrar: () -> Unit) {
    Text(
        text = "$texto  (toca para cerrar)",
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable(onClick = alCerrar)
            .padding(12.dp)
    )
}

// ---------------------------------------------------------------------
// Lista de bloques (perezosa: solo se dibuja lo que se ve en pantalla).
// Restaura la posición guardada y va informando la posición actual.
// ---------------------------------------------------------------------
@Composable
private fun VistaDocumento(
    documento: Documento,
    inicial: Posicion,
    alCambiarPosicion: (Int, Float) -> Unit
) {
    key(documento) {
        val indiceInicial = inicial.bloque.coerceIn(0, maxOf(documento.bloques.size - 1, 0))
        val lista = rememberLazyListState(initialFirstVisibleItemIndex = indiceInicial)
        var restaurado by remember { mutableStateOf(false) }

        // 1) Colocar el scroll donde se quedó (ya con las alturas reales).
        LaunchedEffect(documento) {
            if (indiceInicial > 0 || inicial.fraccion > 0f) {
                val alto = snapshotFlow {
                    lista.layoutInfo.visibleItemsInfo.firstOrNull { it.index == indiceInicial }?.size
                }.filterNotNull().first()
                lista.scrollToItem(indiceInicial, (inicial.fraccion * alto).toInt())
            }
            restaurado = true
        }

        // 2) Informar la posición mientras se hace scroll (solo cuando ya se restauró).
        LaunchedEffect(documento) {
            snapshotFlow {
                val primero = lista.layoutInfo.visibleItemsInfo.firstOrNull()
                Triple(lista.firstVisibleItemIndex, lista.firstVisibleItemScrollOffset, primero?.size ?: 0)
            }.collect { (indice, desplazamiento, alto) ->
                if (restaurado) {
                    val fraccion = if (alto > 0) (desplazamiento.toFloat() / alto).coerceIn(0f, 1f) else 0f
                    alCambiarPosicion(indice, fraccion)
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = lista,
                modifier = Modifier.widthIn(max = Ajustes.ANCHO_MAX_COLUMNA_DP.dp).fillMaxWidth().fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
            ) {
                itemsIndexed(documento.bloques) { _, bloque -> VistaBloque(bloque) }
            }
        }
    }
}

private val TAMANO = Ajustes.TAMANO_TEXTO_INICIAL_SP

@Composable
private fun VistaBloque(b: Bloque) {
    when (b.tipo) {
        TipoBloque.TITULO -> {
            val escala = when (b.nivel) {
                1 -> 1.7f
                2 -> 1.45f
                3 -> 1.25f
                else -> 1.1f
            }
            Texto(b, escala = escala, negrita = true, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
        }
        TipoBloque.PARRAFO ->
            Texto(b, modifier = Modifier.padding(bottom = 12.dp))
        TipoBloque.ITEM_LISTA ->
            Row(modifier = Modifier.padding(start = (b.nivel * 20).dp, bottom = 6.dp)) {
                Text(
                    text = b.marcador,
                    fontSize = TAMANO.sp,
                    lineHeight = (TAMANO * 1.5f).sp,
                    modifier = Modifier.width(28.dp)
                )
                Texto(b, modifier = Modifier.weight(1f))
            }
        TipoBloque.CITA ->
            Row(modifier = Modifier.height(IntrinsicSize.Min).padding(bottom = 12.dp)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outline)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Texto(b, modifier = Modifier.weight(1f))
            }
        TipoBloque.CODIGO ->
            Texto(
                b,
                escala = 0.9f,
                familia = FontFamily.Monospace,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp)
            )
        TipoBloque.TABLA_FILA ->
            Texto(
                b,
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp)
            )
        TipoBloque.SEPARADOR ->
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        TipoBloque.IMAGEN ->
            VistaImagen(b)
    }
}

@Composable
private fun Texto(
    b: Bloque,
    modifier: Modifier = Modifier,
    escala: Float = 1f,
    negrita: Boolean = false,
    familia: FontFamily? = null
) {
    val anotado = remember(b) { anotar(b.tramos) }
    Text(
        text = anotado,
        fontSize = (TAMANO * escala).sp,
        lineHeight = (TAMANO * escala * 1.5f).sp,
        fontWeight = if (negrita) FontWeight.Bold else null,
        fontFamily = familia,
        modifier = modifier
    )
}

private fun anotar(tramos: List<Tramo>): AnnotatedString = buildAnnotatedString {
    for (t in tramos) {
        val estilo = SpanStyle(
            fontWeight = if (t.negrita) FontWeight.Bold else null,
            fontStyle = if (t.cursiva) FontStyle.Italic else null,
            fontFamily = if (t.codigo) FontFamily.Monospace else null
        )
        withStyle(estilo) { append(t.texto) }
    }
}

@Composable
private fun VistaImagen(b: Bloque) {
    val bytes = b.imagen ?: return
    val resultado by produceState<Pair<Boolean, ImageBitmap?>>(Pair(false, null), bytes) {
        val mapa = withContext(Dispatchers.Default) {
            decodificarReducida(bytes, Ajustes.ANCHO_MAX_IMAGEN_PX)?.asImageBitmap()
        }
        value = Pair(true, mapa)
    }
    val mapa = resultado.second
    if (mapa != null) {
        Image(
            bitmap = mapa,
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    } else {
        Text(
            text = if (resultado.first) "[Imagen no válida]" else "Cargando imagen…",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(vertical = 24.dp)
        )
    }
}
