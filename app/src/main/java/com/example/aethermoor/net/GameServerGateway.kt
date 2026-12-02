package com.example.aethermoor.net

/**
 * Server-authoritative ready repository & gateway contracts (GDD 18.3 & 18.5).
 * Phases 0-7 run seamlessly on OfflineLocalGateway + Room DB; Phase 8+ swaps in Ktor WebSocket/Protobuf.
 */
data class ServerShardInfo(
    val id: String,
    val name: String,
    val region: String,
    val statusTr: String,
    val statusEn: String,
    val pingMs: Int
)

interface GameServerGateway {
    fun availableServers(): List<ServerShardInfo>
    fun isOfflineMode(): Boolean
    fun syncCheckpoint(characterId: String, zoneId: String, x: Float, y: Float)
}

class OfflineLocalGateway : GameServerGateway {
    override fun availableServers(): List<ServerShardInfo> = listOf(
        ServerShardInfo("velmora_1", "Velmora-1 (Solari/Lunari)", "EU / TR", "Çevrimdışı Çekirdek • Hazır", "Offline Core • Ready", 12),
        ServerShardInfo("aurelis_2", "Aurelis-2 (Yeni Sunucu)", "Global", "Çevrimdışı Çekirdek • Hazır", "Offline Core • Ready", 18)
    )

    override fun isOfflineMode(): Boolean = true

    override fun syncCheckpoint(characterId: String, zoneId: String, x: Float, y: Float) {
        // Phase 8+: Send Protobuf MovementSyncPacket via Ktor WebSocket
    }
}
