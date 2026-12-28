package dev.slne.surf.newyear.microservice.db.table

import dev.slne.surf.database.libs.org.jetbrains.exposed.v1.core.Table

/** Network-wide settings as key-value pairs: the start and the end. */
object SettingsTable : Table("new_year_settings") {
    val key = varchar("setting_key", 64)
    val value = varchar("setting_value", 255)

    override val primaryKey = PrimaryKey(key)
}
