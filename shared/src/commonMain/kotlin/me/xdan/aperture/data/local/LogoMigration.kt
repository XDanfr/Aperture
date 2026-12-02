package me.xdan.aperture.data.local

/** schema 12 to 13: films and TV titles store clearlogo artwork for local and Jellyfin items */
object LogoMigration {
    const val FROM = 12
    const val TO = 13

    val statements: List<String> = listOf(
        "ALTER TABLE `media` ADD COLUMN `logoPath` TEXT",
        "ALTER TABLE `remote_items` ADD COLUMN `logoImageTag` TEXT",
        "ALTER TABLE `remote_items` ADD COLUMN `logoItemId` TEXT",
        // force a one-time full Jellyfin sync so existing items pick up logo tags right away
        "UPDATE `jellyfin_accounts` SET `lastFullSyncAt` = NULL"
    )
}
