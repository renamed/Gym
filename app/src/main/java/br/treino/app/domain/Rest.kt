package br.treino.app.domain

import br.treino.app.data.SetLog

/** Tempo de descanso que começa ao terminar uma série. */
const val REST_MS = 2 * 60_000L

/** Vibração quando o timer zera: 3 vibrações curtas (ms: espera, vibra, pausa, vibra, pausa, vibra). */
val REST_DONE_VIBRATION = longArrayOf(0, 200, 150, 200, 150, 200)

/**
 * Timer de descanso.
 * visible = a barra do timer está aparecendo; endAt = instante (ms) em que ele zera.
 * Quando zera, o celular vibra curto 3 vezes e a barra continua aparecendo em 0:00 até tocar em "Parar".
 */
data class RestTimerState(val visible: Boolean = false, val endAt: Long = 0L) {
    fun remainingMs(now: Long): Long = if (visible) (endAt - now).coerceAtLeast(0L) else 0L

    /** Quando vibrar: o instante em que zera, se está contando; null se não há contagem (parado ou já em 0:00). */
    fun vibrateAt(now: Long): Long? = if (visible && endAt > now) endAt else null

    /** ✓ de uma série: começa os 2 minutos (recomeça se já estava contando). */
    fun start(now: Long) = RestTimerState(visible = true, endAt = now + REST_MS)

    /**
     * +30s / +1min: soma ao que falta; se já zerou, volta a contar a partir de 0:00.
     * −30s (ms negativo): tira do que falta; se passar de zero, fica em 0:00.
     */
    fun add(now: Long, ms: Long) = RestTimerState(visible = true, endAt = maxOf(endAt, now) + ms)

    /** Ícone do timer no topo: mostra a barra em 0:00 (ou como está, se já aparece). */
    fun open() = if (visible) this else RestTimerState(visible = true, endAt = 0L)

    /** "Parar": esconde a barra. */
    fun stop() = RestTimerState()
}

/**
 * O ✓ de uma série começa o descanso, menos quando é o ✓ que fecha o exercício
 * (todas as outras séries já estão feitas). Desmarcar o ✓ não começa nada.
 */
fun startsRest(sets: List<SetLog>, setId: Long, done: Boolean): Boolean =
    done && sets.any { it.id != setId && !it.done }

/** 125_000 ms → "2:05". Arredonda para cima: 0:01 até zerar de fato. */
fun formatRest(ms: Long): String {
    val total = (ms + 999) / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
