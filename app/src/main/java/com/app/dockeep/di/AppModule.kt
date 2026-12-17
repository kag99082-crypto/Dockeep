package com.app.dockeep.di

import android.content.Context
import androidx.room.Room
import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.CustomFieldDao
import com.app.dockeep.data.db.FileMetadataDao
import com.app.dockeep.data.db.FolderMessageDao
import com.app.dockeep.data.db.FolderMessageFieldDao
import com.app.dockeep.data.db.NoteDao
import com.app.dockeep.data.db.NoteFieldDao
import com.app.dockeep.data.db.PasswordEntryDao
import com.app.dockeep.data.db.TemplateDao
import com.app.dockeep.data.files.FilesRepository
import com.app.dockeep.data.files.FilesRepositoryImpl
import com.app.dockeep.data.preferences.DataStoreRepository
import com.app.dockeep.data.preferences.DataStoreRepositoryImpl
import com.app.dockeep.data.repository.BackupRepository
import com.app.dockeep.data.repository.FolderMessageRepository
import com.app.dockeep.data.repository.MetadataRepository
import com.app.dockeep.data.repository.NoteRepository
import com.app.dockeep.data.repository.PasswordRepository
import com.app.dockeep.data.repository.SearchRepository
import com.app.dockeep.utils.SessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton @Provides
    fun provideDataStoreRepository(@ApplicationContext app: Context): DataStoreRepository =
        DataStoreRepositoryImpl(app)

    @Singleton @Provides
    fun provideFilesRepository(@ApplicationContext app: Context): FilesRepository =
        FilesRepositoryImpl(app)

    @Singleton @Provides
    fun provideDatabase(@ApplicationContext app: Context): AppDatabase =
        Room.databaseBuilder(app, AppDatabase::class.java, "dockeep.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideFileMetadataDao(db: AppDatabase): FileMetadataDao = db.fileMetadataDao()
    @Provides fun provideCustomFieldDao(db: AppDatabase): CustomFieldDao = db.customFieldDao()
    @Provides fun provideTemplateDao(db: AppDatabase): TemplateDao = db.templateDao()
    @Provides fun provideNoteDao(db: AppDatabase): NoteDao = db.noteDao()
    @Provides fun provideNoteFieldDao(db: AppDatabase): NoteFieldDao = db.noteFieldDao()
    @Provides fun provideFolderMessageDao(db: AppDatabase): FolderMessageDao = db.folderMessageDao()
    @Provides fun provideFolderMessageFieldDao(db: AppDatabase): FolderMessageFieldDao = db.folderMessageFieldDao()
    @Provides fun providePasswordEntryDao(db: AppDatabase): PasswordEntryDao = db.passwordEntryDao()

    @Singleton @Provides
    fun provideMetadataRepository(db: AppDatabase): MetadataRepository = MetadataRepository(db)

    @Singleton @Provides
    fun provideNoteRepository(
        db: AppDatabase,
        session: SessionManager,
    ): NoteRepository = NoteRepository(db, session)

    @Singleton @Provides
    fun provideFolderMessageRepository(
        db: AppDatabase,
        session: SessionManager,
    ): FolderMessageRepository = FolderMessageRepository(db, session)

    @Singleton @Provides
    fun providePasswordRepository(
        db: AppDatabase,
        session: SessionManager,
    ): PasswordRepository = PasswordRepository(db, session)

    @Singleton @Provides
    fun provideSearchRepository(
        db: AppDatabase,
        passwordRepository: PasswordRepository,
    ): SearchRepository = SearchRepository(db, passwordRepository)
}
