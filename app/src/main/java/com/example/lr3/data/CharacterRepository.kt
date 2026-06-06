package com.example.lr3.data

import com.example.lr3.data.local.FavouriteDao
import com.example.lr3.data.local.FavouriteEntity
import com.example.lr3.data.remote.CharacterApi
import com.example.lr3.data.remote.toDomain
import com.example.lr3.model.Character
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CharacterRepository @Inject constructor(
    private val api: CharacterApi,
    private val favouriteDao: FavouriteDao
) {
    suspend fun searchCharacters(query: String, page: Int, status: String = ""): List<Character> {
        val favouriteIds = favouriteDao.getAll().map { it.id }.toSet()
        return try {
            api.getCharacters(query, page, status).results.map { dto ->
                dto.toDomain(isFavourite = dto.id in favouriteIds)
            }
        } catch (e: HttpException) {
            if (e.code() == 404) emptyList() else throw e
        }
    }

    suspend fun getCharacter(id: Int): Character {
        val isFav = favouriteDao.isFavourite(id)
        return api.getCharacterById(id).toDomain(isFavourite = isFav)
    }

    suspend fun getFavourites(): List<Character> {
        return favouriteDao.getAll().map { entity ->
            Character(
                id = entity.id,
                name = entity.name,
                status = entity.status,
                species = entity.species,
                type = entity.type,
                gender = entity.gender,
                originName = entity.originName,
                locationName = entity.locationName,
                episodeCount = entity.episodeCount,
                created = entity.created,
                isFavourite = true
            )
        }
    }

    suspend fun toggleFavourite(character: Character) {
        if (character.isFavourite) {
            favouriteDao.deleteById(character.id)
        } else {
            favouriteDao.insert(
                FavouriteEntity(
                    id = character.id,
                    name = character.name,
                    status = character.status,
                    species = character.species,
                    type = character.type,
                    gender = character.gender,
                    originName = character.originName,
                    locationName = character.locationName,
                    episodeCount = character.episodeCount,
                    created = character.created
                )
            )
        }
    }
}
