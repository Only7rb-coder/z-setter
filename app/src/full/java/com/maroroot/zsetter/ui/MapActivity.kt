package com.maroroot.zsetter.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.maroroot.zsetter.BuildConfig
import com.maroroot.zsetter.R
import com.maroroot.zsetter.utils.ext.getAddress
import com.maroroot.zsetter.utils.ext.showToast
import kotlinx.coroutines.launch

typealias CustomLatLng = LatLng

class MapActivity : BaseMapActivity(), OnMapReadyCallback, GoogleMap.OnMapClickListener {
    private lateinit var map: GoogleMap
    private var selectedPoint: LatLng = LatLng(lat, lon)
    private var marker: Marker? = null

    override fun getActivityInstance(): BaseMapActivity = this
    override fun hasMarker(): Boolean = marker?.isVisible == true

    override fun initializeMap() {
        if (BuildConfig.MAPS_API_KEY.isBlank()) {
            binding.mapError.setText(R.string.error_maps_api_key_missing)
            binding.mapError.visibility = View.VISIBLE
            binding.startButton.isEnabled = true
            return
        }
        val fragment = SupportMapFragment.newInstance()
        supportFragmentManager.beginTransaction().replace(R.id.map, fragment).commit()
        fragment.getMapAsync(this)
        binding.startButton.isEnabled = false
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        selectedPoint = LatLng(lat, lon)
        map.mapType = viewModel.mapType
        map.setTrafficEnabled(false)
        map.uiSettings.isMyLocationButtonEnabled = false
        map.uiSettings.isZoomControlsEnabled = false
        map.uiSettings.isCompassEnabled = true
        enableMyLocationIfPermitted()
        marker = map.addMarker(
            MarkerOptions()
                .position(selectedPoint)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE))
                .visible(viewModel.isStarted),
        )
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(selectedPoint, 12f))
        map.setOnMapClickListener(this)
        binding.startButton.isEnabled = true
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationIfPermitted() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            map.isMyLocationEnabled = true
        }
    }

    override fun onMapClick(point: LatLng) {
        selectedPoint = point
        lat = point.latitude
        lon = point.longitude
        updateMarker(point)
        updateCoordinateUi()
        map.animateCamera(CameraUpdateFactory.newLatLng(point))
    }

    override fun moveMapToNewLocation(moveNewLocation: Boolean) {
        if (!moveNewLocation) return
        selectedPoint = LatLng(lat, lon)
        if (!::map.isInitialized) return
        updateMarker(selectedPoint)
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(selectedPoint).zoom(12f).build(),
            ),
        )
    }

    private fun updateMarker(point: LatLng) {
        if (marker == null) {
            marker = map.addMarker(MarkerOptions().position(point))
        }
        marker?.apply {
            position = point
            isVisible = true
        }
    }

    override fun setupButtons() {
        binding.addfavorite.setOnClickListener { addFavoriteDialog() }
        binding.getlocation.setOnClickListener { getLastLocation() }
        binding.startButton.setOnClickListener {
            updateOverride(true) {
                selectedPoint = LatLng(lat, lon)
                if (::map.isInitialized) updateMarker(selectedPoint)
                showToast(getString(R.string.location_set))
                lifecycleScope.launch {
                    showStartNotification(selectedPoint.getAddress(getActivityInstance()))
                }
            }
        }
        binding.stopButton.setOnClickListener {
            updateOverride(false) {
                marker?.isVisible = false
                cancelNotification()
                showToast(getString(R.string.location_unset))
            }
        }
    }
}
