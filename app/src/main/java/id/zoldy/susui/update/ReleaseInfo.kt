package id.zoldy.susui.update

data class ReleaseInfo(
    val tagName: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseUrl: String,
    val notes: String
)
