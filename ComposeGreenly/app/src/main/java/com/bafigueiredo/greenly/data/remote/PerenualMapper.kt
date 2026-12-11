package com.bafigueiredo.greenly.data.remote

import com.bafigueiredo.greenly.domain.Cuidado
import com.bafigueiredo.greenly.domain.DetalhesPlantaInfo
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/*
 * DTO -> modelo de domínio. Aqui também traduzimos o vocabulário da API (inglês) para o
 * português do app. A descrição da espécie continua no idioma original da API.
 */

// ---------------------------------------------------------------- leitura tolerante de JSON

/** O plano gratuito troca alguns campos/imagens por avisos de "upgrade": tratamos como ausentes. */
internal fun String.ehAvisoDoPlano(): Boolean =
    contains("upgrade plans", ignoreCase = true) ||
            contains("upgrade_access", ignoreCase = true) ||
            contains("subscription-api-pricing", ignoreCase = true)

internal fun String?.limpo(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() && !it.ehAvisoDoPlano() }

internal fun JsonElement?.comoTexto(): String? =
    (this as? JsonPrimitive)?.contentOrNull.limpo()

internal fun JsonElement?.comoListaDeTextos(): List<String> = when (this) {
    is JsonArray -> mapNotNull { it.comoTexto() }
    is JsonPrimitive -> listOfNotNull(comoTexto())
    else -> emptyList()
}

internal fun JsonElement?.comoBoolean(): Boolean? =
    (this as? JsonPrimitive)?.booleanOrNull

/** Escolhe a melhor URL de imagem disponível, ignorando o placeholder "upgrade_access". */
internal fun JsonElement?.urlDaImagem(): String? {
    val objeto = this as? JsonObject ?: return null
    return listOf("regular_url", "medium_url", "small_url", "original_url")
        .firstNotNullOfOrNull { objeto[it].comoTexto() }
        ?.takeIf { it.startsWith("http") }
}

// ---------------------------------------------------------------- mapeamento principal

internal fun EspecieResumoDto.paraResumo(): PlantaResumo? {
    val cientifico = nomeCientifico.comoListaDeTextos().firstOrNull() ?: genus.limpo().orEmpty()
    val nome = nomeExibicao(nomeComum, cientifico)
    if (nome.isBlank()) return null
    return PlantaResumo(
        perenualId = id,
        nome = nome,
        nomeCientifico = cientifico.ifBlank { nome },
        imagemUrl = imagemPadrao.urlDaImagem()
    )
}

internal fun EspecieDetalhesDto.paraPlanta(idSolicitado: Int): Planta {
    val perenualId = id ?: idSolicitado
    val cientifico = nomeCientifico.comoListaDeTextos().firstOrNull() ?: genus.limpo().orEmpty()
    val nome = nomeExibicao(nomeComum, cientifico).ifBlank { "Planta $perenualId" }

    val luz = sunlight.comoListaDeTextos().map { traduzirLuz(it) }.distinct()
    val rotuloRega = rotuloDeRega(watering)

    val tags = listOfNotNull(
        traduzirTipo(type) ?: traduzirCiclo(cycle),
        luz.firstOrNull(),
        rotuloRega?.let { "Rega ${it.lowercase(PT_BR)}" }
    ).distinct()

    return Planta(
        id = Planta.idDoCatalogo(perenualId),
        perenualId = perenualId,
        nome = nome,
        nomeCientifico = cientifico.ifBlank { nome },
        imagem = imagemPadrao.urlDaImagem()?.let { ImagemPlanta.Remota(it) } ?: ImagemPlanta.Nenhuma,
        local = null,
        tags = tags,
        descricao = description.limpo(),
        detalhes = DetalhesPlantaInfo(
            familia = family.limpo(),
            origem = origin.comoListaDeTextos().takeIf { it.isNotEmpty() }?.joinToString(", "),
            tipo = traduzirTipo(type) ?: traduzirCiclo(cycle),
            porte = formatarPorte(dimensions),
            luminosidade = luz.takeIf { it.isNotEmpty() }?.joinToString(" / "),
            rega = rotuloRega,
            dificuldade = traduzirDificuldade(nivelCuidado),
            toxicidade = descreverToxicidade(toxicaParaHumanos.comoBoolean(), toxicaParaPets.comoBoolean())
        ),
        rega = Cuidado(intervaloDeRegaHoras(watering, benchmarkRega)),
        adubacao = Cuidado(Planta.INTERVALO_ADUBACAO_PADRAO_HORAS)
    )
}

// ---------------------------------------------------------------- intervalos e formatação

/**
 * Intervalo de rega: usa o "benchmark" da API (ex.: "5-7 days" -> média de 6 dias) quando existe;
 * senão, deriva da categoria (frequent/average/minimum/none); senão, 7 dias.
 */
