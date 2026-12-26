package com.example.data

import kotlinx.coroutines.flow.Flow

class ConversionRepository(private val dao: ConversionDao) {
  val history: Flow<List<ConversionRecord>> = dao.observeAll()

  suspend fun save(record: ConversionRecord): Long = dao.insert(record)

  suspend fun deleteById(id: Long) = dao.deleteById(id)
}
