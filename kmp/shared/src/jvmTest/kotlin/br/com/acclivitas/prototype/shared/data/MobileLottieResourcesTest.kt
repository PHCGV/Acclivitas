package br.com.acclivitas.prototype.shared.data

import br.com.acclivitas.prototype.shared.resources.Res
import io.github.alexzhirkevich.compottie.LottieComposition
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MobileLottieResourcesTest {
    @Test fun bothBundledAnimationsDecodeWithTheActualOfflineRuntime() = runTest {
        for (name in listOf("card-turn", "reward-clock")) {
            val json = Res.readBytes("files/mobile-motion/$name.json").decodeToString()
            val composition = LottieComposition.parse(json)
            assertNotNull(composition)
            assertFalse(json.contains("\"fonts\""))
            assertFalse(json.contains("https://"))
        }
    }
}
