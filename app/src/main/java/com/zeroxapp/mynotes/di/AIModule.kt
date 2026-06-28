package com.zeroxapp.mynotes.di

import com.zeroxapp.mynotes.ai.repository.AIRepository
import com.zeroxapp.mynotes.ai.repository.ConversationManager
import com.zeroxapp.mynotes.ai.service.AIProvider
import com.zeroxapp.mynotes.ai.service.NvidiaNimsService
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AIModule {

    @Binds
    @Singleton
    abstract fun bindAIProvider(impl: NvidiaNimsService): AIProvider
}

@Module
@InstallIn(SingletonComponent::class)
object AIProviderModule {

    @Provides
    @Singleton
    fun provideConversationManager(): ConversationManager = ConversationManager()
}
