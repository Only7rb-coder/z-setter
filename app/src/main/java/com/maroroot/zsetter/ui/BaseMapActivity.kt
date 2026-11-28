package com.maroroot.zsetter.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import dagger.hilt.android.AndroidEntryPoint
import com.maroroot.zsetter.BuildConfig
import com.maroroot.zsetter.R
import com.maroroot.zsetter.adapter.FavListAdapter
import com.maroroot.zsetter.databinding.ActivityMapBinding
import com.maroroot.zsetter.ui.viewmodel.MainViewModel
import com.maroroot.zsetter.update.UpdateChecker
import com.maroroot.zsetter.utils.JoystickService
import com.maroroot.zsetter.utils.LocationCoordinates
import com.maroroot.zsetter.utils.NotificationsChannel
import com.maroroot.zsetter.utils.PrefManager
import com.maroroot.zsetter.utils.ext.isNetworkConnected
import com.maroroot.zsetter.utils.ext.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException

@AndroidEntryPoint
abstract class BaseMapActivity : AppCompatActivity() {
    protected var lat = 40.7128
    protected var lon = -74.0060
    protected val viewModel by viewModels<MainViewModel>()
    protected val binding by lazy { ActivityMapBinding.inflate(layoutInflater) }

    private val notificationsChannel by lazy { NotificationsChannel() }
    private val favListAdapter = FavListAdapter()
    private var xposedDialog: AlertDialog? = null
    private var favoritesDialog: AlertDialog? = null
    private var favoritesEmptyView: TextView? = null
    private var downloadJob: Job? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    protected abstract fun getActivityInstance(): BaseMapActivity
    protected abstract fun hasMarker(): Boolean
    protected abstract fun initializeMap()
    protected abstract fun setupButtons()
    protected abstract fun moveMapToNewLocation(moveNewLocation: Boolean)

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            getLastLocation()
        } else {
            showToast(getString(R.string.location_permission_required))
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(binding.root)
        lat = viewModel.getLat
        lon = viewModel.getLng
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setSupportActionBar(binding.toolbar)
        setupWindowInsets()
        setupDrawer()
        setupNavigation()
        observeModuleState()
        observeFavorites()
        observeUpdates()
        initializeMap()
        setupButtons()
        updateStateUi()
        updateCoordinateUi()
        viewModel.checkForUpdates()
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateXposedState()
        updateStateUi()
    }

    override fun onDestroy() {
        if (::fusedLocationClient.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        xposedDialog?.dismiss()
        favoritesDialog?.dismiss()
        downloadJob?.cancel()
        super.onDestroy()
    }

    private fun setupWindowInsets() {
        val extraBottomPadding = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContent) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.topContent.updatePadding(top = bars.top)
            binding.bottomControls.updatePadding(bottom = bars.bottom + extraBottomPadding)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.navView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }
    }

    private fun setupDrawer() {
        supportActionBar?.setDisplayShowTitleEnabled(false)
        val drawerToggle = ActionBarDrawerToggle(
            this,
            binding.container,
            binding.toolbar,
            R.string.drawer_open,
            R.string.drawer_close,
        )
        binding.container.addDrawerListener(drawerToggle)
        drawerToggle.syncState()
    }

    private fun setupNavigation() {
        binding.search.searchBox.setOnEditorActionListener { view, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            val query = view.text.toString().trim()
            if (query.isNotEmpty()) search(query)
            true
        }
        binding.navView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.get_favorite -> openFavoriteListDialog()
                R.id.control_panel -> startActivity(Intent(this, ControlPanelActivity::class.java))
                R.id.settings -> startActivity(Intent(this, ActivitySettings::class.java))
                R.id.about -> showAboutDialog()
            }
            binding.container.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun search(query: String) {
        val coordinateResult = LocationCoordinates.parse(query)?.let { (latitude, longitude) ->
            SearchProgress.Complete(latitude, longitude)
        }
        if (coordinateResult == null && !isNetworkConnected()) {
            showToast(getString(R.string.no_internet))
            return
        }
        val progress = binding.search.searchProgress
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            when (val result = coordinateResult ?: searchAddress(query)) {
                is SearchProgress.Complete -> {
                    lat = result.lat
                    lon = result.lon
                    updateCoordinateUi()
                    moveMapToNewLocation(true)
                }
                is SearchProgress.Fail -> showToast(result.error)
            }
            progress.visibility = View.GONE
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun searchAddress(query: String): SearchProgress = withContext(Dispatchers.IO) {
        LocationCoordinates.parse(query)?.let { (latitude, longitude) ->
            return@withContext SearchProgress.Complete(latitude, longitude)
        }
        if (!Geocoder.isPresent()) {
            return@withContext SearchProgress.Fail(getString(R.string.geocoder_unavailable))
        }
        try {
            val addresses: List<Address>? = Geocoder(getActivityInstance()).getFromLocationName(query, 1)
            val address = addresses?.firstOrNull()
            if (address == null) {
                SearchProgress.Fail(getString(R.string.address_not_found))
            } else {
                SearchProgress.Complete(address.latitude, address.longitude)
            }
        } catch (error: IOException) {
            Timber.w(error, "Geocoder network failure")
            SearchProgress.Fail(getString(R.string.no_internet))
        } catch (error: Exception) {
            Timber.w(error, "Geocoder failure")
            SearchProgress.Fail(getString(R.string.address_not_found))
        }
    }

    private fun observeModuleState() {
        viewModel.isXposed.observe(this) { active ->
            updateStateUi()
            xposedDialog?.dismiss()
            xposedDialog = null
            if (!active) {
                xposedDialog = MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.error_xposed_module_missing)
                    .setMessage(R.string.error_xposed_module_missing_desc)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            }
        }
    }

    private fun observeFavorites() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allFavList.collect { favorites ->
                    favListAdapter.submitList(favorites)
                    favoritesEmptyView?.visibility = if (favorites.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun observeUpdates() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.update.collect { update ->
                    if (update != null) showUpdateDialog(update)
                }
            }
        }
    }

    protected fun updateStateUi() {
        val sharingAvailable = PrefManager.isPreferenceSharingAvailable
        val active = sharingAvailable && PrefManager.isStarted
        binding.statusText.setText(if (active) R.string.status_active else R.string.status_ready)
        binding.startButton.visibility = if (active) View.GONE else View.VISIBLE
        binding.stopButton.visibility = if (active) View.VISIBLE else View.GONE
        binding.moduleStatusText.visibility = if (sharingAvailable && viewModel.isXposed.value != false) {
            View.GONE
        } else {
            View.VISIBLE
        }
        binding.moduleStatusText.setText(
            if (!sharingAvailable) R.string.error_preferences_unavailable
            else R.string.error_xposed_module_missing,
        )
        if (active && PrefManager.isJoystickEnabled && Settings.canDrawOverlays(this)) {
            runCatching { startService(Intent(this, JoystickService::class.java)) }
                .onFailure { Timber.w(it, "Unable to start joystick") }
        } else {
            stopService(Intent(this, JoystickService::class.java))
        }
    }

    protected fun updateOverride(start: Boolean, onSuccess: () -> Unit) {
        if (!LocationCoordinates.isValid(lat, lon)) {
            showToast(getString(R.string.invalid_coordinates))
            return
        }
        if (!PrefManager.isPreferenceSharingAvailable) {
            showToast(getString(R.string.error_preferences_unavailable))
            updateStateUi()
            return
        }
        binding.startButton.isEnabled = false
        binding.stopButton.isEnabled = false
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { viewModel.update(start, lat, lon) }
            if (!saved) {
                showToast(getString(R.string.error_preferences_save))
            } else {
                updateStateUi()
                onSuccess()
            }
            binding.startButton.isEnabled = true
            binding.stopButton.isEnabled = true
        }
    }

    protected fun updateCoordinateUi() {
        binding.coordinatesText.text = LocationCoordinates.format(lat, lon)
    }

    protected fun showAboutDialog() {
        val view = layoutInflater.inflate(R.layout.about, null)
        view.findViewById<TextView>(R.id.design_about_title).setText(R.string.app_name)
        view.findViewById<TextView>(R.id.design_about_version).text =
            getString(R.string.version_format, BuildConfig.VERSION_NAME)
        view.findViewById<TextView>(R.id.design_about_info).setText(R.string.about_info)
        view.findViewById<TextView>(R.id.design_about_developer).setText(R.string.developer_credit)
        MaterialAlertDialogBuilder(this)
            .setView(view)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    protected fun addFavoriteDialog() {
        if (!hasMarker()) {
            showToast(getString(R.string.location_not_select))
            return
        }
        val view = layoutInflater.inflate(R.layout.dialog, null)
        val editText = view.findViewById<EditText>(R.id.search_edittxt)
        editText.hint = LocationCoordinates.format(lat, lon)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.add_fav_dialog_title)
            .setView(view)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.dialog_button_add) { _, _ ->
                lifecycleScope.launch {
                    val id = viewModel.storeFavorite(editText.text.toString().trim(), lat, lon)
                    showToast(getString(if (id == -1L) R.string.cant_save else R.string.save))
                }
            }
            .show()
    }

    private fun openFavoriteListDialog() {
        val view = layoutInflater.inflate(R.layout.fav, null)
        val recyclerView = view.findViewById<RecyclerView>(R.id.favorites_list)
        favoritesEmptyView = view.findViewById(R.id.favorites_empty)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = favListAdapter
        favoritesEmptyView?.visibility = if (viewModel.allFavList.value.isEmpty()) View.VISIBLE else View.GONE
        favListAdapter.onItemClick = { favorite ->
            lat = favorite.lat
            lon = favorite.lng
            updateCoordinateUi()
            moveMapToNewLocation(true)
            favoritesDialog?.dismiss()
        }
        favListAdapter.onItemDelete = viewModel::deleteFavorite
        favoritesDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.favorites)
            .setView(view)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        favoritesDialog?.setOnDismissListener { favoritesEmptyView = null }
        favoritesDialog?.show()
    }

    private fun showUpdateDialog(update: UpdateChecker.Update) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.update_available)
            .setMessage(update.changelog)
            .setNegativeButton(R.string.later) { _, _ -> viewModel.clearUpdate() }
            .setPositiveButton(R.string.update_button) { _, _ -> showDownloadDialog(update) }
            .setOnDismissListener { viewModel.clearUpdate() }
            .show()
    }

    private fun showDownloadDialog(update: UpdateChecker.Update) {
        val view = layoutInflater.inflate(R.layout.update_dialog, null)
        val progress = view.findViewById<LinearProgressIndicator>(R.id.update_download_progress)
        val dialog = MaterialAlertDialogBuilder(this).setView(view).create()
        view.findViewById<View>(R.id.update_download_cancel).setOnClickListener {
            viewModel.cancelDownload()
            downloadJob?.cancel()
            dialog.dismiss()
        }
        downloadJob?.cancel()
        downloadJob = lifecycleScope.launch {
            viewModel.downloadState.collect { state ->
                when (state) {
                    is MainViewModel.State.Downloading -> {
                        progress.isIndeterminate = state.progress == 0
                        progress.progress = state.progress
                    }
                    is MainViewModel.State.Done -> {
                        viewModel.openPackageInstaller(getActivityInstance(), state.fileUri)
                        viewModel.clearUpdate()
                        dialog.dismiss()
                    }
                    MainViewModel.State.Failed -> {
                        showToast(getString(R.string.bs_update_download_failed))
                        dialog.dismiss()
                    }
                    MainViewModel.State.Idle -> Unit
                }
            }
        }
        dialog.setOnDismissListener {
            downloadJob?.cancel()
            if (viewModel.downloadState.value is MainViewModel.State.Downloading) {
                viewModel.cancelDownload()
            }
        }
        dialog.show()
        viewModel.startDownload(update)
    }

    protected fun showStartNotification(address: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val launchIntent = Intent(this, getActivityInstance()::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notificationsChannel.showNotification(this) {
            it.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.location_set))
                .setContentText(address)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_EVENT)
                .priority = NotificationCompat.PRIORITY_DEFAULT
        }
    }

    protected fun cancelNotification() = notificationsChannel.cancelLocationNotification(this)

    @SuppressLint("MissingPermission")
    protected fun getLastLocation() {
        if (!hasLocationPermission()) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
            return
        }
        if (!isLocationEnabled()) {
            showToast(getString(R.string.turn_on_location))
            runCatching { startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
            return
        }
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location == null) requestNewLocationData() else applyCurrentLocation(location)
            }
            .addOnFailureListener {
                Timber.w(it, "Unable to read last location")
                showToast(getString(R.string.location_unavailable))
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestNewLocationData() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMaxUpdates(1)
            .build()
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let(::applyCurrentLocation)
                ?: showToast(getString(R.string.location_unavailable))
        }
    }

    private fun applyCurrentLocation(location: Location) {
        lat = location.latitude
        lon = location.longitude
        updateCoordinateUi()
        moveMapToNewLocation(true)
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun isLocationEnabled(): Boolean {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

private sealed class SearchProgress {
    data class Complete(val lat: Double, val lon: Double) : SearchProgress()
    data class Fail(val error: String) : SearchProgress()
}
