package com.maroroot.zsetter.repository

import com.maroroot.zsetter.room.Favorite
import com.maroroot.zsetter.room.FavoriteDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class FavoriteRepository @Inject constructor(private val favoriteDao: FavoriteDao) {
    val favorites: Flow<List<Favorite>> = favoriteDao.getAllFavorites()

    suspend fun add(favorite: Favorite): Long = favoriteDao.insert(favorite)

    suspend fun delete(favorite: Favorite) = favoriteDao.delete(favorite)
}
