package app.pausa.data

data class Quote(val text: String, val author: String, val source: String? = null)

/** Citações sobre hábito, vício e tempo — traduzidas, com autor e obra de origem. */
object Quotes {
    val all = listOf(
        Quote("Não é que tenhamos pouco tempo de vida; é que desperdiçamos grande parte dele.", "Sêneca", "Sobre a brevidade da vida"),
        Quote("Tudo, Lucílio, é alheio; só o tempo é nosso.", "Sêneca", "Cartas a Lucílio"),
        Quote("Enquanto adiamos, a vida passa.", "Sêneca", "Cartas a Lucílio"),
        Quote("As correntes do hábito costumam ser leves demais para serem sentidas, até ficarem fortes demais para serem rompidas.", "Samuel Johnson"),
        Quote("Nenhum homem é livre se não for senhor de si mesmo.", "Epicteto"),
        Quote("Todo hábito e toda capacidade se mantêm e crescem pelas ações correspondentes.", "Epicteto", "Diatribes"),
        Quote("Toda forma de vício é ruim, não importa se o narcótico é o álcool, a morfina ou o idealismo.", "Carl Jung", "Memórias, Sonhos, Reflexões"),
        Quote("Resista ao começo: tarde demais se prepara o remédio quando o mal já ganhou força com longas demoras.", "Ovídio", "Remédios do Amor"),
        Quote("Como passamos nossos dias é, claro, como passamos nossas vidas.", "Annie Dillard", "The Writing Life"),
        Quote("Toda a infelicidade dos homens vem de uma só coisa: não saber ficar em repouso, num quarto.", "Blaise Pascal", "Pensamentos"),
        Quote("Amas a vida? Então não desperdices o tempo, pois é dele que a vida é feita.", "Benjamin Franklin", "Poor Richard's Almanack"),
        Quote("O preço de qualquer coisa é a quantidade de vida que você troca por ela.", "Henry David Thoreau", "Walden"),
        Quote("A arte de ser sábio é a arte de saber o que ignorar.", "William James", "Princípios de Psicologia"),
        Quote("Uma riqueza de informação cria uma pobreza de atenção.", "Herbert A. Simon"),
        Quote("A atenção é a forma mais rara e mais pura de generosidade.", "Simone Weil"),
        Quote("Diga-me: o que você pretende fazer com a sua única vida, selvagem e preciosa?", "Mary Oliver", "The Summer Day"),
        Quote("Tornamo-nos justos praticando atos justos, e moderados praticando atos moderados.", "Aristóteles", "Ética a Nicômaco"),
        Quote("Não vivas como se fosses viver dez mil anos. Enquanto vives, enquanto podes, torna-te bom.", "Marco Aurélio", "Meditações"),
        Quote("Quem vence os outros é forte; quem vence a si mesmo é poderoso.", "Lao-Tsé", "Tao Te Ching"),
        Quote("Um hábito não se joga pela janela; é preciso convencê-lo a descer a escada, um degrau de cada vez.", "Mark Twain", "Pudd'nhead Wilson"),
    )

    fun random(): Quote = all.random()
}
