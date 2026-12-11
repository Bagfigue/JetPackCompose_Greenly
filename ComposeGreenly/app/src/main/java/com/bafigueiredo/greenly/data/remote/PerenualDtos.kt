package com.bafigueiredo.greenly.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/*
 * DTOs = formato EXATO da resposta da API. A documentação do Perenual mostra JSON irregular
 * (o mesmo campo ora é texto, ora lista, ora uma mensagem de "faça upgrade do plano"), então
 * tudo que não é o `id` fica opcional e, quando o tipo varia, usa JsonElement e é lido por
 * funções tolerantes em PerenualMapper.kt. Assim um campo estranho não derruba a lista toda.
 */

@Serializable
data class EspeciesListaDto(
    val data: List<EspecieResumoDto> = emptyList(),
    val total: Int? = null
)

@Serializable
data class EspecieResumoDto(
    val id: Int,
    @SerialName("common_name") val nomeComum: String? = null,
    @SerialName("scientific_name") val nomeCientifico: JsonElement? = null,
    val genus: String? = null,
    @SerialName("default_image") val imagemPadrao: JsonElement? = null
)

@Serializable
data class EspecieDetalhesDto(
    val id: Int? = null,
    @SerialName("common_name") val nomeComum: String? = null,
    @SerialName("scientific_name") val nomeCientifico: JsonElement? = null,
    val genus: String? = null,
    val family: String? = null,
    val origin: JsonElement? = null,
    val type: String? = null,
    val dimensions: JsonElement? = null,
    val cycle: String? = null,
    val watering: String? = null,
    @SerialName("watering_general_benchmark") val benchmarkRega: JsonElement? = null,
    val sunlight: JsonElement? = null,
    @SerialName("care_level") val nivelCuidado: String? = null,
    @SerialName("poisonous_to_humans") val toxicaParaHumanos: JsonElement? = null,
    @SerialName("poisonous_to_pets") val toxicaParaPets: JsonElement? = null,
    val description: String? = null,
    @SerialName("default_image") val imagemPadrao: JsonElement? = null
)
