package com.edgarleyvagzz.lectormd

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgarleyvagzz.lectormd.nucleo.Bloque
import com.edgarleyvagzz.lectormd.nucleo.Documento
import com.edgarleyvagzz.lectormd.nucleo.Posicion
import com.edgarleyvagzz.lectormd.nucleo.TipoBloque
import com.edgarleyvagzz.lectormd.nucleo.Tramo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

// =====================================================================
// === MÓDULO: VISTA DEL DOCUMENTO =====================================
// Lista perezosa de bloques con el estilo elegido por el usuario.
// Restaura la posición guardada y va informando la posición actual.
// =====================================================================
class EstiloLectura(val tamano: Float, val familia: FontFamily, val texto: Color)

@Composable
fun VistaDocumento(
    documento: Documento,
    inicial: Posicion,
    estilo: EstiloLectura,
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
                itemsIndexed(documento.bloques) { _, bloque -> VistaBloque(bloque, estilo) }
            }
        }
    }
}

@Composable
private fun VistaBloque(b: Bloque, estilo: EstiloLectura) {
    val suave = estilo.texto.copy(alpha = 0.12f)
    when (b.tipo) {
        TipoBloque.TITULO -> {
            val escala = when (b.nivel) {
                1 -> 1.7f
                2 -> 1.45f
                3 -> 1.25f
                else -> 1.1f
            }
            Texto(b, estilo, escala = escala, negrita = true, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
        }
        TipoBloque.PARRAFO ->
            Texto(b, estilo, modifier = Modifier.padding(bottom = 12.dp))
        TipoBloque.ITEM_LISTA ->
            Row(modifier = Modifier.padding(start = (b.nivel * 20).dp, bottom = 6.dp)) {
                Text(
                    text = b.marcador,
                    color = estilo.texto,
                    fontFamily = estilo.familia,
                    fontSize = estilo.tamano.sp,
                    lineHeight = (estilo.tamano * 1.5f).sp,
                    modifier = Modifier.width(28.dp)
                )
                Texto(b, estilo, modifier = Modifier.weight(1f))
            }
        TipoBloque.CITA ->
            Row(modifier = Modifier.height(IntrinsicSize.Min).padding(bottom = 12.dp)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(estilo.texto.copy(alpha = 0.5f))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Texto(b, estilo, modifier = Modifier.weight(1f))
            }
        TipoBloque.CODIGO ->
            Texto(
                b,
                estilo,
                escala = 0.9f,
                familia = FontFamily.Monospace,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(suave)
                    .padding(12.dp)
            )
        TipoBloque.TABLA_FILA ->
            Texto(
                b,
                estilo,
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(suave)
                    .padding(12.dp)
            )
        TipoBloque.SEPARADOR ->
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = estilo.texto.copy(alpha = 0.3f))
        TipoBloque.IMAGEN ->
            VistaImagen(b, estilo)
    }
}

@Composable
private fun Texto(
    b: Bloque,
    estilo: EstiloLectura,
    modifier: Modifier = Modifier,
    escala: Float = 1f,
    negrita: Boolean = false,
    familia: FontFamily? = null
) {
    val anotado = remember(b) { anotar(b.tramos) }
    Text(
        text = anotado,
        color = estilo.texto,
        fontSize = (estilo.tamano * escala).sp,
        lineHeight = (estilo.tamano * escala * 1.5f).sp,
        fontWeight = if (negrita) FontWeight.Bold else null,
        fontFamily = familia ?: estilo.familia,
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
private fun VistaImagen(b: Bloque, estilo: EstiloLectura) {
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
            color = estilo.texto,
            fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 24.dp)
        )
    }
}
