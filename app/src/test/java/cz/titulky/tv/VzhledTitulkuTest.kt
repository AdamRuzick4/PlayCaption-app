package cz.titulky.tv

import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class VzhledTitulkuTest {
    @After fun reset() {
        VzhledTitulku.pismoProcent = VzhledTitulku.VYCHOZI_PISMO
        VzhledTitulku.pozadi = VzhledTitulku.VYCHOZI_POZADI
        VzhledTitulku.prizpusobit = false
    }

    @Test fun zpravaJdeTamAZpet() {
        VzhledTitulku.pozadi = 1; VzhledTitulku.prizpusobit = true
        val z = VzhledTitulku.zprava().split("\t")
        reset()
        assertTrue(VzhledTitulku.prijmi(z))
        assertEquals(1, VzhledTitulku.pozadi)
        assertTrue(VzhledTitulku.prizpusobit)
        assertFalse("stejná zpráva = beze změny", VzhledTitulku.prijmi(z))
    }

    @Test fun neplatnaZpravaNicNemeni() {
        for (z in listOf("PCZ1\t4\t0", "PCZ1\t2\tx", "PCZ1\t2", "PCT1\t2\t1")) {
            assertFalse(VzhledTitulku.prijmi(z.split("\t")))
        }
        assertEquals(3, VzhledTitulku.pozadi)
        assertFalse(VzhledTitulku.prizpusobit)
    }

    @Test fun pismoJenTextVMezich() {
        VzhledTitulku.pismoProcent = 150
        assertEquals(1.5f, VzhledTitulku.pismoProTv(1f), 0.001f)
        assertEquals(2.5f, VzhledTitulku.pismoProTv(2.4f), 0.001f)
        VzhledTitulku.pismoProcent = 60
        assertEquals(0.5f, VzhledTitulku.pismoProTv(0.6f), 0.001f)
    }

    @Test fun prizpusobeniPridaRadky() {
        assertEquals(3, VzhledTitulku.maxRadku(3))
        VzhledTitulku.prizpusobit = true
        assertEquals(6, VzhledTitulku.maxRadku(3))
        assertEquals(7, VzhledTitulku.maxRadku(7))
    }
}
