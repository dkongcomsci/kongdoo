package com.dooraidee.tv.launcher

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class LaunchTarget {
    data class DirectUri(val uri: String, val packageName: String) : LaunchTarget()
    data class SearchUri(val uri: String, val packageName: String) : LaunchTarget()
    data class SearchAction(val query: String, val packageName: String) : LaunchTarget()
    data class LaunchApp(val packageName: String) : LaunchTarget()
    data class PlayStore(val marketUri: String, val webUri: String) : LaunchTarget()
}

object AppLauncher {

    private const val BILIBILI_TV_PACKAGE = "com.bstar.intl.tv"
    private const val IQIYI_TV_PACKAGE = "com.iqiyi.i18n.tv"

    fun resolveLaunchTarget(
        item: MediaItem,
        platform: Platform,
        installedPackages: Set<String>
    ): LaunchTarget {
        val installedPackage = platform.packages.firstOrNull { it in installedPackages }
        if (installedPackage == null) {
            val primaryPackage = platform.packages.first()
            return LaunchTarget.PlayStore(
                marketUri = "market://details?id=$primaryPackage",
                webUri = "https://play.google.com/store/apps/details?id=$primaryPackage"
            )
        }

        val directLink = item.directLinks[platform]?.trim()?.takeIf {
            it.isNotBlank() && isSupportedDirectLink(it, platform, installedPackage)
        }
        if (directLink != null) {
            return LaunchTarget.DirectUri(uri = directLink, packageName = installedPackage)
        }

        // Bilibili TV only declares ACTION_MAIN (no URI schemes or ACTION_SEARCH)
        if (platform == Platform.BILIBILI && installedPackage == BILIBILI_TV_PACKAGE) {
            return LaunchTarget.LaunchApp(packageName = installedPackage)
        }

        val rawQuery = item.subtitle.ifBlank { item.title }.trim()
        if (rawQuery.isBlank()) {
            return LaunchTarget.LaunchApp(packageName = installedPackage)
        }

        val searchUri = buildSearchUri(rawQuery, platform)
        return LaunchTarget.SearchUri(uri = searchUri, packageName = installedPackage)
    }

    fun openInPlatform(context: Context, item: MediaItem, platform: Platform): Boolean {
        val installed = detectInstalledPackages(context, platform)
        return when (val target = resolveLaunchTarget(item, platform, installed)) {
            is LaunchTarget.DirectUri -> {
                launchUriInPackage(context, target.uri, target.packageName)
                    || launchAppByPackage(context, target.packageName)
                    || launchUriBrowser(context, target.uri)
            }

            is LaunchTarget.SearchAction -> {
                launchSearchAction(context, target.query, target.packageName)
                    || (platform == Platform.IQIYI &&
                        launchUriInPackage(context, buildSearchUri(target.query, platform), target.packageName))
                    || launchAppByPackage(context, target.packageName)
            }

            is LaunchTarget.SearchUri -> {
                launchUriInPackage(context, target.uri, target.packageName)
                    || launchAppByPackage(context, target.packageName)
            }

            is LaunchTarget.LaunchApp -> {
                launchAppByPackage(context, target.packageName)
            }

            is LaunchTarget.PlayStore -> {
                launchUriBrowser(context, target.marketUri)
                    || launchUriBrowser(context, target.webUri)
                false
            }
        }
    }

    internal fun isSupportedDirectLink(
        uriString: String,
        platform: Platform,
        packageName: String
    ): Boolean {
        val parsed = try {
            URI(uriString)
        } catch (_: Exception) {
            return false
        }
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host?.lowercase().orEmpty()
        val path = parsed.path?.lowercase().orEmpty()

        return when (platform) {
            Platform.NETFLIX -> {
                scheme == "nflx" || scheme == "netflix" || (
                    (host == "netflix.com" || host.endsWith(".netflix.com")) &&
                        (path.startsWith("/title") || path.startsWith("/watch") || path.startsWith("/deeplink"))
                )
            }

            Platform.YOUTUBE -> {
                host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
            }

            Platform.IQIYI -> {
                if (packageName == IQIYI_TV_PACKAGE) {
                    host == "iq.com"
                } else {
                    host == "iq.com" || host.endsWith(".iq.com") || host.endsWith("iqiyi.com")
                }
            }

            Platform.BILIBILI -> {
                if (packageName == BILIBILI_TV_PACKAGE) {
                    false
                } else {
                    host == "bilibili.tv" || host.endsWith(".bilibili.tv") || host.endsWith("bilibili.com")
                }
            }

            Platform.CRUNCHYROLL -> {
                scheme == "crunchyroll"
            }

            Platform.DISNEY_PLUS -> {
                if (packageName == "com.disney.disneyplus") {
                    scheme == "disneyplus" ||
                        host == "disneyplus.com" || host.endsWith(".disneyplus.com")
                } else {
                    scheme == "disneyplus" ||
                        host == "disneyplus.com" || host.endsWith(".disneyplus.com") ||
                        host == "hotstar.com" || host.endsWith(".hotstar.com")
                }
            }

            Platform.HBO_MAX -> {
                host == "play.max.com" || host == "play.hbomax.com"
            }

            Platform.PRIME_VIDEO -> {
                host == "app.primevideo.com" || host == "watch.amazon.com"
            }
        }
    }

    internal fun buildSearchUri(rawQuery: String, platform: Platform): String {
        val encoded = URLEncoder.encode(rawQuery.trim(), StandardCharsets.UTF_8.name())
        return when (platform) {
            Platform.NETFLIX -> "nflx://www.netflix.com/search?q=$encoded"
            Platform.YOUTUBE -> "https://www.youtube.com/results?search_query=$encoded"
            Platform.IQIYI -> "https://iq.com/search?query=$encoded"
            Platform.BILIBILI -> "https://www.bilibili.tv/en/search-result?q=$encoded"
            Platform.CRUNCHYROLL -> "crunchyroll://search?q=$encoded"
            Platform.DISNEY_PLUS -> "https://www.disneyplus.com/search?q=$encoded"
            Platform.HBO_MAX -> "https://play.max.com/search?q=$encoded"
            Platform.PRIME_VIDEO -> "https://app.primevideo.com/search?phrase=$encoded"
        }
    }

    private fun detectInstalledPackages(context: Context, platform: Platform): Set<String> {
        val pm = context.packageManager
        val found = LinkedHashSet<String>()
        for (pkg in platform.packages) {
            val isInstalled = try {
                pm.getLaunchIntentForPackage(pkg) != null ||
                    pm.getLeanbackLaunchIntentForPackage(pkg) != null
            } catch (_: Exception) {
                false
            }
            if (isInstalled) {
                found.add(pkg)
            } else {
                val hasPkgInfo = try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0) != null
                } catch (_: Exception) {
                    false
                }
                if (hasPkgInfo) found.add(pkg)
            }
        }
        return found
    }

    private fun launchSearchAction(context: Context, query: String, packageName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage(packageName)
                putExtra(SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchUriInPackage(context: Context, uri: String, packageName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                if (packageName == "com.netflix.ninja") {
                    putExtra("source", "30")
                }
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchAppByPackage(context: Context, packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: pm.getLaunchIntentForPackage(packageName)
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchUriBrowser(context: Context, uri: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
