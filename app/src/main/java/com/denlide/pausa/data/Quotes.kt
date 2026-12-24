package com.denlide.pausa.data

data class Quote(val text: String, val author: String? = null)

/** Mensagens da tela de pausa. A ideia é dar um motivo, não um sermão. */
object Quotes {
    val all = listOf(
        Quote("O feed não tem fim. O seu dia tem."),
        Quote("Ninguém, no fim da vida, desejou ter rolado a tela por mais tempo."),
        Quote("Você não perdeu nada lá dentro. Mas pode perder muita coisa aqui fora."),
        Quote("Esse app foi desenhado por milhares de pessoas para prender você. Você só precisa de uma decisão para sair."),
        Quote("Tédio é o espaço onde as boas ideias aparecem. Deixe ele existir."),
        Quote("Cada \"só mais um\" é uma pequena troca. Hoje, escolha você."),
        Quote("Você disse a si mesmo que este era o limite. Cumprir a palavra consigo mesmo é o começo de tudo."),
        Quote("O que você faria agora se o celular não existisse? Faça isso."),
        Quote("Disciplina é lembrar do que você quer de verdade."),
        Quote("A vida que você quer não está na tela de outra pessoa."),
        Quote("Comparar a sua vida com os melhores momentos dos outros é um jogo que ninguém ganha."),
        Quote("Seu foco é o recurso mais disputado do mundo. Não entregue de graça."),
        Quote("Dez minutos de silêncio valem mais que uma hora de vídeos curtos."),
        Quote("Levanta, bebe uma água, olha pela janela. O mundo ainda está aí."),
        Quote("Você é o que você repete. Repita coisas que te fazem crescer."),
        Quote("Pequenas pausas, grandes vitórias. Esta é uma delas."),
        Quote("O tempo que você recupera hoje vira o projeto que você termina amanhã."),
        Quote("Sentir vontade de abrir de novo é normal. Não abrir é a parte que te fortalece."),
        Quote("Tem alguém que você ama a uma mensagem de distância. Fale com essa pessoa, não com o feed."),
        Quote("Seu cérebro merece descanso, não mais estímulo."),
        Quote("Não é que tenhamos pouco tempo; é que perdemos muito dele.", "Sêneca"),
        Quote("Você tem poder sobre a sua mente, não sobre os acontecimentos. Perceba isso e encontrará força.", "Marco Aurélio"),
        Quote("Somos o que fazemos repetidamente.", "atribuído a Aristóteles"),
        Quote("Enquanto adiamos, a vida passa.", "Sêneca"),
        Quote("Quem quer fazer algo encontra um meio. Quem não quer encontra uma desculpa.", "provérbio"),
    )

    fun random(): Quote = all.random()

    /** Faz a conta do que o uso de hoje representa num ano inteiro. */
    fun yearProjection(app: String, usedMs: Long): String? {
        val minPerDay = usedMs / 60_000.0
        if (minPerDay < 5) return null
        val hoursYear = minPerDay * 365 / 60
        val days = hoursYear / 24
        val h = hoursYear.toInt()
        return if (days >= 1)
            "No ritmo de hoje, são ${h} horas por ano no $app — ${"%.0f".format(days)} dias inteiros da sua vida."
        else "No ritmo de hoje, são ${h} horas por ano no $app."
    }
}
