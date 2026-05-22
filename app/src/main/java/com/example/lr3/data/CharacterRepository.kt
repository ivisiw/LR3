package com.example.lr3.data

import com.example.lr3.NetworkModule
import com.example.lr3.data.remote.CharacterApi
import com.example.lr3.data.remote.toDomain
import com.example.lr3.model.Character
import retrofit2.HttpException

class CharacterRepository(
    private val api: CharacterApi = NetworkModule.api
) {
    suspend fun searchCharacters(query: String, page: Int, status: String = ""): List<Character> {
        return try {
            api.getCharacters(query, page, status).results.map { it.toDomain() }
        } catch (e: HttpException) {
            if (e.code() == 404) emptyList() else throw e
        }
    }

    suspend fun getCharacter(id: Int): Character {
        return api.getCharacterById(id).toDomain()
    }
}
