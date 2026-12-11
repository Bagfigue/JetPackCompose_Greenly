package com.bafigueiredo.greenly.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.ErroConsulta
import com.bafigueiredo.greenly.domain.ErroNomeLocal
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.domain.StatusPlanta

/*
 * Tradução de tipos de domínio em recursos de texto/imagem. Os ViewModels só conhecem tipos
 * (enum/sealed); quem sabe de strings e drawables é a UI.
 */

@StringRes
fun StatusPlanta.rotuloRes(): Int = when (this) {
    StatusPlanta.SAUDAVEL -> R.string.status_saudavel
    StatusPlanta.ATENCAO -> R.string.status_atencao
    StatusPlanta.CRITICO -> R.string.status_critico
}

@StringRes
fun ErroConsulta.mensagemRes(): Int = when (this) {
    ErroConsulta.VAZIA -> R.string.erro_consulta_vazia
    ErroConsulta.MUITO_CURTA -> R.string.erro_consulta_curta
    ErroConsulta.MUITO_LONGA -> R.string.erro_consulta_longa
}

@StringRes
fun ErroNomeLocal.mensagemRes(): Int = when (this) {
    ErroNomeLocal.VAZIO -> R.string.erro_local_vazio
    ErroNomeLocal.MUITO_CURTO -> R.string.erro_local_curto
    ErroNomeLocal.MUITO_LONGO -> R.string.erro_local_longo
    ErroNomeLocal.CARACTERES_INVALIDOS -> R.string.erro_local_invalido
    ErroNomeLocal.JA_EXISTE -> R.string.erro_local_existe
}

@StringRes
fun ErroPlantas.tituloRes(): Int = when (this) {
    is ErroPlantas.ChaveNaoConfigurada -> R.string.erro_chave_ausente_titulo
    is ErroPlantas.ChaveInvalida -> R.string.erro_chave_invalida_titulo
    is ErroPlantas.LimiteExcedido -> R.string.erro_limite_titulo
    is ErroPlantas.SemConexao -> R.string.erro_conexao_titulo
    is ErroPlantas.NaoEncontrado -> R.string.erro_nao_encontrado_titulo
    is ErroPlantas.Servidor -> R.string.erro_servidor_titulo
    is ErroPlantas.RespostaInvalida -> R.string.erro_resposta_titulo
}

@StringRes
fun ErroPlantas.mensagemRes(): Int = when (this) {
    is ErroPlantas.ChaveNaoConfigurada -> R.string.erro_chave_ausente_mensagem
    is ErroPlantas.ChaveInvalida -> R.string.erro_chave_invalida_mensagem
    is ErroPlantas.LimiteExcedido -> R.string.erro_limite_mensagem
    is ErroPlantas.SemConexao -> R.string.erro_conexao_mensagem
    is ErroPlantas.NaoEncontrado -> R.string.erro_nao_encontrado_mensagem
    is ErroPlantas.Servidor -> R.string.erro_servidor_mensagem
    is ErroPlantas.RespostaInvalida -> R.string.erro_resposta_mensagem
}

/** Tentar de novo só faz sentido quando o problema pode passar sozinho. */
fun ErroPlantas.podeTentarNovamente(): Boolean = when (this) {
    is ErroPlantas.ChaveNaoConfigurada,
    is ErroPlantas.ChaveInvalida,
    is ErroPlantas.LimiteExcedido,
    is ErroPlantas.NaoEncontrado -> false
    is ErroPlantas.SemConexao,
    is ErroPlantas.Servidor,
    is ErroPlantas.RespostaInvalida -> true
}

/** Fotos empacotadas no app (plantas de exemplo), resolvidas por chave. */
@DrawableRes
fun drawableDaSemente(chave: String): Int? = when (chave) {
    "samambaia" -> R.drawable.samambaia
    "costela_de_adao" -> R.drawable.costela_de_adao
    "gerbera" -> R.drawable.gerbera
    "lirio" -> R.drawable.lirio
    "violetas" -> R.drawable.violetas
    else -> null
}

fun String?.comoImagemRemota(): ImagemPlanta = this?.let { ImagemPlanta.Remota(it) } ?: ImagemPlanta.Nenhuma
