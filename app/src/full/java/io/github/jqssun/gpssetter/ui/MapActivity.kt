package io.github.jqssun.gpssetter.ui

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
import io.github.jqssun.gpssetter.R
import io.github.jqssun.gpssetter.utils.ext.getAddress
import io.github.jqssun.gpssetter.utils.ext.showToast
import kotlinx.coroutines.launch

typealias CustomLatLng = LatLng

class MapActivity : BaseMapActivity(), OnMapReadyCallback, GoogleMap.OnMapClickListener {
    private lateinit var map: GoogleMap
    private var selectedPoint: LatLng = LatLng(lat, lon)
    private var marker: Marker? = null

    override fun getActivityInstance(): BaseMapActivity = this
    override fun hasMarker(): Boolean = marker?.isVisible == true

    override fun initializeMap() {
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
            marker?.isVisible = false
            updateStateUi()
            cancelNotification()
            showToast(getString(R.string.location_unset))
        }
    }
}
