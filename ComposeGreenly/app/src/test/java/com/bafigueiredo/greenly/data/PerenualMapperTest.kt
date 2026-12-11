package com.bafigueiredo.greenly.data

import com.bafigueiredo.greenly.data.remote.EspecieDetalhesDto
import com.bafigueiredo.greenly.data.remote.EspeciesListaDto
import com.bafigueiredo.greenly.data.remote.intervaloDeRegaHoras
import com.bafigueiredo.greenly.data.remote.paraPlanta
import com.bafigueiredo.greenly.data.remote.paraResumo
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.domain.Planta
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testa a leitura de JSON REAL (com as irregularidades do Perenual) e o mapeamento para o domínio. */
class PerenualMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val aviso = "Upgrade Plans To Premium/Supreme - https://perenual.com/subscription-api-pricing. I'm sorry"

    @Test
    fun lista_ignoraCamposDesconhecidosEPlaceholderDeImagem() {
        val texto = """
            {"data":[
              {"id":1,"common_name":"european silver fir","scientific_name":["Abies alba"],"other_name":["x"],
               "cycle":"Perennial","default_image":{"license":45,"regular_url":"https://perenual.com/a/regular.jpg","thumbnail":"https://perenual.com/a/t.jpg"}},
              {"id":3001,"common_name":"Foo","scientific_name":["Bar baz"],
               "default_image":{"regular_url":"https://perenual.com/storage/image/upgrade_access.jpg"}},
              {"id":5,"common_name":null,"scientific_name":null,"default_image":null}
            ],"to":3,"per_page":30,"current_page":1,"last_page":1,"total":3}
        """.trimIndent()

        val itens = json.decodeFromString(EspeciesListaDto.serializer(), texto).data.mapNotNull { it.paraResumo() }

        assertEquals(2, itens.size)                         // o item sem nome é descartado
        assertEquals("European Silver Fir", itens[0].nome)
        assertEquals("https://perenual.com/a/regular.jpg", itens[0].imagemUrl)
        assertNull(itens[1].imagemUrl)                      // upgrade_access vira "sem foto"
    }

    @Test
    fun detalhes_mapeiaEPortuguesiza() {
        val texto = """
            {"id":155,"common_name":"monstera deliciosa","scientific_name":["Monstera deliciosa"],"family":"Araceae",
             "origin":["Mexico","Panama"],"type":"vine","cycle":"Perennial","watering":"Average",
             "watering_general_benchmark":{"value":"7-10","unit":"days"},
             "sunlight":["part shade","filtered shade"],"care_level":"Medium",
             "poisonous_to_pets":true,"poisonous_to_humans":true,"description":"Great plant.",
             "dimensions":{"type":"Height","min_value":3,"max_value":5,"unit":"feet"},
             "default_image":{"regular_url":"https://perenual.com/i.jpg"}}
        """.trimIndent()

        val p = json.decodeFromString(EspecieDetalhesDto.serializer(), texto).paraPlanta(155)

        assertEquals("perenual-155", p.id)
        assertEquals("Monstera Deliciosa", p.nome)
        assertEquals(listOf("Trepadeira", "Meia sombra", "Rega média"), p.tags)
        assertEquals("Mexico, Panama", p.detalhes.origem)
        assertEquals("Meia sombra / Sombra filtrada", p.detalhes.luminosidade)
        assertEquals("Moderada", p.detalhes.dificuldade)
        assertEquals("Tóxica para pessoas e pets", p.detalhes.toxicidade)
        assertEquals(204L, p.rega.intervaloHoras)           // média de 7-10 dias = 8,5 dias
        assertEquals(Planta.INTERVALO_ADUBACAO_PADRAO_HORAS, p.adubacao.intervaloHoras)
        assertEquals(ImagemPlanta.Remota("https://perenual.com/i.jpg"), p.imagem)
        assertTrue(!p.naColecao)
    }

    @Test
    fun detalhes_bloqueadosPeloPlanoGratuitoNaoQuebram() {
        val texto = """
            {"id":4000,"common_name":"Foo","scientific_name":"$aviso","family":"$aviso","description":"$aviso",
             "watering":"$aviso","sunlight":"$aviso","origin":"$aviso","poisonous_to_pets":"$aviso"}
        """.trimIndent()

        val p = json.decodeFromString(EspecieDetalhesDto.serializer(), texto).paraPlanta(4000)

        assertEquals("Foo", p.nome)
        assertNull(p.descricao)
        assertNull(p.detalhes.familia)
        assertNull(p.detalhes.toxicidade)
        assertTrue(p.tags.isEmpty())
        assertEquals(Planta.INTERVALO_REGA_PADRAO_HORAS, p.rega.intervaloHoras)
    }

    @Test
    fun intervaloDeRega_prioridade() {
        val bench = JsonObject(mapOf("value" to JsonPrimitive("5-7"), "unit" to JsonPrimitive("days")))
        assertEquals(6L * 24, intervaloDeRegaHoras("Frequent", bench))   // benchmark vence a categoria
        assertEquals(3L * 24, intervaloDeRegaHoras("Frequent", null))
        assertEquals(14L * 24, intervaloDeRegaHoras("Minimum", null))
        assertEquals(Planta.INTERVALO_REGA_PADRAO_HORAS, intervaloDeRegaHoras(null, null))
    }
}
