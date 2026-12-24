package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class DispersionTest {
    @Test fun highPrecisionArithmeticAndPhysicalLimits() {
        // Independent Python Decimal (40 digits) evaluation of the published equation.
        val checks=listOf(412 to 0.0002821322020540098737190907172646348587816,
            434 to 0.0002811431445409960992586760099806729130653,
            450 to 0.0002805189959625203159752043098737101816126,
            557.7 to 0.0002776767983440538065003794770312614704251,
            630 to 0.0002765555789595362729638502151873244561087,
            650 to 0.0002763114553368699190901991109660191811642)
        checks.forEach{(w,n)->assertEquals(n,Dispersion.refractivity(w.toDouble()),1e-16)}
        assertEquals(0.0,Dispersion.offset(412.0,630.0,90.0)!!,0.0)
        assertEquals(0.0,Dispersion.offset(557.7,557.7,30.0)!!,0.0)
        assertTrue(Dispersion.offset(412.0,557.7,30.0)!!>0)
        assertTrue(Dispersion.offset(630.0,557.7,30.0)!!<0)
        assertEquals(-Dispersion.offset(630.0,412.0,45.0)!!,Dispersion.offset(412.0,630.0,45.0)!!,1e-12)
        assertNull(Dispersion.offset(450.0,650.0,1.9))
        assertNull(Dispersion.offset(450.0,650.0,Double.NaN))
        assertThrows(IllegalArgumentException::class.java){Dispersion.refractivity(0.0)}
    }
}
