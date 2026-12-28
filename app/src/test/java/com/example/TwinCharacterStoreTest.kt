package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.engine.TwinCharacterStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwinCharacterStoreTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private fun pic(n: Int) = Base64.encodeToString(byteArrayOf(n.toByte(), 2, 3), Base64.NO_WRAP)
    private fun look(name: String) = """{"name":"$name","look":{"v":1,"skin":"#a56b4c"}}"""

    @Test
    fun aCharacterIsKeptAndCanBeTakenBackAndForth() {
        val store = TwinCharacterStore(ctx, "someone")
        assertNull(store.read())
        store.wear(look("First"), pic(1))
        assertFalse(store.canGoBack)
        store.wear(look("Second"), pic(9))
        assertEquals("Second", TwinCharacterStore(ctx, "someone").read()?.name)
        assertEquals("First", store.goBack()?.name)
        assertEquals(1.toByte(), store.read()!!.pictureFile.readBytes()[0])
        assertEquals("Second", store.goBack()?.name)
        assertNull(TwinCharacterStore(ctx, "someone else").read())
    }

    @Test
    fun somethingThatIsNotACharacterIsRefusedAndChangesNothing() {
        val store = TwinCharacterStore(ctx, "careful")
        store.wear(look("Kept"), pic(1))
        assertTrue(runCatching { store.wear("""{"name":"x"}""", pic(2)) }.isFailure)
        assertEquals("Kept", store.read()?.name)
    }
}
