package net.erezschatz.resonancedrift.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Timeline
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.erezschatz.resonancedrift.ampache.AmpacheException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import kotlin.random.Random

/** AlbumShuffle against a fake queue and a fake library (task 12). */
@OptIn(ExperimentalCoroutinesApi::class)
class AlbumShuffleTest {

    @get:Rule val folder = TemporaryFolder()

    /** A queue of (album id, song id) pairs; the player's position is [currentIndex]. */
    private class FakeQueue : QueueController {
        val items = mutableListOf<Pair<Long, String>>()
        override var currentIndex = 0
        var listener: (() -> Unit)? = null
        override val itemCount get() = items.size
        override fun albumIdAt(index: Int) = items.getOrNull(index)?.first

        override fun append(items: List<MediaItem>) {
            this.items += items.map { albumOf(it) to it.mediaId }
            listener?.invoke()
        }

        override fun replace(items: List<MediaItem>) {
            this.items.clear()
            this.items += items.map { albumOf(it) to it.mediaId }
            currentIndex = 0
            listener?.invoke()
        }

        /** Song ids in the fake are "<album>-<n>". */
        private fun albumOf(item: MediaItem) = item.mediaId.substringBefore("-").toLong()
    }

    /** Albums 1..[albumCount], [songsPerAlbum] songs each; [failures] next fetches fail. */
    private class FakeLibrary(val albumCount: Int, val songsPerAlbum: Int = 3) : ShuffleLibrary {
        val history = mutableListOf<Long>()
        val fetched = mutableListOf<Long>()
        var failures = 0
        /** Albums the server no longer has: asked for, they come back empty. */
        var gone: Set<Long> = emptySet()
        val askedWhileGone = mutableListOf<Long>()
        /** What is already stored; empty = nothing usable yet. */
        var storedPool: List<Long> = emptyList()
        var poolFetches = 0
        /** When set, the server's pool answers only once it completes. */
        var poolGate: CompletableDeferred<Unit>? = null

        override suspend fun albumPool(): List<Long> {
            poolGate?.await()
            poolFetches++
            return (1L..albumCount).toList()
        }

        override suspend fun cachedAlbumPool() = storedPool

        override suspend fun albumSongs(albumId: Long): List<MediaItem> {
            if (failures > 0) {
                failures--
                throw AmpacheException.Unreachable(IOException("offline"))
            }
            if (albumId in gone) {
                askedWhileGone += albumId
                return emptyList()
            }
            fetched += albumId
            return (1..songsPerAlbum).map { MediaItem.Builder().setMediaId("$albumId-$it").build() }
        }

        override suspend fun recentAlbumIds() = history.toList()
        override suspend fun recordStarted(albumId: Long) {
            history += albumId
        }
    }

    private val queue = FakeQueue()
    private val states = mutableListOf<ShuffleState>()

    private fun TestScope.shuffle(library: FakeLibrary): AlbumShuffle {
        val log = PlaybackLog(folder.newFolder())
        val shuffle = AlbumShuffle(queue, library, log, this, onStateChanged = { state, _ -> states += state }, random = Random(7))
        // What the player would report after the queue changes.
        queue.listener = { shuffle.onTimelineChanged(Timeline.EMPTY, 0) }
        return shuffle
    }

    private fun AlbumShuffle.moveTo(index: Int) {
        queue.currentIndex = index
        onMediaItemTransition(null, 0)
    }

    @Test
    fun `shuffle all plays one album and records it as started`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()
        shuffle.moveTo(0)
        runCurrent()

