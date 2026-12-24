package com.denlide.pausa

import com.denlide.pausa.data.UsageMath
import com.denlide.pausa.data.UsageMath.Ev
import com.denlide.pausa.data.UsageMath.PAUSED
import com.denlide.pausa.data.UsageMath.RESUMED
import com.denlide.pausa.data.UsageMath.SCREEN_OFF
import com.denlide.pausa.data.UsageMath.STOPPED
import com.denlide.pausa.data.UsageMath.UNLOCK
import com.denlide.pausa.ui.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageMathTest {
    private val min = 60_000L
    private val ig = "com.instagram.android"
    private val yt = "com.google.android.youtube"

    @Test fun sessaoSimples() {
        val r = UsageMath.compute(listOf(Ev(ig, RESUMED, 10 * min), Ev(ig, PAUSED, 25 * min), Ev(ig, STOPPED, 25 * min + 300)), 0, 60 * min)
        assertEquals(15 * min, r.perApp[ig])
    }

    @Test fun trocaDeTelaDentroDoMesmoApp() {
        // Duas activities do mesmo app: pausa de uma e retomada da outra no mesmo instante.
        val r = UsageMath.compute(listOf(
            Ev(ig, RESUMED, 0), Ev(ig, PAUSED, 5 * min), Ev(ig, RESUMED, 5 * min), Ev(ig, PAUSED, 12 * min),
        ), 0, 60 * min)
        assertEquals(12 * min, r.perApp[ig])
    }

    @Test fun appAbertoAgoraContaAteOMomento() {
        val r = UsageMath.compute(listOf(Ev(ig, RESUMED, 50 * min)), 0, 58 * min)
        assertEquals(8 * min, r.perApp[ig])
    }

    @Test fun telaDesligadaEncerraASessao() {
        val r = UsageMath.compute(listOf(Ev(ig, RESUMED, 0), Ev("android", SCREEN_OFF, 7 * min)), 0, 60 * min)
        assertEquals(7 * min, r.perApp[ig])
    }

    @Test fun abertoDesdeAntesDaMeiaNoite() {
        // O primeiro evento do dia é a pausa: estava aberto desde 00:00.
        val r = UsageMath.compute(listOf(Ev(yt, PAUSED, 20 * min), Ev(yt, STOPPED, 20 * min)), 0, 60 * min)
        assertEquals(20 * min, r.perApp[yt])
    }

    @Test fun pausaPerdidaFechaNaTrocaDeApp() {
        val r = UsageMath.compute(listOf(Ev(ig, RESUMED, 0), Ev(yt, RESUMED, 4 * min), Ev(yt, PAUSED, 10 * min)), 0, 60 * min)
        assertEquals(4 * min, r.perApp[ig])
        assertEquals(6 * min, r.perApp[yt])
    }

    @Test fun contaDesbloqueiosEIgnoraToquesRapidos() {
        val r = UsageMath.compute(listOf(
            Ev("android", UNLOCK, 0), Ev(ig, RESUMED, 1000), Ev(ig, PAUSED, 1500), Ev("android", UNLOCK, 2 * min),
        ), 0, 60 * min)
        assertEquals(2, r.unlocks)
        assertNull(r.perApp[ig])
    }

    @Test fun formatoDeDuracao() {
        assertEquals("2h 14m", formatDuration(134 * min))
        assertEquals("1h", formatDuration(60 * min))
        assertEquals("45m", formatDuration(45 * min))
        assertEquals("0m", formatDuration(0))
    }
}
