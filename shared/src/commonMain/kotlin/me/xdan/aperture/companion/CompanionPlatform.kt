package me.xdan.aperture.companion

/** the OS services the companion server needs: addressing, service discovery and identity */
interface CompanionPlatform {
    /** false until the user grants local network access, where the OS requires it */
    val hasLocalNetworkPermission: Boolean

    /** this device's name as people know it on their network */
    val deviceName: String

    /** A [me.xdan.aperture.companion.protocol.DeviceKind], so the phone shows a fitting icon */
    val deviceKind: String get() = me.xdan.aperture.companion.protocol.DeviceKind.TV
    /** A [me.xdan.aperture.companion.protocol.DeviceOs] */
    val deviceOs: String get() = me.xdan.aperture.companion.protocol.DeviceOs.ANDROID

    /** the LAN IPv4 address phones should connect to, if any :p */
    fun localIpv4Address(): String?

    /** advertise the companion service over DNS-SD */
    fun advertise(serviceName: String, port: Int, txt: Map<String, String>)

    /** stop advertising. Safe to call when nothing is advertised. */
    fun stopAdvertising()
}
