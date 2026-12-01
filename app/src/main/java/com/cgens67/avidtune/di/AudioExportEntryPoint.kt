package com.cgens67.avidtune.di

import com.cgens67.avidtune.playback.AudioExportManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AudioExportEntryPoint {
    fun audioExportManager(): AudioExportManager
}
