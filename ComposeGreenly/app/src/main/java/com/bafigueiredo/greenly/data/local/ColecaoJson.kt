package com.bafigueiredo.greenly.data.local

import com.bafigueiredo.greenly.domain.Cuidado
import com.bafigueiredo.greenly.domain.DetalhesPlantaInfo
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.domain.Planta
import java.time.LocalDateTime
import kotlinx.serialization.Serializable

/*
 * Modelos de ARMAZENAMENTO (o que vai para o disco em JSON). Ficam separados do domínio para
 * que mudanças na interface/regra de negócio não quebrem os dados já salvos: todos os campos
 * novos devem ter valor padrão.
 */

@Serializable
internal data class CuidadoEntity(
    val intervaloHoras: Long,
    val ultimoRegistro: String? = null,
    val lembreteAtivo: Boolean = false
)

@Serializable
internal data class DetalhesEntity(
    val familia: String? = null,
    val origem: String? = null,
    val tipo: String? = null,
    val porte: String? = null,
    val luminosidade: String? = null,
    val rega: String? = null,
    val dificuldade: String? = null,
    val toxicidade: String? = null
)

@Serializable
internal data class PlantaEntity(
    val id: String,
    val perenualId: Int? = null,
    val nome: String,
    val nomeCientifico: String,
    val imagemUrl: String? = null,
    val imagemLocal: String? = null,
    val local: String? = null,
    val tags: List<String> = emptyList(),
    val descricao: String? = null,
    val detalhes: DetalhesEntity = DetalhesEntity(),
    val rega: CuidadoEntity,
    val adubacao: CuidadoEntity
)

@Serializable
internal data class ColecaoArmazenada(val plantas: List<PlantaEntity> = emptyList())

@Serializable
internal data class EntradaCache(val planta: PlantaEntity, val salvoEmMs: Long)

@Serializable
internal data class CacheArmazenado(val entradas: List<EntradaCache> = emptyList())

// ------------------------------------------------------------------ domínio -> armazenamento

internal fun Cuidado.paraEntity() = CuidadoEntity(
    intervaloHoras = intervaloHoras,
    ultimoRegistro = ultimoRegistro?.toString(),
    lembreteAtivo = lembreteAtivo
)

internal fun Planta.paraEntity() = PlantaEntity(
    id = id,
    perenualId = perenualId,
    nome = nome,
    nomeCientifico = nomeCientifico,
    imagemUrl = (imagem as? ImagemPlanta.Remota)?.url,
    imagemLocal = (imagem as? ImagemPlanta.Local)?.chave,
    local = local,
    tags = tags,
    descricao = descricao,
    detalhes = DetalhesEntity(
        familia = detalhes.familia,
        origem = detalhes.origem,
        tipo = detalhes.tipo,
        porte = detalhes.porte,
        luminosidade = detalhes.luminosidade,
        rega = detalhes.rega,
        dificuldade = detalhes.dificuldade,
        toxicidade = detalhes.toxicidade
    ),
    rega = rega.paraEntity(),
    adubacao = adubacao.paraEntity()
)

// ------------------------------------------------------------------ armazenamento -> domínio

internal fun CuidadoEntity.paraDominio(): Cuidado {
    // Data corrompida vira "nunca feito" em vez de derrubar o app.
    val data = ultimoRegistro?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
    return Cuidado(
        intervaloHoras = intervaloHoras.coerceAtLeast(1),
        ultimoRegistro = data,
        lembreteAtivo = lembreteAtivo
    )
}

internal fun PlantaEntity.paraDominio() = Planta(
    id = id,
    perenualId = perenualId,
    nome = nome,
    nomeCientifico = nomeCientifico,
    imagem = when {
        imagemUrl != null -> ImagemPlanta.Remota(imagemUrl)
        imagemLocal != null -> ImagemPlanta.Local(imagemLocal)
        else -> ImagemPlanta.Nenhuma
    },
    local = local,
    tags = tags,
    descricao = descricao,
    detalhes = DetalhesPlantaInfo(
        familia = detalhes.familia,
        origem = detalhes.origem,
        tipo = detalhes.tipo,
        porte = detalhes.porte,
        luminosidade = detalhes.luminosidade,
        rega = detalhes.rega,
        dificuldade = detalhes.dificuldade,
        toxicidade = detalhes.toxicidade
    ),
    rega = rega.paraDominio(),
    adubacao = adubacao.paraDominio()
)
