package io.github.jqssun.gpssetter.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.jqssun.gpssetter.BuildConfig
import io.github.jqssun.gpssetter.R
import io.github.jqssun.gpssetter.databinding.ActivityControlPanelBinding
import io.github.jqssun.gpssetter.utils.ext.showToast

/** Opens the real external web panel; no administrator credentials enter the app. */
class ControlPanelActivity : AppCompatActivity() {
    private val binding by lazy { ActivityControlPanelBinding.inflate(layoutInflater) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.openPanelButton.setOnClickListener { openPanel() }
    }

    private fun openPanel() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.CONTROL_PANEL_URL))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showToast(getString(R.string.no_browser))
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
