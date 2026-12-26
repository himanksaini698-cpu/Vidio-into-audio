package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_records")
data class ConversionRecord(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val fileName: String,
  val sourceFileName: String,
  val outputUri: String,
  val format: String,
  val mimeType: String,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val bitrateKbps: Int,
  val sampleRate: Int,
  val channelCount: Int,
  val savedToPublicMusic: Boolean,
  val usedStreamCopy: Boolean,
  val createdAt: Long = System.currentTimeMillis(),
)
