package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.ui.theme.TextoPrimario
import com.bafigueiredo.greenly.ui.theme.VerdeContador

/**
 * Foto da planta. Aceita foto remota (Coil, com placeholder e fallback de erro), foto empacotada
 * ou nenhuma foto. Passe [contentDescription] = null quando a imagem for apenas decorativa
 * (o texto ao lado já descreve o item).
 */
@Composable
fun ImagemDaPlanta(
    imagem: ImagemPlanta,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    when (imagem) {
        is ImagemPlanta.Remota -> SubcomposeAsyncImage(
            model = imagem.url,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            loading = { PlaceholderPlanta(Modifier.fillMaxSize()) },
            error = { PlaceholderPlanta(Modifier.fillMaxSize()) }
        )

        is ImagemPlanta.Local -> {
            val recurso = drawableDaSemente(imagem.chave)
            if (recurso != null) {
                Image(
                    painter = painterResource(recurso),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale
                )
            } else {
                PlaceholderPlanta(modifier)
            }
        }

        ImagemPlanta.Nenhuma -> PlaceholderPlanta(modifier)
    }
}

/** Fundo verde com uma folha: aparece enquanto a foto carrega, se falhar ou se não existir. */
@Composable
fun PlaceholderPlanta(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(VerdeContador),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plant),
            contentDescription = null,
            tint = TextoPrimario,
            modifier = Modifier.size(40.dp)
        )
    }
}
