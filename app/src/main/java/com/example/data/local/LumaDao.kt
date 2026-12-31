package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LumaDao {
    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt ASC")
    fun observeAlbumsWithSlides(): Flow<List<AlbumWithSlides>>

    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt ASC")
    suspend fun getAllAlbumsWithSlidesSync(): List<AlbumWithSlides>

    @Transaction
    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    fun observeAlbumWithSlides(albumId: Long): Flow<AlbumWithSlides?>

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun countAlbums(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("UPDATE albums SET name = :newName WHERE id = :albumId")
    suspend fun renameAlbum(albumId: Long, newName: String)

    @Query("DELETE FROM albums WHERE id = :albumId")
    suspend fun deleteAlbumById(albumId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlides(slides: List<SlideEntity>)

    @Query("SELECT * FROM slides WHERE albumId = :albumId ORDER BY sortOrder ASC, addedAt ASC")
    suspend fun getSlidesForAlbumSync(albumId: Long): List<SlideEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM slides WHERE albumId = :albumId")
    suspend fun getMaxSortOrder(albumId: Long): Int

    @Query("SELECT * FROM slides WHERE id = :slideId LIMIT 1")
    suspend fun getSlideById(slideId: Long): SlideEntity?

    @Query("DELETE FROM slides WHERE id = :slideId")
    suspend fun deleteSlideById(slideId: Long)
}
