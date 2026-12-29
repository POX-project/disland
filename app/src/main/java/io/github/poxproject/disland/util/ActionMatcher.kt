/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.util

import io.github.poxproject.disland.model.IslandNotificationAction

/**
 * Finds the notification action behind an island button. Titles come from other apps in the
 * device language, so each group lists the common translations.
 */
object ActionMatcher {
    val ANSWER = listOf(
        "answer", "accept", "receive", "contestar", "responder", "atender", "aceitar", "aceptar",
        "répondre", "repondre", "accepter", "annehmen", "rispondi", "accetta",
        "接听", "接聽", "接受", "応答", "ответить", "принять", "받기", "उत्तर"
    )

    val DECLINE = listOf(
        "decline", "reject", "hang up", "hangup", "end call", "end", "ignore", "cancel", "disconnect",
        "recusar", "rejeitar", "desligar", "encerrar", "rechazar", "colgar", "finalizar",
        "refuser", "raccrocher", "ablehnen", "auflegen", "rifiuta", "termina",
        "拒绝", "拒接", "拒絕", "挂断", "掛斷", "结束", "拒否", "切断",
        "отклонить", "завершить", "거절", "종료", "अस्वीकार"
    )

    /** Actions after which the notification is no longer wanted. */
    private val TERMINAL = listOf(
        "cancel", "stop", "end", "exit", "quit", "finish", "dismiss", "close", "discard", "delete",
        "turn off", "disable",
        "cancelar", "parar", "encerrar", "sair", "fechar", "descartar", "excluir", "desativar",
        "取消", "停止", "退出", "结束", "关闭", "删除"
    )

    /** Keywords are tried in order, so the most specific ones win over the position in the list. */
    fun find(
        actions: List<IslandNotificationAction>,
        keywords: List<String>
    ): IslandNotificationAction? = keywords.firstNotNullOfOrNull { keyword ->
        actions.firstOrNull { matches(it.title, keyword) }
    }

    fun isTerminal(title: String): Boolean = TERMINAL.any { matches(title, it) }

    private fun matches(title: String, keyword: String): Boolean {
        val text = title.trim().lowercase()
        // Scripts without spaces between words cannot be matched on word boundaries.
        if (keyword.any { Character.isIdeographic(it.code) }) return text.contains(keyword)
        // Whole words: "end" must not hit "Send message".
        var index = text.indexOf(keyword)
        while (index >= 0) {
            val before = text.getOrNull(index - 1)
            val after = text.getOrNull(index + keyword.length)
            if (before?.isLetterOrDigit() != true && after?.isLetterOrDigit() != true) return true
            index = text.indexOf(keyword, index + 1)
        }
        return false
    }
}