internal fun intervaloDeRegaHoras(categoria: String?, benchmark: JsonElement?): Long {
    val objeto = benchmark as? JsonObject
    val valor = objeto?.get("value").comoTexto()
    val unidade = objeto?.get("unit").comoTexto()?.lowercase()

    val numeros = Regex("\\d+").findAll(valor.orEmpty()).map { it.value.toInt() }.toList()
    if (numeros.isNotEmpty() && unidade != null) {
        val media = numeros.average()
        val dias = when {
            unidade.startsWith("day") -> media
            unidade.startsWith("week") -> media * 7
            else -> -1.0
        }
        if (dias > 0) return (dias * 24).toLong().coerceIn(12L, 90L * 24)
    }

    val dias = when (categoria?.trim()?.lowercase()) {
        "frequent" -> 3L
        "average" -> 7L
        "minimum" -> 14L
        "none" -> 30L
        else -> return Planta.INTERVALO_REGA_PADRAO_HORAS
    }
    return dias * 24
}

internal fun formatarPorte(dimensions: JsonElement?): String? {
    val objeto = dimensions as? JsonObject ?: return null
    val minimo = objeto["min_value"].comoTexto()?.toDoubleOrNull()
    val maximo = objeto["max_value"].comoTexto()?.toDoubleOrNull() ?: minimo ?: return null
    val unidade = objeto["unit"].comoTexto()?.lowercase() ?: "feet"

    val centimetrosPorUnidade = when {
        unidade.startsWith("feet") || unidade.startsWith("foot") || unidade == "ft" -> 30.48
        unidade.startsWith("meter") -> 100.0
        unidade.startsWith("inch") -> 2.54
        unidade.startsWith("cm") || unidade.startsWith("centi") -> 1.0
        else -> return null
    }

    val menor = formatarMedida((minimo ?: maximo) * centimetrosPorUnidade)
    val maior = formatarMedida(maximo * centimetrosPorUnidade)
    return if (menor == maior) maior else "$menor a $maior"
}

private fun formatarMedida(centimetros: Double): String =
    if (centimetros >= 100) String.format(PT_BR, "%.1f m", centimetros / 100)
    else "${centimetros.roundToInt()} cm"

internal fun descreverToxicidade(humanos: Boolean?, pets: Boolean?): String? = when {
    humanos == true && pets == true -> "Tóxica para pessoas e pets"
    pets == true -> "Tóxica para pets"
    humanos == true -> "Tóxica para pessoas"
    humanos == false && pets == false -> "Não tóxica"
    else -> null
}

// ---------------------------------------------------------------- tradução de vocabulário

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

private fun String.capitalizarPalavras(): String =
    trim().split(' ').filter { it.isNotEmpty() }.joinToString(" ") { palavra ->
        palavra.lowercase().replaceFirstChar { it.uppercase() }
    }

internal fun nomeExibicao(comum: String?, cientifico: String): String =
    comum.limpo()?.capitalizarPalavras() ?: cientifico

internal fun traduzirLuz(bruto: String): String =
    when (bruto.lowercase().replace('_', ' ').replace('-', ' ').trim()) {
        "full sun" -> "Sol pleno"
        "part shade" -> "Meia sombra"
        "part sun", "part sun part shade" -> "Sol parcial"
        "sun part shade" -> "Sol e meia sombra"
        "filtered shade" -> "Sombra filtrada"
        "full shade", "deep shade" -> "Sombra"
        else -> bruto.trim().replaceFirstChar { it.uppercase() }
    }

internal fun rotuloDeRega(categoria: String?): String? = when (categoria?.trim()?.lowercase()) {
    "frequent" -> "Frequente"
    "average" -> "Média"
    "minimum" -> "Mínima"
    "none" -> "Quase nenhuma"
    else -> null
}

internal fun traduzirCiclo(ciclo: String?): String? = when (ciclo?.trim()?.lowercase()) {
    "perennial" -> "Perene"
    "annual" -> "Anual"
    "biennial", "biannual" -> "Bienal"
    else -> ciclo.limpo()
}

internal fun traduzirTipo(tipo: String?): String? = when (tipo?.trim()?.lowercase()) {
    null, "" -> null
    "tree" -> "Árvore"
    "shrub" -> "Arbusto"
    "vine" -> "Trepadeira"
    "herb" -> "Erva"
    "fern" -> "Samambaia"
    "palm" -> "Palmeira"
    "grass" -> "Gramínea"
    "succulent" -> "Suculenta"
    "cactus" -> "Cacto"
    "flower" -> "Flor"
    "bulb" -> "Bulbo"
    else -> tipo.limpo()?.replaceFirstChar { it.uppercase() }
}

internal fun traduzirDificuldade(nivel: String?): String? = when (nivel?.trim()?.lowercase()) {
    "low" -> "Fácil"
    "medium" -> "Moderada"
    "high" -> "Difícil"
    else -> null
}
