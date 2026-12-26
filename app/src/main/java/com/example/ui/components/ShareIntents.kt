package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

fun shareAudioFile(
  context: Context,
  uri: Uri,
  mimeType: String,
  fileName: String,
  onError: (Int) -> Unit,
) {
  val sendIntent = Intent(Intent.ACTION_SEND).apply {
    type = mimeType
    putExtra(Intent.EXTRA_STREAM, uri)
    putExtra(Intent.EXTRA_TITLE, fileName)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  try {
    context.startActivity(
      Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title)),
    )
  } catch (_: ActivityNotFoundException) {
    onError(R.string.error_no_share_app)
  } catch (_: SecurityException) {
    onError(R.string.error_file_missing)
  }
}

fun openAudioFile(
  context: Context,
  uri: Uri,
  mimeType: String,
  onError: (Int) -> Unit,
) {
  val viewIntent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(uri, mimeType)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  try {
    context.startActivity(
      Intent.createChooser(viewIntent, context.getString(R.string.open_chooser_title)),
    )
  } catch (_: ActivityNotFoundException) {
    onError(R.string.error_no_share_app)
  } catch (_: SecurityException) {
    onError(R.string.error_file_missing)
  }
}
