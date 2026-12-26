package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.ConverterPhase
import com.example.ui.ExtractViewModel
import com.example.ui.components.ExtractBrandMark
import com.example.ui.components.openAudioFile
import com.example.ui.components.shareAudioFile
import com.example.ui.screens.ConvertScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.theme.ExtractTheme

class MainActivity : ComponentActivity() {

  private val viewModel: ExtractViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleSharedVideoIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
      val historyRecords by viewModel.historyRecords.collectAsStateWithLifecycle()

      DisposableEffect(uiState.darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (uiState.darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
          navigationBarStyle = if (uiState.darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      ExtractTheme(darkTheme = uiState.darkTheme) {
        ExtractAppShell(
          uiState = uiState,
          playbackState = playbackState,
          historyRecords = historyRecords,
          viewModel = viewModel,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleSharedVideoIntent(intent)
  }

  private fun handleSharedVideoIntent(intent: Intent?) {
    if (intent?.action != Intent.ACTION_SEND) return
    val type = intent.type.orEmpty()
    if (!type.startsWith("video/")) return
    val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
      @Suppress("DEPRECATION")
      intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }
    if (uri != null) {
      viewModel.onVideoSelected(uri)
      intent.action = null
    }
  }
}

@Composable
private fun ExtractAppShell(
  uiState: com.example.ui.ExtractUiState,
  playbackState: com.example.media.PlaybackState,
  historyRecords: List<com.example.data.ConversionRecord>,
  viewModel: ExtractViewModel,
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  // Zero-permission Android Photo Picker for videos
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) viewModel.onVideoSelected(uri)
  }

  // Document picker fallback for videos in folders/drives
  val documentPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) viewModel.onVideoSelected(uri)
  }

  // Back navigation between tabs / sub-states
  BackHandler(enabled = uiState.currentTab == AppTab.LIBRARY) {
    viewModel.selectTab(AppTab.CONVERT)
  }
  BackHandler(
    enabled = uiState.currentTab == AppTab.CONVERT &&
      (uiState.phase is ConverterPhase.Ready || uiState.phase is ConverterPhase.Complete),
  ) {
    viewModel.clearSelectedVideo()
  }

  // Display errors via sleek monochrome snackbar
  val errorRes = uiState.errorMessageRes
  LaunchedEffect(errorRes) {
    if (errorRes != null) {
      snackbarHostState.showSnackbar(context.getString(errorRes))
      viewModel.dismissError()
    }
  }

  val onPickVideo = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
    )
  }
  val onBrowseFiles = {
    documentPickerLauncher.launch(arrayOf("video/*"))
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    val useNavRail = maxWidth >= 840.dp

    if (useNavRail) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars),
      ) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.background,
          header = {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            ) {
              ExtractBrandMark(modifier = Modifier.size(26.dp))
            }
          },
        ) {
          NavigationRailItem(
            selected = uiState.currentTab == AppTab.CONVERT,
            onClick = { viewModel.selectTab(AppTab.CONVERT) },
            icon = {
              Icon(
                imageVector = if (uiState.currentTab == AppTab.CONVERT) {
                  Icons.Filled.GraphicEq
                } else {
                  Icons.Outlined.GraphicEq
                },
                contentDescription = stringResource(R.string.nav_convert),
              )
            },
            label = { Text(stringResource(R.string.nav_convert)) },
            colors = NavigationRailItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.onPrimary,
              selectedTextColor = MaterialTheme.colorScheme.onBackground,
              indicatorColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.testTag("nav_convert_rail"),
          )
          Spacer(modifier = Modifier.height(8.dp))
          NavigationRailItem(
            selected = uiState.currentTab == AppTab.LIBRARY,
            onClick = { viewModel.selectTab(AppTab.LIBRARY) },
            icon = {
              Icon(
                imageVector = if (uiState.currentTab == AppTab.LIBRARY) {
                  Icons.Filled.LibraryMusic
                } else {
                  Icons.Outlined.LibraryMusic
                },
                contentDescription = stringResource(R.string.nav_library),
              )
            },
            label = { Text(stringResource(R.string.nav_library)) },
            colors = NavigationRailItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.onPrimary,
              selectedTextColor = MaterialTheme.colorScheme.onBackground,
              indicatorColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.testTag("nav_library_rail"),
          )
          Spacer(modifier = Modifier.weight(1f))
          IconButton(
            onClick = viewModel::toggleTheme,
            modifier = Modifier
              .padding(bottom = 12.dp)
              .testTag("theme_toggle_button"),
          ) {
            Icon(
              imageVector = if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
              contentDescription = stringResource(R.string.cd_toggle_theme),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        VerticalDivider(
          modifier = Modifier.fillMaxHeight(),
          color = MaterialTheme.colorScheme.outlineVariant,
        )

        Scaffold(
          modifier = Modifier.weight(1f),
          containerColor = MaterialTheme.colorScheme.background,
          snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
              Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              )
            }
          },
          topBar = {
            MinimalTopBar(
              darkTheme = uiState.darkTheme,
              showThemeToggle = false,
              onToggleTheme = viewModel::toggleTheme,
            )
          },
        ) { innerPadding ->
          TabContent(
            uiState = uiState,
            playbackState = playbackState,
            historyRecords = historyRecords,
            viewModel = viewModel,
            onPickVideo = onPickVideo,
            onBrowseFiles = onBrowseFiles,
            onShare = { uri, mime, name ->
              shareAudioFile(context, uri, mime, name, viewModel::showTransientError)
            },
            onOpen = { uri, mime ->
              openAudioFile(context, uri, mime, viewModel::showTransientError)
            },
            modifier = Modifier.padding(innerPadding),
          )
        }
      }
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            )
          }
        },
        topBar = {
          MinimalTopBar(
            darkTheme = uiState.darkTheme,
            showThemeToggle = true,
            onToggleTheme = viewModel::toggleTheme,
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
          )
        },
        bottomBar = {
          Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.background,
              tonalElevation = 0.dp,
              windowInsets = WindowInsets.navigationBars,
            ) {
              NavigationBarItem(
                selected = uiState.currentTab == AppTab.CONVERT,
                onClick = { viewModel.selectTab(AppTab.CONVERT) },
                icon = {
                  Icon(
                    imageVector = if (uiState.currentTab == AppTab.CONVERT) {
                      Icons.Filled.GraphicEq
                    } else {
                      Icons.Outlined.GraphicEq
                    },
                    contentDescription = stringResource(R.string.nav_convert),
                  )
                },
                label = {
                  Text(
                    text = stringResource(R.string.nav_convert),
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                  selectedTextColor = MaterialTheme.colorScheme.onBackground,
                  indicatorColor = MaterialTheme.colorScheme.primary,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_convert_tab"),
              )
              NavigationBarItem(
                selected = uiState.currentTab == AppTab.LIBRARY,
                onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                icon = {
                  Icon(
                    imageVector = if (uiState.currentTab == AppTab.LIBRARY) {
                      Icons.Filled.LibraryMusic
                    } else {
                      Icons.Outlined.LibraryMusic
                    },
                    contentDescription = stringResource(R.string.nav_library),
                  )
                },
                label = {
                  Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                  selectedTextColor = MaterialTheme.colorScheme.onBackground,
                  indicatorColor = MaterialTheme.colorScheme.primary,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_library_tab"),
              )
            }
          }
        },
      ) { innerPadding ->
        TabContent(
          uiState = uiState,
          playbackState = playbackState,
          historyRecords = historyRecords,
          viewModel = viewModel,
          onPickVideo = onPickVideo,
          onBrowseFiles = onBrowseFiles,
          onShare = { uri, mime, name ->
            shareAudioFile(context, uri, mime, name, viewModel::showTransientError)
          },
          onOpen = { uri, mime ->
            openAudioFile(context, uri, mime, viewModel::showTransientError)
          },
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun MinimalTopBar(
  darkTheme: Boolean,
  showThemeToggle: Boolean,
  onToggleTheme: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(56.dp)
      .padding(horizontal = 20.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      ExtractBrandMark(modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    if (showThemeToggle) {
      IconButton(
        onClick = onToggleTheme,
        modifier = Modifier.testTag("theme_toggle_button"),
      ) {
        Icon(
          imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
          contentDescription = stringResource(R.string.cd_toggle_theme),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun TabContent(
  uiState: com.example.ui.ExtractUiState,
  playbackState: com.example.media.PlaybackState,
  historyRecords: List<com.example.data.ConversionRecord>,
  viewModel: ExtractViewModel,
  onPickVideo: () -> Unit,
  onBrowseFiles: () -> Unit,
  onShare: (Uri, String, String) -> Unit,
  onOpen: (Uri, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = uiState.currentTab,
      transitionSpec = {
        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
      },
      label = "tab_transition",
    ) { tab ->
      when (tab) {
        AppTab.CONVERT -> ConvertScreen(
          phase = uiState.phase,
          playbackState = playbackState,
          onPickVideo = onPickVideo,
          onBrowseFiles = onBrowseFiles,
          onClearVideo = viewModel::clearSelectedVideo,
          onOutputNameChange = viewModel::updateOutputName,
          onFormatChange = viewModel::updateFormat,
          onQualityChange = viewModel::updateQuality,
          onTrimRangeChange = viewModel::updateTrimRange,
          onResetTrim = viewModel::resetTrim,
          onStartConversion = viewModel::startConversion,
          onCancelConversion = viewModel::cancelConversion,
          onTogglePlay = viewModel::togglePlayback,
          onSeek = viewModel::seekTo,
          onShareResult = onShare,
          onOpenResult = onOpen,
        )

        AppTab.LIBRARY -> LibraryScreen(
          records = historyRecords,
          searchQuery = uiState.searchQuery,
          expandedRecordId = uiState.expandedRecordId,
          pendingDeleteRecord = uiState.pendingDeleteRecord,
          playbackState = playbackState,
          onSearchQueryChange = viewModel::updateSearchQuery,
          onToggleExpand = viewModel::toggleExpandedRecord,
          onTogglePlay = viewModel::togglePlayback,
          onSeek = viewModel::seekTo,
          onShare = onShare,
          onOpen = onOpen,
          onRequestDelete = viewModel::requestDeleteRecord,
          onConfirmDelete = viewModel::confirmDeleteRecord,
          onCancelDelete = viewModel::cancelDeleteRecord,
          onGoConvert = {
            viewModel.selectTab(AppTab.CONVERT)
            if (uiState.phase is ConverterPhase.Idle) {
              onPickVideo()
            }
          },
        )
      }
    }
  }
}
