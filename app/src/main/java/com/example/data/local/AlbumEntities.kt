package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isDefault: Boolean = false
)

@Entity(
    tableName = "slides",
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["albumId"])]
)
data class SlideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val albumId: Long,
    val source: String,
    val isBundledDrawable: Boolean = false,
    val sortOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
    val width: Int = 1080,
    val height: Int = 2340
)

data class AlbumWithSlides(
    @Embedded val album: AlbumEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "albumId"
    )
    val slides: List<SlideEntity>
) {
    val orderedSlides: List<SlideEntity>
        get() = slides.sortedWith(compareBy<SlideEntity> { it.sortOrder }.thenBy { it.addedAt })
}
