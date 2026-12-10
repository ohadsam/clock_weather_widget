package com.clockweather.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.clockweather.core.parking.ParkedVehicle
import com.clockweather.core.parking.ParkedVehicles

/**
 * Where each of the owner's vehicles is parked right now, from the FindMyCar app (ohadsam/find_my_car, package com.ohadsam.findmycar).
 * That app exposes a read-only provider guarded by its own `READ_PARKING` permission (the user allows it once in Settings -> Permissions);
 * nothing is stored here, and without the app or the permission there is simply nothing to show. Contract: docs/FINDMYCAR_INTEGRATION.md.
 */
object FindMyCarSource {
    const val PACKAGE = "com.ohadsam.findmycar"
    const val PERMISSION = "com.ohadsam.findmycar.permission.READ_PARKING"
    private val PROVIDER = Uri.parse("content://com.ohadsam.findmycar.public")

    fun installed(ctx: Context): Boolean = runCatching { ctx.packageManager.getPackageInfo(PACKAGE, 0) }.isSuccess
    fun granted(ctx: Context): Boolean = ctx.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED
    /** False when the installed FindMyCar is too old to define the permission (then Android can never show the question). */
    fun permissionDefined(ctx: Context): Boolean = runCatching { ctx.packageManager.getPermissionInfo(PERMISSION, 0) }.isSuccess

    fun launchIntent(ctx: Context) = ctx.packageManager.getLaunchIntentForPackage(PACKAGE)

    /** Blocking (a provider call); empty when the app is missing, the permission is not granted or the call fails. */
    fun parked(ctx: Context): List<ParkedVehicle> {
        if (!installed(ctx) || !granted(ctx)) return emptyList()
        return runCatching { ParkedVehicles.parse(ctx.contentResolver.call(PROVIDER, "parkings", null, null)?.getString("json")) }.getOrDefault(emptyList())
    }
}
