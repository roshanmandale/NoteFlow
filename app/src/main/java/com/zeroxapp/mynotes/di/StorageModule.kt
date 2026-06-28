package com.zeroxapp.mynotes.di

import android.content.Context
import com.zeroxapp.mynotes.data.repository.NoteRepositoryImpl
import com.zeroxapp.mynotes.data.storage.BackupManager
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.data.storage.PreferencesManager
import com.zeroxapp.mynotes.domain.repository.NoteRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideFileStorageManager(@ApplicationContext context: Context): FileStorageManager {
        return FileStorageManager(context)
    }

    @Provides
    @Singleton
    fun provideBackupManager(
        @ApplicationContext context: Context,
        fileStorageManager: FileStorageManager
    ): BackupManager {
        return BackupManager(context, fileStorageManager)
    }

    @Provides
    @Singleton
    fun providePreferencesManager(@ApplicationContext context: Context): PreferencesManager {
        return PreferencesManager(context)
    }

    @Provides
    @Singleton
    fun provideNoteRepository(
        fileStorageManager: FileStorageManager,
        backupManager: BackupManager
    ): NoteRepository {
        return NoteRepositoryImpl(fileStorageManager, backupManager)
    }
}
