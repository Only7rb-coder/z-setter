package io.github.jqssun.gpssetter.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import io.github.jqssun.gpssetter.R
import io.github.jqssun.gpssetter.utils.ext.getAddress
import io.github.jqssun.gpssetter.utils.ext.showToast
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.OnMapReadyCallback
import org.maplibre.android.maps.SupportMapFragment
import timber.log.Timber

typealias CustomLatLng = LatLng

class MapActivity : BaseMapActivity(), OnMapReadyCallback, MapLibreMap.OnMapClickListener {
    private lateinit var map: MapLibreMap
    private var selectedPoint: LatLng = LatLng(lat, lon)
    private var marker: Marker? = null

    override fun getActivityInstance(): BaseMapActivity = this
    override fun hasMarker(): Boolean = marker != null

    override fun initializeMap() {
        MapLibre.getInstance(this)
        val fragment = SupportMapFragment.newInstance()
        supportFragmentManager.beginTransaction().replace(R.id.map, fragment).commit()
        fragment.getMapAsync(this)
        binding.startButton.isEnabled = false
    }

    override fun onMapReady(mapLibreMap: MapLibreMap) {
        map = mapLibreMap
        selectedPoint = LatLng(lat, lon)
        map.uiSettings.setAllGesturesEnabled(true)
        map.uiSettings.setCompassEnabled(true)
        map.uiSettings.setLogoEnabled(true)
        map.uiSettings.setAttributionEnabled(true)
        map.uiSettings.setAttributionMargins(16, 0, 0, 24)
        map.setStyle(MAP_STYLE) { style ->
            enableMyLocationIfPermitted(style)
        }
        if (viewModel.isStarted) updateMarker(selectedPoint)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(selectedPoint, 12.0))
        map.addOnMapClickListener(this)
        binding.startButton.isEnabled = true
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationIfPermitted(style: org.maplibre.android.maps.Style) {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) return
        runCatching {
            map.locationComponent.apply {
                activateLocationComponent(
                    LocationComponentActivationOptions.builder(this@MapActivity, style)
                        .useDefaultLocationEngine(true)
                        .build(),
                )
                isLocationComponentEnabled = true
                cameraMode = CameraMode.TRACKING
                renderMode = RenderMode.COMPASS
            }
        }.onFailure { Timber.w(it, "Unable to enable MapLibre location component") }
    }

    override fun onMapClick(point: LatLng): Boolean {
        selectedPoint = point
        lat = point.latitude
        lon = point.longitude
        updateMarker(point)
        updateCoordinateUi()
        map.animateCamera(CameraUpdateFactory.newLatLng(point))
        return true
    }

    override fun moveMapToNewLocation(moveNewLocation: Boolean) {
        if (!moveNewLocation) return
        selectedPoint = LatLng(lat, lon)
        if (!::map.isInitialized) return
        updateMarker(selectedPoint)
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(selectedPoint).zoom(12.0).build(),
            ),
        )
    }

    private fun updateMarker(point: LatLng) {
        if (marker == null) {
            marker = map.addMarker(MarkerOptions().position(point))
        } else {
            marker?.position = point
        }
    }

    override fun setupButtons() {
        binding.addfavorite.setOnClickListener { addFavoriteDialog() }
        binding.getlocation.setOnClickListener { getLastLocation() }
        binding.startButton.setOnClickListener {
            if (!viewModel.update(true, lat, lon)) {
                showToast(getString(R.string.invalid_coordinates))
                return@setOnClickListener
            }
            selectedPoint = LatLng(lat, lon)
            if (::map.isInitialized) updateMarker(selectedPoint)
            updateStateUi()
            showToast(getString(R.string.location_set))
            lifecycleScope.launch {
                showStartNotification(selectedPoint.getAddress(getActivityInstance()))
            }
        }
        binding.stopButton.setOnClickListener {
            viewModel.update(false, lat, lon)
            marker?.remove()
            marker = null
            updateStateUi()
            cancelNotification()
            showToast(getString(R.string.location_unset))
        }
    }

    private companion object {
        const val MAP_STYLE = "https://demotiles.maplibre.org/style.json"
    }
}
