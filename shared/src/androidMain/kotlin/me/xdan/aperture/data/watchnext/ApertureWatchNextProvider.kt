package me.xdan.aperture.data.watchnext

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import org.json.JSONArray

/**
 * Read-only exported ContentProvider exposing Aperture's active Continue Watching list
 * (local library + Jellyfin) so third-party Android TV launchers such as Hearth can display
 * Continue Watching without needing privileged `ACCESS_ALL_EPG_DATA`.
 */
class ApertureWatchNextProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cols = projection?.takeIf { it.isNotEmpty() } ?: DEFAULT_COLUMNS
        val cursor = MatrixCursor(cols)
        val ctx = context ?: return cursor
        val raw = ctx.getSharedPreferences(PREFS_NAME, 0).getString(KEY_ITEMS_JSON, null)
            ?: return cursor
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return cursor
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val row = Array<Any?>(cols.size) { c ->
                when (cols[c]) {
                    COL_ID -> obj.optLong(COL_ID, (i + 1).toLong())
                    COL_PACKAGE_NAME -> obj.optString(COL_PACKAGE_NAME, ctx.packageName)
                    COL_TITLE -> obj.optString(COL_TITLE, "")
                    COL_EPISODE_TITLE -> obj.optString(COL_EPISODE_TITLE).takeIf { it.isNotBlank() }
                    COL_SHORT_DESCRIPTION -> obj.optString(COL_SHORT_DESCRIPTION).takeIf { it.isNotBlank() }
                    COL_POSTER_ART_URI -> obj.optString(COL_POSTER_ART_URI).takeIf { it.isNotBlank() }
                    COL_THUMBNAIL_URI -> obj.optString(COL_THUMBNAIL_URI).takeIf { it.isNotBlank() }
                    COL_INTENT_URI -> obj.optString(COL_INTENT_URI).takeIf { it.isNotBlank() }
                    COL_LAST_PLAYBACK_POSITION_MILLIS -> obj.optLong(COL_LAST_PLAYBACK_POSITION_MILLIS, 0L)
                    COL_DURATION_MILLIS -> obj.optLong(COL_DURATION_MILLIS, 0L)
                    COL_LAST_ENGAGEMENT_TIME_UTC_MILLIS -> obj.optLong(COL_LAST_ENGAGEMENT_TIME_UTC_MILLIS, 0L)
                    else -> null
                }
            }
            cursor.addRow(row)
        }
        cursor.setNotificationUri(ctx.contentResolver, CONTENT_URI)
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.aperture.watchnext"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        const val AUTHORITY = "cc.xdan.aperture.watchnext"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/items")
        const val PREFS_NAME = "aperture_watch_next_cache"
        const val KEY_ITEMS_JSON = "items_json"

        const val COL_ID = "_id"
        const val COL_PACKAGE_NAME = "package_name"
        const val COL_TITLE = "title"
        const val COL_EPISODE_TITLE = "episode_title"
        const val COL_SHORT_DESCRIPTION = "short_description"
        const val COL_POSTER_ART_URI = "poster_art_uri"
        const val COL_THUMBNAIL_URI = "thumbnail_uri"
        const val COL_INTENT_URI = "intent_uri"
        const val COL_LAST_PLAYBACK_POSITION_MILLIS = "last_playback_position_millis"
        const val COL_DURATION_MILLIS = "duration_millis"
        const val COL_LAST_ENGAGEMENT_TIME_UTC_MILLIS = "last_engagement_time_utc_millis"

        val DEFAULT_COLUMNS = arrayOf(
            COL_ID,
            COL_PACKAGE_NAME,
            COL_TITLE,
            COL_EPISODE_TITLE,
            COL_SHORT_DESCRIPTION,
            COL_POSTER_ART_URI,
            COL_THUMBNAIL_URI,
            COL_INTENT_URI,
            COL_LAST_PLAYBACK_POSITION_MILLIS,
            COL_DURATION_MILLIS,
            COL_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
        )
    }
}
