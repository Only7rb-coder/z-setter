package com.maroroot.zsetter.ui.viewmodel

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.maroroot.zsetter.BuildConfig
import com.maroroot.zsetter.R
import com.maroroot.zsetter.repository.FavoriteRepository
import com.maroroot.zsetter.room.Favorite
import com.maroroot.zsetter.update.UpdateChecker
import com.maroroot.zsetter.utils.LocationCoordinates
import com.maroroot.zsetter.utils.PrefManager
import com.maroroot.zsetter.utils.ext.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class MainViewModel @Inject constructor(
    private val favoriteRepository: FavoriteRepository,
    private val prefManager: PrefManager,
    private val updateChecker: UpdateChecker,
    private val downloadManager: DownloadManager,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {
    val getLat: Double get() = prefManager.getLat
    val getLng: Double get() = prefManager.getLng
    val isStarted: Boolean get() = prefManager.isStarted
    val isPreferenceSharingAvailable: Boolean get() = prefManager.isPreferenceSharingAvailable
    val mapType: Int get() = prefManager.mapType

    val allFavList = favoriteRepository.favorites.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val _isXposed = MutableLiveData(true)
    val isXposed: LiveData<Boolean> = _isXposed

    /** LSPosed hooks this method and skips the assignment when the module is active. */
    fun updateXposedState() {
        _isXposed.value = false
    }

    private val _update = MutableStateFlow<UpdateChecker.Update?>(null)
    val update = _update.asStateFlow()

    fun checkForUpdates() {
        if (!prefManager.isUpdateEnabled || _update.value != null) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { updateChecker.clearCachedDownloads(appContext) }
            _update.value = updateChecker.getLatestRelease()
        }
    }

    fun clearUpdate() {
        _update.value = null
    }

    fun update(start: Boolean, latitude: Double, longitude: Double): Boolean =
        prefManager.update(start, latitude, longitude)

    suspend fun storeFavorite(address: String, latitude: Double, longitude: Double): Long =
        withContext(Dispatchers.IO) {
            val displayName = address.ifBlank { LocationCoordinates.format(latitude, longitude) }
            favoriteRepository.add(Favorite(address = displayName, lat = latitude, lng = longitude))
        }

    fun deleteFavorite(favorite: Favorite) {
        viewModelScope.launch(Dispatchers.IO) { favoriteRepository.delete(favorite) }
    }

    private var requestId: Long? = null
    private var downloadFile: File? = null
    private var receiverRegistered = false
    private var observerRegistered = false
    private val _downloadState = MutableStateFlow<State>(State.Idle)
    val downloadState = _downloadState.asStateFlow()

    private val downloadStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = requestId ?: return
            if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != id) return
            viewModelScope.launch {
                val successful = runCatching {
                    downloadManager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                        cursor.moveToFirst() &&
                            cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                            DownloadManager.STATUS_SUCCESSFUL
                    } == true
                }.getOrDefault(false)
                val file = downloadFile
                if (successful && file?.isFile == true) {
                    val uri = FileProvider.getUriForFile(
                        appContext,
                        BuildConfig.APPLICATION_ID + ".provider",
                        file,
                    )
                    cleanupDownloadRegistration()
                    _downloadState.emit(State.Done(uri))
                } else {
                    cleanupDownloadRegistration()
                    _downloadState.emit(State.Failed)
                }
            }
        }
    }

    private val downloadObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val id = requestId ?: return
            viewModelScope.launch {
                val progress = runCatching {
                    downloadManager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                        if (!cursor.moveToFirst()) return@use 0
                        val size = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        if (size > 0) (downloaded * 100.0 / size).roundToInt() else 0
                    } ?: 0
                }.getOrDefault(0)
                _downloadState.emit(State.Downloading(progress.coerceIn(0, 100)))
            }
        }
    }

    fun startDownload(update: UpdateChecker.Update) {
        if (_downloadState.value !is State.Idle) return
        viewModelScope.launch {
            runCatching {
                val downloadFolder = File(appContext.externalCacheDir, "updates").apply { mkdirs() }
                val file = File(downloadFolder, update.assetName)
                require(file.canonicalFile.parentFile == downloadFolder.canonicalFile) { "Invalid update asset name" }
                downloadFile = file
                ContextCompat.registerReceiver(
                    appContext,
                    downloadStateReceiver,
                    IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                    ContextCompat.RECEIVER_EXPORTED,
                )
                receiverRegistered = true
                appContext.contentResolver.registerContentObserver(
                    Uri.parse("content://downloads/my_downloads"),
                    true,
                    downloadObserver,
                )
                observerRegistered = true
                requestId = DownloadManager.Request(Uri.parse(update.assetUrl)).apply {
                    setDescription(appContext.getString(R.string.download_manager_description))
                    setTitle(appContext.getString(R.string.app_name))
                    setDestinationUri(Uri.fromFile(file))
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                }.let(downloadManager::enqueue)
                _downloadState.emit(State.Downloading(0))
            }.onFailure { error ->
                Timber.w(error, "Unable to start update download")
                cleanupDownloadRegistration()
                _downloadState.emit(State.Failed)
            }
        }
    }

    fun openPackageInstaller(context: Context, uri: Uri) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            })
        }.onFailure {
            Timber.w(it, "Unable to open package installer")
            context.showToast(context.getString(R.string.app_update_failed))
        }
    }

    fun cancelDownload() {
        requestId?.let { downloadManager.remove(it) }
        cleanupDownloadRegistration()
        downloadFile?.delete()
        _downloadState.value = State.Idle
    }

    private fun cleanupDownloadRegistration() {
        if (receiverRegistered) runCatching { appContext.unregisterReceiver(downloadStateReceiver) }
        if (observerRegistered) runCatching { appContext.contentResolver.unregisterContentObserver(downloadObserver) }
        receiverRegistered = false
        observerRegistered = false
        requestId = null
    }

    override fun onCleared() {
        cleanupDownloadRegistration()
        super.onCleared()
    }

    sealed class State {
        data object Idle : State()
        data class Downloading(val progress: Int) : State()
        data class Done(val fileUri: Uri) : State()
        data object Failed : State()
    }
}
