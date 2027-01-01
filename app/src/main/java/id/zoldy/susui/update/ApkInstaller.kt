package id.zoldy.susui.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import java.io.File

/** Opens the system package installer for a downloaded APK. No silent installs. */
class ApkInstaller(context: Context) {
    private val appContext = context.applicationContext

    fun targetFile(): File = File(appContext.cacheDir, "update.apk")

    fun canRequestInstall(): Boolean = appContext.packageManager.canRequestPackageInstalls()

    fun requestInstallPermission(): Boolean {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData(Uri.parse("package:${appContext.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** The downloaded file must be Susui itself and match the versionCode the release tag promised. */
    fun verifyApk(file: File, expectedVersionCode: Int): Boolean {
        val info = appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0) ?: return false
        if (info.packageName != appContext.packageName) return false
        return PackageInfoCompat.getLongVersionCode(info) == expectedVersionCode.toLong()
    }

    fun installFile(file: File): Boolean {
        if (!file.isFile || !canRequestInstall()) return false
        return try {
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
