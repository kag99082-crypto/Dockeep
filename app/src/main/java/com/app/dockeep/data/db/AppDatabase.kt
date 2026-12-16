package com.app.dockeep.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [
        FileMetadataEntity::class,
        CustomFieldEntity::class,
        TemplateEntity::class,
        TemplateFieldEntity::class,
        NoteEntity::class,
        NoteFieldEntity::class,
        FolderMessageEntity::class,
        FolderMessageFieldEntity::class,
        PasswordEntryEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun fileMetadataDao(): FileMetadataDao
    abstract fun customFieldDao(): CustomFieldDao
    abstract fun templateDao(): TemplateDao
    abstract fun noteDao(): NoteDao
    abstract fun noteFieldDao(): NoteFieldDao
    abstract fun folderMessageDao(): FolderMessageDao
    abstract fun folderMessageFieldDao(): FolderMessageFieldDao
    abstract fun passwordEntryDao(): PasswordEntryDao
}

class Converters {
    @TypeConverter
    fun fromFieldType(v: FieldType): String = v.name

    @TypeConverter
    fun toFieldType(v: String): FieldType = FieldType.valueOf(v)
}
