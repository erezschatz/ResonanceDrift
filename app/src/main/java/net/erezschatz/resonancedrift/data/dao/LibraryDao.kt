package net.erezschatz.resonancedrift.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import net.erezschatz.resonancedrift.data.entity.AlbumEntity
import net.erezschatz.resonancedrift.data.entity.ArtistEntity
import net.erezschatz.resonancedrift.data.entity.GenreEntity
import net.erezschatz.resonancedrift.data.entity.PlaylistEntity
import net.erezschatz.resonancedrift.data.entity.SongEntity

/**
 * The cached library: albums, artists, genres, songs, playlists. Reads are
 * Flows, so a refresh that writes here reaches the screen without being told.
 * A `replace…` is one transaction, so a list is never seen half-written.
 */
@Dao
abstract class LibraryDao {

    // --- Artists

    @Query("SELECT * FROM artists ORDER BY name COLLATE NOCASE")
    abstract fun observeArtists(): Flow<List<ArtistEntity>>

    @Query("DELETE FROM artists")
    protected abstract suspend fun deleteArtists()

    @Upsert
    protected abstract suspend fun upsertArtists(artists: List<ArtistEntity>)

    /** The full list from the server replaces the cached one; artists gone from the server go here too. */
    @Transaction
    open suspend fun replaceArtists(artists: List<ArtistEntity>) {
        deleteArtists()
        upsertArtists(artists)
    }

    // --- Genres

    @Query("SELECT * FROM genres ORDER BY name COLLATE NOCASE")
    abstract fun observeGenres(): Flow<List<GenreEntity>>

    @Query("DELETE FROM genres")
    protected abstract suspend fun deleteGenres()

    @Upsert
    protected abstract suspend fun upsertGenres(genres: List<GenreEntity>)

    @Transaction
    open suspend fun replaceGenres(genres: List<GenreEntity>) {
        deleteGenres()
        upsertGenres(genres)
    }

    // --- Playlists

    @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("DELETE FROM playlists")
    protected abstract suspend fun deletePlaylists()

    @Upsert
    protected abstract suspend fun upsertPlaylists(playlists: List<PlaylistEntity>)

    /** A playlist's cached song order goes when the playlist does. */
    @Query("DELETE FROM playlist_songs WHERE playlistId NOT IN (SELECT id FROM playlists)")
    protected abstract suspend fun deleteOrphanPlaylistSongs()

    @Transaction
    open suspend fun replacePlaylists(playlists: List<PlaylistEntity>) {
        deletePlaylists()
        upsertPlaylists(playlists)
        deleteOrphanPlaylistSongs()
    }

    // --- Albums

    @Query("SELECT * FROM albums WHERE id = :albumId")
    abstract fun observeAlbum(albumId: Long): Flow<AlbumEntity?>

    /** Newest first, as the server sends artist_albums (task 08: server order); name breaks ties. */
    @Query("SELECT * FROM albums WHERE artistId = :artistId ORDER BY year DESC, name COLLATE NOCASE")
    abstract fun observeArtistAlbums(artistId: Long): Flow<List<AlbumEntity>>

    @Upsert
    abstract suspend fun upsertAlbums(albums: List<AlbumEntity>)

    /** Album shuffle's stored pool: what it starts from, and all it has when the server cannot be reached. */
    @Query("SELECT id FROM albums")
    abstract suspend fun allAlbumIds(): List<Long>

    @Query("DELETE FROM albums WHERE id IN (:albumIds)")
    protected abstract suspend fun deleteAlbumsWithIds(albumIds: List<Long>)

    @Query("DELETE FROM songs WHERE albumId IN (:albumIds)")
    protected abstract suspend fun deleteSongsOfAlbums(albumIds: List<Long>)

    /**
     * The server's whole album list replaces the stored one: albums it no
     * longer has go, and their songs with them (D43). Returns how many went.
     * The ones to delete are worked out here, since "NOT IN (the 2700 kept
     * ids)" would pass SQLite's limit on `?` parameters.
     */
    @Transaction
    open suspend fun replaceAllAlbums(albums: List<AlbumEntity>): Int {
        val kept = albums.map { it.id }.toSet()
        val gone = allAlbumIds().filter { it !in kept }
        removeAlbums(gone)
        upsertAlbums(albums)
        return gone.size
    }

    /** These albums and their songs leave the cache: the server said it does not have them. */
    @Transaction
    open suspend fun removeAlbums(albumIds: List<Long>) {
        for (chunk in albumIds.chunked(MAX_QUERY_PARAMETERS)) {
            deleteSongsOfAlbums(chunk)
            deleteAlbumsWithIds(chunk)
        }
    }

    @Query("DELETE FROM albums WHERE artistId = :artistId")
    protected abstract suspend fun deleteArtistAlbums(artistId: Long)

    @Transaction
    open suspend fun replaceArtistAlbums(artistId: Long, albums: List<AlbumEntity>) {
        deleteArtistAlbums(artistId)
        upsertAlbums(albums)
    }

    // --- Songs

    @Query("SELECT * FROM songs WHERE albumId = :albumId ORDER BY track, title COLLATE NOCASE")
    abstract fun observeAlbumSongs(albumId: Long): Flow<List<SongEntity>>

    @Upsert
    abstract suspend fun upsertSongs(songs: List<SongEntity>)

    @Query("SELECT * FROM songs WHERE albumId = :albumId ORDER BY track, title COLLATE NOCASE")
    abstract suspend fun albumSongsNow(albumId: Long): List<SongEntity>

    @Query("DELETE FROM songs WHERE albumId = :albumId")
    protected abstract suspend fun deleteAlbumSongs(albumId: Long)

    /** The album row and its songs together, so the detail screen never shows one without the other. */
    @Transaction
    open suspend fun replaceAlbum(album: AlbumEntity, songs: List<SongEntity>) {
        upsertAlbums(listOf(album))
        deleteAlbumSongs(album.id)
        upsertSongs(songs)
    }

    @Query("SELECT * FROM songs WHERE id IN (:songIds)")
    protected abstract suspend fun songsWithIds(songIds: List<Long>): List<SongEntity>

    /**
     * The songs for [songIds], in that order, repeats included; ids not in the
     * cache are left out. Chunked to stay under SQLite's limit on `?` parameters.
     */
    open suspend fun songsInOrder(songIds: List<Long>): List<SongEntity> {
        val byId = mutableMapOf<Long, SongEntity>()
        for (chunk in songIds.distinct().chunked(MAX_QUERY_PARAMETERS)) {
            for (song in songsWithIds(chunk)) byId[song.id] = song
        }
        return songIds.mapNotNull { byId[it] }
    }

    private companion object {
        const val MAX_QUERY_PARAMETERS = 900
    }
}
