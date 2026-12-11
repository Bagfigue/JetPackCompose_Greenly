package com.bafigueiredo.greenly.domain

import java.time.LocalDateTime

/**
 * Plantas de exemplo, criadas só na PRIMEIRA execução, para o app não abrir vazio
 * (e poder ser demonstrado sem internet). Podem ser removidas normalmente pelo usuário.
 */
object PlantasSemente {

    fun criar(agora: LocalDateTime): List<Planta> {
        fun dias(d: Long) = agora.minusDays(d)
        val adubacao = 30L * 24

        return listOf(
            Planta(
                id = "samambaia",
                nome = "Samambaia",
                nomeCientifico = "Nephrolepis exaltata",
                imagem = ImagemPlanta.Local("samambaia"),
                local = "Sala",
                tags = listOf("Folhagem", "Luz indireta", "Alta umidade"),
                descricao = "A samambaia é uma planta de folhagem muito popular. Suas folhas longas e " +
                        "delicadas dão um aspecto exuberante ao ambiente. Prefere locais com luz " +
                        "indireta e boa umidade.",
                detalhes = DetalhesPlantaInfo(
                    familia = "Nephrolepidaceae", origem = "América Tropical", tipo = "Folhagem",
                    porte = "Médio", luminosidade = "Luz indireta", rega = "Frequente", dificuldade = "Fácil"
                ),
                rega = Cuidado(7 * 24, dias(4)),
                adubacao = Cuidado(adubacao, dias(15))
            ),
            Planta(
                id = "costela-de-adao",
                nome = "Costela-de-Adão",
                nomeCientifico = "Monstera deliciosa",
                imagem = ImagemPlanta.Local("costela_de_adao"),
                local = "Sala",
                tags = listOf("Folhagem", "Luz indireta", "Média"),
                descricao = "A Costela-de-Adão é uma planta tropical conhecida por suas folhas grandes e " +
                        "recortadas. Prefere ambientes com boa luminosidade indireta e umidade.",
                detalhes = DetalhesPlantaInfo(
                    familia = "Araceae", origem = "América Central", tipo = "Folhagem",
                    porte = "Grande", luminosidade = "Luz indireta", rega = "Média", dificuldade = "Fácil"
                ),
                rega = Cuidado(7 * 24, dias(2)),
                adubacao = Cuidado(adubacao, dias(10))
            ),
            Planta(
                id = "gerbera",
                nome = "Gérbera",
                nomeCientifico = "Gerbera jamesonii",
                imagem = ImagemPlanta.Local("gerbera"),
                local = "Sala",
                tags = listOf("Flor", "Luz indireta", "Média"),
                descricao = "A Gérbera é uma planta ornamental conhecida por suas flores coloridas. Gosta " +
                        "de ambientes iluminados e de solo bem drenado.",
                detalhes = DetalhesPlantaInfo(
                    familia = "Asteraceae", origem = "África do Sul", tipo = "Flor",
                    porte = "Médio", luminosidade = "Luz indireta", rega = "Média", dificuldade = "Moderada"
                ),
                // Rega vencida hoje -> ATENÇÃO
                rega = Cuidado(5 * 24, dias(5)),
                adubacao = Cuidado(adubacao, dias(20))
            ),
            Planta(
                id = "lirio",
                nome = "Lírio",
                nomeCientifico = "Lilium",
                imagem = ImagemPlanta.Local("lirio"),
                local = "Quarto",
                tags = listOf("Flor", "Luz indireta", "Média"),
                descricao = "O Lírio é uma planta ornamental de flores marcantes. Prefere ambientes bem " +
                        "iluminados, mas protegidos do sol direto.",
                detalhes = DetalhesPlantaInfo(
                    familia = "Liliaceae", origem = "Ásia e Europa", tipo = "Flor",
                    porte = "Médio", luminosidade = "Luz indireta", rega = "Média", dificuldade = "Moderada"
                ),
                // Rega E adubação vencidas -> CRÍTICO (para demonstrar os três estados)
                rega = Cuidado(6 * 24, dias(8)),
                adubacao = Cuidado(adubacao, dias(31))
            ),
            Planta(
                id = "violetas",
                nome = "Violetas",
                nomeCientifico = "Saintpaulia ionantha",
                imagem = ImagemPlanta.Local("violetas"),
                local = "Quarto",
                tags = listOf("Flor", "Luz indireta", "Média"),
                descricao = "As violetas são plantas pequenas e delicadas, muito usadas na decoração de " +
                        "ambientes internos. Preferem luz indireta e regas moderadas.",
                detalhes = DetalhesPlantaInfo(
                    familia = "Gesneriaceae", origem = "África Oriental", tipo = "Flor",
                    porte = "Pequeno", luminosidade = "Luz indireta", rega = "Média", dificuldade = "Fácil"
                ),
                rega = Cuidado(5 * 24, dias(1)),
                adubacao = Cuidado(adubacao, dias(8))
            )
        )
    }
}
