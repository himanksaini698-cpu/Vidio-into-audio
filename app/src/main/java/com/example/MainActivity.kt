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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.StudioMode
import com.example.ui.SiliconViewModel
import com.example.ui.components.AmbientMeshBackground
import com.example.ui.components.SiliconBgLogo
import com.example.ui.components.shareMediaFile
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageWorkspaceScreen
import com.example.ui.screens.VideoWorkspaceScreen
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SiliconBgTheme
import com.example.ui.theme.SiliconBlue
import com.example.ui.theme.SiliconViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceGlassWhite

class MainActivity : ComponentActivity() {

  private val viewModel: SiliconViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    handleIncomingShare(intent)

    setContent {
      SiliconBgTheme {
        SiliconBgApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingShare(intent)
  }

  private fun handleIncomingShare(intent: Intent?) {
    if (intent?.action != Intent.ACTION_SEND) return
    val mime = intent.type.orEmpty()
    val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
      @Suppress("DEPRECATION")
      intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }
    if (uri != null) {
      when {
        mime.startsWith("image/") -> viewModel.onImageSelected(uri)
        mime.startsWith("video/") -> viewModel.onVideoSelected(uri)
      }
      intent.action = null
    }
  }
}

@Composable
private fun SiliconBgApp(viewModel: SiliconViewModel) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  // Zero-permission Android Photo Pickers
  val imagePicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia(),
  ) { uri -> if (uri != null) viewModel.onImageSelected(uri) }

  val imageDocPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri -> if (uri != null) viewModel.onImageSelected(uri) }

  val videoPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia(),
  ) { uri -> if (uri != null) viewModel.onVideoSelected(uri) }

  val videoDocPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri -> if (uri != null) viewModel.onVideoSelected(uri) }

  val imageBgPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia(),
  ) { uri -> if (uri != null) viewModel.onImageBgPhotoSelected(uri) }

  val videoBgPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia(),
  ) { uri -> if (uri != null) viewModel.onVideoBgPhotoSelected(uri) }

  BackHandler(enabled = uiState.studioMode != StudioMode.HOME) {
    viewModel.navigateTo(StudioMode.HOME)
  }

  val errorRes = uiState.errorMessageRes
  val successRes = uiState.successMessageRes
  LaunchedEffect(errorRes, successRes) {
    when {
      errorRes != null -> {
        snackbarHostState.showSnackbar(context.getString(errorRes))
        viewModel.clearMessages()
      }
      successRes != null -> {
        snackbarHostState.showSnackbar(context.getString(successRes))
        viewModel.clearMessages()
      }
    }
  }

  val onPickImage = {
    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }
  val onBrowseImage = {
    imageDocPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp"))
  }
  val onPickVideo = {
    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
  }
  val onBrowseVideo = {
    videoDocPicker.launch(arrayOf("video/mp4", "video/quicktime", "video/webm", "video/*"))
  }
  val onPickImageBg = {
    imageBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }
  val onPickVideoBg = {
    videoBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }
  val onShare: (Uri, String, String) -> Unit = { uri, mime, fileName ->
    shareMediaFile(context, uri, mime, fileName, viewModel::showError)
  }

  AmbientMeshBackground {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      val showLeftSidebar = maxWidth >= 600.dp

      Box(modifier = Modifier.fillMaxSize()) {
        if (showLeftSidebar) {
          Row(modifier = Modifier.fillMaxSize()) {
            // Compact, minimal, elegant left sidebar — NO settings, NO ads, NO clutter
            CompactLeftSidebar(
              activeMode = uiState.studioMode,
              onSelect = viewModel::navigateTo,
            )

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              StudioContent(
                uiState = uiState,
                onPickImage = onPickImage,
                onBrowseImage = onBrowseImage,
                onPickVideo = onPickVideo,
                onBrowseVideo = onBrowseVideo,
                onPickImageBg = onPickImageBg,
                onPickVideoBg = onPickVideoBg,
                onShare = onShare,
                viewModel = viewModel,
              )
            }
          }
        } else {
          // Mobile-first compact top-left SILICON BG header
          Column(modifier = Modifier.fillMaxSize()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SiliconBgLogo(
                iconSize = 30.dp,
                showText = true,
                modifier = Modifier
                  .clickable { viewModel.navigateTo(StudioMode.HOME) }
                  .testTag("brand_logo_home"),
              )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              StudioContent(
                uiState = uiState,
                onPickImage = onPickImage,
                onBrowseImage = onBrowseImage,
                onPickVideo = onPickVideo,
                onBrowseVideo = onBrowseVideo,
                onPickImageBg = onPickImageBg,
                onPickVideoBg = onPickVideoBg,
                onShare = onShare,
                viewModel = viewModel,
              )
            }
          }
        }

        // Glass snackbar host
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(16.dp),
        ) { data ->
          val isError = uiState.errorMessageRes != null
          Snackbar(
            snackbarData = data,
            containerColor = if (isError) StatusError else InkPrimary,
            contentColor = androidx.compose.ui.graphics.Color.White,
            shape = RoundedCornerShape(14.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CompactLeftSidebar(
  activeMode: StudioMode,
  onSelect: (StudioMode) -> Unit,
) {
  Column(
    modifier = Modifier
      .width(172.dp)
      .fillMaxHeight()
      .background(SurfaceGlassWhite)
      .border(
        width = 1.dp,
        color = BorderHairline.copy(alpha = 0.7f),
      )
      .padding(horizontal = 14.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Top-left animated SILICON BG logo
    SiliconBgLogo(
      iconSize = 32.dp,
      showText = true,
      modifier = Modifier
        .padding(start = 4.dp, bottom = 18.dp)
        .clickable { onSelect(StudioMode.HOME) }
        .testTag("sidebar_logo_home"),
    )

    SidebarNavItem(
      label = stringResource(R.string.nav_home),
      icon = Icons.Outlined.AutoAwesome,
      selected = activeMode == StudioMode.HOME,
      onClick = { onSelect(StudioMode.HOME) },
      testTag = "sidebar_home",
    )
    SidebarNavItem(
      label = stringResource(R.string.nav_image),
      icon = Icons.Outlined.AutoFixHigh,
      selected = activeMode == StudioMode.IMAGE,
      onClick = { onSelect(StudioMode.IMAGE) },
      testTag = "sidebar_image",
    )
    SidebarNavItem(
      label = stringResource(R.string.nav_video),
      icon = Icons.Outlined.MovieFilter,
      selected = activeMode == StudioMode.VIDEO,
      onClick = { onSelect(StudioMode.VIDEO) },
      testTag = "sidebar_video",
    )

    Spacer(modifier = Modifier.weight(1f))
  }
}

@Composable
private fun SidebarNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val bg = if (selected) {
    Brush.linearGradient(listOf(SiliconBlue.copy(alpha = 0.14f), SiliconViolet.copy(alpha = 0.12f)))
  } else {
    Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Transparent))
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) SiliconBlue else InkSecondary,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (selected) InkPrimary else InkSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun StudioContent(
  uiState: com.example.ui.SiliconUiState,
  onPickImage: () -> Unit,
  onBrowseImage: () -> Unit,
  onPickVideo: () -> Unit,
  onBrowseVideo: () -> Unit,
  onPickImageBg: () -> Unit,
  onPickVideoBg: () -> Unit,
  onShare: (Uri, String, String) -> Unit,
  viewModel: SiliconViewModel,
) {
  AnimatedContent(
    targetState = uiState.studioMode,
    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
    label = "studio_mode",
  ) { mode ->
    when (mode) {
      StudioMode.HOME -> HomeScreen(
        onSelectImage = onPickImage,
        onBrowseImage = onBrowseImage,
        onSelectVideo = onPickVideo,
        onBrowseVideo = onBrowseVideo,
      )

      StudioMode.IMAGE -> ImageWorkspaceScreen(
        phase = uiState.imagePhase,
        onPickImage = onPickImage,
        onPickBgImage = onPickImageBg,
        onToggleCompare = viewModel::toggleCompareMode,
        onSplitChange = viewModel::updateSplitFraction,
        onSelectBgMode = viewModel::selectImageBgMode,
        onSelectBgColor = viewModel::selectImageBgColor,
        onEdgeFeatherChange = viewModel::updateEdgeFeather,
        onExport = viewModel::exportCurrentImage,
        onShare = onShare,
        onReset = viewModel::resetImageWorkspace,
        onBackHome = { viewModel.navigateTo(StudioMode.HOME) },
      )

      StudioMode.VIDEO -> VideoWorkspaceScreen(
        phase = uiState.videoPhase,
        onPickVideo = onPickVideo,
        onPickBgImage = onPickVideoBg,
        onSelectQuality = viewModel::selectVideoQuality,
        onSelectBgColor = viewModel::selectVideoBgColor,
        onStartProcessing = viewModel::startVideoProcessing,
        onCancelProcessing = viewModel::cancelVideoProcessing,
        onShare = onShare,
        onReset = viewModel::resetVideoWorkspace,
        onBackHome = { viewModel.navigateTo(StudioMode.HOME) },
      )
    }
  }
}