        assertEquals(ShuffleState.ON, shuffle.state)
        assertEquals(listOf(ShuffleState.STARTING, ShuffleState.ON), states)
        assertEquals(3, queue.itemCount)
        assertEquals(listOf(queue.albumIdAt(0)), library.history)
    }

    @Test
    fun `appends the next album at the last-but-one song and not before`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        val shuffle = shuffle(library)
        shuffle.start(albumId = 4)
        runCurrent()

        assertEquals("first song: nothing appended yet", 3, queue.itemCount)
        shuffle.moveTo(1)
        runCurrent()
        assertEquals("last-but-one: the next album is queued", 6, queue.itemCount)
        assertTrue("a different album", queue.albumIdAt(3) != 4L)

        shuffle.moveTo(2)
        runCurrent()
        assertEquals("no second append while the new album is still ahead", 6, queue.itemCount)
    }

    @Test
    fun `never picks an album from the history or the one playing`() = runTest {
        val library = FakeLibrary(albumCount = 5, songsPerAlbum = 1)
        library.history += listOf(1L, 2L, 3L)
        val shuffle = shuffle(library)

        shuffle.start(albumId = 4)
        runCurrent()

        // One-song albums: the append happens at once; only album 5 is fresh.
        assertEquals(listOf(4L, 5L), (0 until queue.itemCount).map { queue.albumIdAt(it) })
    }

    @Test
    fun `when every album is in the history, history is relaxed but the playing album is still avoided`() = runTest {
        val library = FakeLibrary(albumCount = 2, songsPerAlbum = 1)
        library.history += listOf(1L, 2L)
        val shuffle = shuffle(library)

        shuffle.start(albumId = 1)
        runCurrent()

        assertEquals(listOf(1L, 2L), (0 until queue.itemCount).map { queue.albumIdAt(it) })
    }

    @Test
    fun `next album replaces the queue with a fresh album`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        val shuffle = shuffle(library)
        shuffle.start(albumId = 4)
        runCurrent()

        shuffle.nextAlbum()
        runCurrent()

        assertEquals(3, queue.itemCount)
        assertTrue(queue.albumIdAt(0) != 4L)
        assertEquals(ShuffleState.ON, shuffle.state)
    }

    @Test
    fun `stop stops appending`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        val shuffle = shuffle(library)
        shuffle.start(albumId = 4)
        runCurrent()

        shuffle.stop()
        shuffle.moveTo(2)
        runCurrent()

        assertEquals(ShuffleState.OFF, shuffle.state)
        assertEquals(3, queue.itemCount)
    }

    @Test
    fun `a failed fetch is retried after the delay`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        val shuffle = shuffle(library)
        shuffle.start(albumId = 4)
        runCurrent()

        library.failures = 1
        shuffle.moveTo(1)
        runCurrent()
        assertEquals("the fetch failed: nothing appended", 3, queue.itemCount)

        advanceTimeBy(AlbumShuffle.RETRY_MS + 1)
        runCurrent()
        assertEquals("the retry appended the next album", 6, queue.itemCount)
        assertEquals(ShuffleState.ON, shuffle.state)
    }

    @Test
    fun `continuing keeps the queue and appends after it`() = runTest {
        val library = FakeLibrary(albumCount = 10, songsPerAlbum = 2)
        queue.items += listOf(9L to "9-1", 9L to "9-2")
        val shuffle = shuffle(library)

        shuffle.continueFromCurrent()
        runCurrent()

        assertEquals(listOf("9-1", "9-2"), queue.items.take(2).map { it.second })
        assertEquals(4, queue.itemCount)
        assertTrue(queue.albumIdAt(2) != 9L)
    }

    @Test
    fun `a start that cannot reach the server turns shuffle back off`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        library.failures = 1
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()

        assertEquals(ShuffleState.OFF, shuffle.state)
        assertEquals(listOf(ShuffleState.STARTING, ShuffleState.OFF), states)
        assertEquals(0, queue.itemCount)
    }

    @Test
    fun `log lines name the album and count songs in English`() {
        fun song(album: String?) = MediaItem.Builder()
            .setMediaId("1")
            .setMediaMetadata(MediaMetadata.Builder().setAlbumTitle(album).build())
            .build()

        assertEquals("album 7 \"Burst Apart\" (1 song)", AlbumShuffle.describe(7, listOf(song("Burst Apart"))))
        assertEquals("album 7 \"Burst Apart\" (2 songs)", AlbumShuffle.describe(7, listOf(song("Burst Apart"), song("Burst Apart"))))
        assertEquals("album 7 (2 songs)", AlbumShuffle.describe(7, listOf(song(null), song(null))))
    }

    @Test
    fun `a stored pool starts shuffle at once and is refreshed behind it, once`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        library.storedPool = listOf(7L)
        library.poolGate = CompletableDeferred()
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()
        assertEquals("started from the stored pool while the server is still answering", 3, queue.itemCount)
        assertEquals(listOf(7L), library.fetched)

        library.poolGate?.complete(Unit)
        runCurrent()
        shuffle.nextAlbum()
        runCurrent()
        assertEquals("one refresh per run", 1, library.poolFetches)
        assertTrue("the refreshed pool is used", library.fetched.last() in 1L..10L)
    }

    @Test
    fun `nothing stored - shuffle waits for the server's pool`() = runTest {
        val library = FakeLibrary(albumCount = 10)
        library.poolGate = CompletableDeferred()
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()
        assertEquals(0, queue.itemCount)

        library.poolGate?.complete(Unit)
        runCurrent()
        assertEquals(3, queue.itemCount)
        assertEquals(1, library.poolFetches)
    }

    @Test
    fun `an album the server no longer has is skipped at once and leaves the pool`() = runTest {
        val library = FakeLibrary(albumCount = 3)
        // Two of the pool's albums were deleted on the server after the pool was read (D43).
        library.gone = setOf(1L, 2L)
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()
        shuffle.nextAlbum()
        runCurrent()

        assertEquals(ShuffleState.ON, shuffle.state)
        assertEquals("only the album that is still there was played", listOf(3L, 3L), library.fetched)
        assertEquals("no retry delay was needed", 3, queue.itemCount)
        assertEquals("a gone album is asked for once, then it is out of the pool", library.askedWhileGone.distinct(), library.askedWhileGone)
    }

    @Test
    fun `shuffle from an album the server no longer has turns shuffle back off`() = runTest {
        val library = FakeLibrary(albumCount = 3)
        library.gone = setOf(2L)
        val shuffle = shuffle(library)

        shuffle.start(albumId = 2)
        runCurrent()

        assertEquals(ShuffleState.OFF, shuffle.state)
        assertEquals(0, queue.itemCount)
    }

    @Test
    fun `empty picks are bounded - a library of empty albums does not spin`() = runTest {
        val library = FakeLibrary(albumCount = 20)
        library.gone = (1L..20L).toSet()
        val shuffle = shuffle(library)

        shuffle.start(albumId = null)
        runCurrent()

        assertEquals(ShuffleState.OFF, shuffle.state)
        assertEquals(AlbumShuffle.MAX_EMPTY_PICKS, library.askedWhileGone.size)
    }
}
