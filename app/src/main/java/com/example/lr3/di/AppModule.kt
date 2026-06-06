package com.example.lr3.di

import android.content.Context
import androidx.room.Room
import com.example.lr3.data.local.AppDatabase
import com.example.lr3.data.local.FavouriteDao
import com.example.lr3.data.remote.CharacterApi
import com.example.lr3.NetworkModule
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "rickandmorty.db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideFavouriteDao(db: AppDatabase): FavouriteDao = db.favouriteDao()

    @Provides
    @Singleton
    fun provideCharacterApi(): CharacterApi = NetworkModule.api
}
