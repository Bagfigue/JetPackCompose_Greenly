package com.bafigueiredo.greenly.domain

import java.time.Duration
import java.time.LocalDateTime

enum class StatusPlanta { SAUDAVEL, ATENCAO, CRITICO }

/** Os dois cuidados recorrentes que o app acompanha. */
enum class TipoCuidado { REGA, ADUBACAO }

/** De onde vem a foto da planta. */
sealed interface ImagemPlanta {
    /** Foto da API (URL). */
    data class Remota(val url: String) : ImagemPlanta

    /** Foto empacotada no app (plantas de exemplo); [chave] é resolvida na camada de UI. */
    data class Local(val chave: String) : ImagemPlanta

    data object Nenhuma : ImagemPlanta
}

/**
 * Um cuidado recorrente (rega ou adubação). Imutável: "concluir" devolve uma CÓPIA.
 * [ultimoRegistro] null significa "nunca foi feito".
 */
data class Cuidado(
    val intervaloHoras: Long,
    val ultimoRegistro: LocalDateTime? = null,
    val lembreteAtivo: Boolean = false
) {
    init {
        require(intervaloHoras > 0) { "O intervalo deve ser maior que zero" }
    }

    fun proximoRegistro(): LocalDateTime? = ultimoRegistro?.plusHours(intervaloHoras)

    /** Tempo até o vencimento. Zero quando já venceu (ou nunca foi feito). */
    fun tempoRestante(agora: LocalDateTime = LocalDateTime.now()): Duration {
        val proximo = proximoRegistro() ?: return Duration.ZERO
        val restante = Duration.between(agora, proximo)
        return if (restante.isNegative) Duration.ZERO else restante
    }

    fun estaPendente(agora: LocalDateTime = LocalDateTime.now()): Boolean =
        tempoRestante(agora).isZero

    /** Quanto do intervalo já passou, de 0 a 100. */
    fun progresso(agora: LocalDateTime = LocalDateTime.now()): Int {
        val ultimo = ultimoRegistro ?: return 100
        val decorridoMin = Duration.between(ultimo, agora).toMinutes().toDouble()
        val totalMin = intervaloHoras * 60.0
        return ((decorridoMin / totalMin) * 100).toInt().coerceIn(0, 100)
    }

    /** "Concluído": reinicia a contagem a partir de [agora]. */
    fun registrar(agora: LocalDateTime = LocalDateTime.now()): Cuidado =
        copy(ultimoRegistro = agora)

    fun comLembrete(ativo: Boolean): Cuidado = copy(lembreteAtivo = ativo)
}

/** Informações da seção "Detalhes". Tudo opcional: só o que existir aparece na tela. */
data class DetalhesPlantaInfo(
    val familia: String? = null,
    val origem: String? = null,
    val tipo: String? = null,
    val porte: String? = null,
    val luminosidade: String? = null,
    val rega: String? = null,
    val dificuldade: String? = null,
    val toxicidade: String? = null
)

/**
 * Uma planta. [local] null significa que ela NÃO está na coleção do usuário
 * (é só uma espécie do catálogo); preenchido, ela está na coleção, naquele local.
 */
data class Planta(
    val id: String,
    val perenualId: Int? = null,
    val nome: String,
    val nomeCientifico: String,
    val imagem: ImagemPlanta = ImagemPlanta.Nenhuma,
    val local: String? = null,
    val tags: List<String> = emptyList(),
    val descricao: String? = null,
    val detalhes: DetalhesPlantaInfo = DetalhesPlantaInfo(),
    val rega: Cuidado,
    val adubacao: Cuidado
) {
    val naColecao: Boolean get() = local != null

    /** Gênero botânico (primeira palavra do nome científico), usado para achar plantas similares. */
    val genero: String get() = nomeCientifico.trim().substringBefore(' ')

    /**
     * Saudável: nenhum cuidado atrasado.
     * Atenção: rega OU adubação atrasada.
     * Crítico: rega E adubação atrasadas.
     */
    fun status(agora: LocalDateTime = LocalDateTime.now()): StatusPlanta = when {
        rega.estaPendente(agora) && adubacao.estaPendente(agora) -> StatusPlanta.CRITICO
        rega.estaPendente(agora) || adubacao.estaPendente(agora) -> StatusPlanta.ATENCAO
        else -> StatusPlanta.SAUDAVEL
    }

    fun cuidado(tipo: TipoCuidado): Cuidado = when (tipo) {
        TipoCuidado.REGA -> rega
        TipoCuidado.ADUBACAO -> adubacao
    }

    fun comCuidado(tipo: TipoCuidado, novo: Cuidado): Planta = when (tipo) {
        TipoCuidado.REGA -> copy(rega = novo)
        TipoCuidado.ADUBACAO -> copy(adubacao = novo)
    }

    /** Coloca a planta na coleção: define o local e começa as duas contagens do zero. */
    fun adicionarA(novoLocal: String, agora: LocalDateTime = LocalDateTime.now()): Planta = copy(
        local = novoLocal,
        rega = rega.registrar(agora).comLembrete(false),
        adubacao = adubacao.registrar(agora).comLembrete(false)
    )

    /** Tira a planta da coleção e apaga o acompanhamento (contagens e lembretes). */
    fun removerDaColecao(): Planta = copy(
        local = null,
        rega = rega.copy(ultimoRegistro = null, lembreteAtivo = false),
        adubacao = adubacao.copy(ultimoRegistro = null, lembreteAtivo = false)
    )

    companion object {
        const val INTERVALO_REGA_PADRAO_HORAS = 7L * 24
        const val INTERVALO_ADUBACAO_PADRAO_HORAS = 30L * 24

        fun idDoCatalogo(perenualId: Int): String = "perenual-$perenualId"

        /** Extrai o id numérico do Perenual de um id como "perenual-123" (null se não for dele). */
        fun perenualIdDe(id: String): Int? =
            if (id.startsWith("perenual-")) id.removePrefix("perenual-").toIntOrNull() else null
    }
}

/** Item de uma lista de resultados (busca ou similares): dados leves, sem cuidados. */
data class PlantaResumo(
    val perenualId: Int,
    val nome: String,
    val nomeCientifico: String,
    val imagemUrl: String?
) {
    val id: String get() = Planta.idDoCatalogo(perenualId)

    /** Planta básica (intervalos padrão) para quando não foi possível buscar os detalhes. */
    fun paraPlantaBasica(): Planta = Planta(
        id = id,
        perenualId = perenualId,
        nome = nome,
        nomeCientifico = nomeCientifico,
        imagem = imagemUrl?.let { ImagemPlanta.Remota(it) } ?: ImagemPlanta.Nenhuma,
        rega = Cuidado(Planta.INTERVALO_REGA_PADRAO_HORAS),
        adubacao = Cuidado(Planta.INTERVALO_ADUBACAO_PADRAO_HORAS)
    )
}
