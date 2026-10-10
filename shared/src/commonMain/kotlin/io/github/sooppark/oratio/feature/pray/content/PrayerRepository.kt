package io.github.sooppark.oratio.feature.pray.content

import io.github.sooppark.oratio.shared.generated.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 로컬 본문 파일의 composeResources 경로. `.gitignore`에 올라 있고 없어도 앱은 동작한다. */
internal const val LOCAL_PRAYERS_RESOURCE_PATH: String = "files/prayers.local.json"

/**
 * 기도 목록을 불러온다: 번들 목록([PRAYER_CATALOG_JSON])에 로컬 본문 파일을 id로 합친다(docs/04 §6-1).
 *
 * 로컬 파일이 없거나 읽을 수 없거나 깨졌으면 번들 목록만 돌려준다. 결과는 한 번 만들어 보관한다.
 *
 * @param readLocal 로컬 파일의 내용을 읽는다. 없으면 null. 테스트는 가짜를 넘긴다.
 */
internal class PrayerRepository(
    private val readLocal: suspend () -> String? = ::readBundledLocalPrayers,
) {
    private val mutex = Mutex()
    private var cached: PrayerCatalog? = null

    suspend fun load(): PrayerCatalog = mutex.withLock {
        cached ?: buildCatalog().also { cached = it }
    }

    private suspend fun buildCatalog(): PrayerCatalog {
        val bundled = parsePrayerCatalog(PRAYER_CATALOG_JSON)
        val local = try {
            parseLocalPrayerBlocks(readLocal())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyMap()
        }
        return bundled.mergedWith(local)
    }
}

/** 앱에 패키징된 로컬 파일을 읽는다. 파일이 없거나 읽기에 실패하면 null이다. */
internal suspend fun readBundledLocalPrayers(): String? = try {
    Res.readBytes(LOCAL_PRAYERS_RESOURCE_PATH).decodeToString()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
