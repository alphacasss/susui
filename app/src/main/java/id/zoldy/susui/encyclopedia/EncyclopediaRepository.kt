package id.zoldy.susui.encyclopedia

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Active encyclopedia: an installed content pack if it validates and is newer than the bundled asset,
 * otherwise the bundled asset. A corrupt installed file never hides the bundled content.
 */
class EncyclopediaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val installedFile = File(appContext.filesDir, "content/encyclopedia.json")
    private val bundled: EncyclopediaContent = loadBundled()
    private val _content = MutableStateFlow(loadActive())
    val content: StateFlow<EncyclopediaContent> = _content.asStateFlow()

    val bundledContent: EncyclopediaContent get() = bundled

    fun reload() {
        _content.value = loadActive()
    }

    private fun loadBundled(): EncyclopediaContent {
        val json = appContext.assets.open("content/encyclopedia_v1.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return EncyclopediaParser.parse(json)
    }

    private fun loadActive(): EncyclopediaContent {
        if (!installedFile.isFile) return bundled
        val installed = runCatching {
            EncyclopediaParser.parse(installedFile.readText(Charsets.UTF_8))
        }.getOrNull() ?: return bundled
        return if (installed.version > bundled.version) installed else bundled
    }
}
