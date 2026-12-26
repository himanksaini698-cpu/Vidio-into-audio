package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConversionRecord
import com.example.domain.FormatUtils
import com.example.media.PlaybackState
import com.example.ui.components.InlineAudioPlayer

@Composable
fun LibraryScreen(
  records: List<ConversionRecord>,
  searchQuery: String,
  expandedRecordId: Long?,
  pendingDeleteRecord: ConversionRecord?,
  playbackState: PlaybackState,
  onSearchQueryChange: (String) -> Unit,
  onToggleExpand: (Long) -> Unit,
  onTogglePlay: (Uri) -> Unit,
  onSeek: (Uri, Long) -> Unit,
  onShare: (Uri, String, String) -> Unit,
  onOpen: (Uri, String) -> Unit,
  onRequestDelete: (ConversionRecord) -> Unit,
  onConfirmDelete: () -> Unit,
  onCancelDelete: () -> Unit,
  onGoConvert: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered = remember(records, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) records
    else records.filter {
      it.fileName.contains(q, ignoreCase = true) ||
        it.format.contains(q, ignoreCase = true) ||
        it.sourceFileName.contains(q, ignoreCase = true)
    }
  }
  val totalBytes = remember(records) { records.sumOf { it.fileSizeBytes } }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 620.dp)
        .padding(horizontal = 20.dp),
    ) {
      if (records.isEmpty()) {
        EmptyLibraryView(onGoConvert = onGoConvert)
      } else {
        Spacer(modifier = Modifier.height(8.dp))

        // Summary line
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.label_library_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "${records.size} · ${FormatUtils.formatFileSize(totalBytes)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Minimalist search bar
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = {
            Text(
              text = stringResource(R.string.label_search_placeholder),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchQueryChange("") },
                modifier = Modifier.testTag("clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            cursorColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("library_search_input"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.label_no_search_results),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            items(filtered, key = { it.id }) { record ->
              val uri = remember(record.outputUri) { Uri.parse(record.outputUri) }
              val isExpanded = expandedRecordId == record.id
              val isThisPlaying = playbackState.activeUri == uri && playbackState.isPlaying
              val isThisActive = playbackState.activeUri == uri

              LibraryRow(
                record = record,
                isExpanded = isExpanded,
                isPlaying = isThisPlaying,
                positionMs = if (isThisActive) playbackState.positionMs else 0L,
                durationMs = if (isThisActive && playbackState.durationMs > 0L) {
                  playbackState.durationMs
                } else {
                  record.durationMs
                },
                onToggleExpand = { onToggleExpand(record.id) },
                onTogglePlay = { onTogglePlay(uri) },
                onSeek = { pos -> onSeek(uri, pos) },
                onShare = { onShare(uri, record.mimeType, record.fileName) },
                onOpen = { onOpen(uri, record.mimeType) },
                onDelete = { onRequestDelete(record) },
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
          }
        }
      }
    }
  }

  if (pendingDeleteRecord != null) {
    AlertDialog(
      onDismissRequest = onCancelDelete,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
      textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      title = {
        Text(
          text = stringResource(R.string.label_delete_title),
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.label_delete_message),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = onConfirmDelete,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text(text = stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(
          onClick = onCancelDelete,
          modifier = Modifier.testTag("cancel_delete_button"),
        ) {
          Text(
            text = stringResource(R.string.label_keep),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
    )
  }
}

@Composable
private fun LibraryRow(
  record: ConversionRecord,
  isExpanded: Boolean,
  isPlaying: Boolean,
  positionMs: Long,
  durationMs: Long,
  onToggleExpand: () -> Unit,
  onTogglePlay: () -> Unit,
  onSeek: (Long) -> Unit,
  onShare: () -> Unit,
  onOpen: () -> Unit,
  onDelete: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onToggleExpand)
      .padding(vertical = 12.dp)
      .testTag("library_item_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onTogglePlay,
        modifier = Modifier
          .size(48.dp)
          .testTag("library_play_${record.id}"),
        shape = CircleShape,
        color = if (isPlaying) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (isPlaying) {
          MaterialTheme.colorScheme.onPrimary
        } else {
          MaterialTheme.colorScheme.onSurface
        },
        border = if (isPlaying) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = record.fileName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = record.format,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = " · ${FormatUtils.formatFileSize(record.fileSizeBytes)} · ${FormatUtils.formatDuration(record.durationMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      IconButton(
        onClick = onShare,
        modifier = Modifier.testTag("library_share_${record.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Share,
          contentDescription = stringResource(R.string.cd_share_audio),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
    }

    AnimatedVisibility(
      visible = isExpanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Column(modifier = Modifier.padding(top = 12.dp)) {
        InlineAudioPlayer(
          isPlaying = isPlaying,
          positionMs = positionMs,
          durationMs = durationMs,
          onTogglePlay = onTogglePlay,
          onSeek = onSeek,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onOpen,
            modifier = Modifier.testTag("library_open_${record.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_open),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          TextButton(
            onClick = onDelete,
            modifier = Modifier.testTag("library_delete_${record.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_delete),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyLibraryView(onGoConvert: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      modifier = Modifier.size(64.dp),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Outlined.AudioFile,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(26.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = stringResource(R.string.label_library_empty_title),
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = stringResource(R.string.label_library_empty_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 290.dp),
    )

    Spacer(modifier = Modifier.height(28.dp))

    Button(
      onClick = onGoConvert,
      shape = RoundedCornerShape(24.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
      modifier = Modifier
        .height(48.dp)
        .testTag("empty_library_convert_button"),
    ) {
      Text(
        text = stringResource(R.string.action_go_convert),
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}
