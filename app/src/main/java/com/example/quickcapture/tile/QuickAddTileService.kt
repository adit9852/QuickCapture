package com.example.quickcapture.tile

import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.TileService
import com.example.quickcapture.ui.quickwrite.QuickWriteActivity

/** Quick-settings tile "Quick add": opens the pen dialog from anywhere. */
class QuickAddTileService : TileService() {

    override fun onClick() {
        val intent = QuickWriteActivity.intent(this, null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }
}
