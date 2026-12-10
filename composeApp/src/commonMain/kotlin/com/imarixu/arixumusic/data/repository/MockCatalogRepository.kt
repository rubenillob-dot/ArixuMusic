package com.imarixu.arixumusic.data.repository

import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import com.imarixu.arixumusic.domain.repository.CatalogRepository

/**
 * Repositorio mock en memoria con temazos representativos de la comunidad de ImArixu
 * para validar la arquitectura, el dominio y la serialización desde el primer día.
 */
class MockCatalogRepository : CatalogRepository {

    private val mockCatalog: Catalog = Catalog(
        version = 1,
        updatedAt = "2026-12-10T22:00:00Z",
        featuredPlaylistId = "pl-esenciales-imarixu",
        eras = listOf(
            Era(
                id = "era-origenes",
                name = "Era Orígenes",
                description = "Los primeros himnos nacidos en directo entre raids, fails épicos y memes del chat.",
                accentHex = "#FF4D8D",
            ),
            Era(
                id = "era-directos-caoticos",
                name = "Era Directos Caóticos",
                description = "Energía pura, drops inesperados y remixes creados en maratones nocturnos.",
                accentHex = "#7C4DFF",
            ),
            Era(
                id = "era-neon-madrugada",
                name = "Era Neón & Madrugada",
                description = "Synthwave, lo-fi y vibras chill para las horas bajas del stream.",
                accentHex = "#00E5FF",
            ),
        ),
        playlists = listOf(
            Playlist(
                id = "pl-esenciales-imarixu",
                title = "Esenciales de ArixuMusic",
                subtitle = "Los temazos imprescindibles votados por la comunidad de ImArixu",
                coverUrl = "https://cdn.arixumusic.community/covers/playlists/esenciales-imarixu.webp",
                eraId = "era-directos-caoticos",
                trackIds = listOf(
                    "trk-chat-en-llamas",
                    "trk-cafe-a-las-tres",
                    "trk-cumbia-del-mod",
                    "trk-pixel-y-neon",
                    "trk-outro-del-directo",
                ),
            ),
            Playlist(
                id = "pl-chill-post-stream",
                title = "Chill Post-Stream",
                subtitle = "Para quedarse hablando en el chat cuando ya se apagó la cámara",
                coverUrl = "https://cdn.arixumusic.community/covers/playlists/chill-post-stream.webp",
                eraId = "era-neon-madrugada",
                trackIds = listOf(
                    "trk-cafe-a-las-tres",
                    "trk-pixel-y-neon",
                    "trk-outro-del-directo",
                ),
            ),
        ),
        tracks = listOf(
            Track(
                id = "trk-chat-en-llamas",
                title = "Chat en Llamas (Intro 2026)",
                credits = TrackCredits(
                    lyricists = listOf("KuroChat", "NereaBits"),
                    producersOrTools = listOf("DJ_Arixer", "FL Studio", "Suno v4"),
                    featuredIn = "Especial 10K Seguidores",
                ),
                style = "Hyperpop / Electronic Anthem",
                eraId = "era-directos-caoticos",
                durationSec = 194,
                audioUrl = "https://cdn.arixumusic.community/audio/chat-en-llamas.mp3",
                coverUrl = "https://cdn.arixumusic.community/covers/tracks/chat-en-llamas.webp",
                lyrics = "[Estribillo]\nSube el volumen que empieza el directo,\nel chat en llamas, ningún plan perfecto.\nEmotes volando de lado a lado,\nImArixu en vivo, modo desatado.",
                loreNote = "Compuesta en menos de dos horas durante el apagón técnico del especial 10K.",
                releaseDate = "2026-03-14",
                isFeatured = true,
            ),
            Track(
                id = "trk-cafe-a-las-tres",
                title = "Café a las Tres (Lo-Fi del Chat)",
                credits = TrackCredits(
                    lyricists = listOf("MiloNocturno"),
                    producersOrTools = listOf("MiloNocturno", "Ableton Live"),
                    featuredIn = "Just Chatting de Madrugada #42",
                ),
                style = "Lo-Fi Hip-Hop",
                eraId = "era-neon-madrugada",
                durationSec = 168,
                audioUrl = "https://cdn.arixumusic.community/audio/cafe-a-las-tres.mp3",
                coverUrl = "https://cdn.arixumusic.community/covers/tracks/cafe-a-las-tres.webp",
                lyrics = null,
                loreNote = "Incluye un sample sutil del sonido de notificación de suscripción pasado por filtro de vinilo.",
                releaseDate = "2026-05-02",
                isFeatured = true,
            ),
            Track(
                id = "trk-cumbia-del-mod",
                title = "La Cumbia del Mod Cansado",
                credits = TrackCredits(
                    lyricists = listOf("ModSupremo", "Chispas_99", "LiaStream"),
                    producersOrTools = listOf("BandaDelChat", "Udio", "Logic Pro"),
                    featuredIn = "Torneo Comunitario de Memes",
                ),
                style = "Cumbia Electrónica / Comedia",
                eraId = "era-origenes",
                durationSec = 212,
                audioUrl = "https://cdn.arixumusic.community/audio/cumbia-del-mod.mp3",
                coverUrl = "https://cdn.arixumusic.community/covers/tracks/cumbia-del-mod.webp",
                lyrics = "[Verso 1]\nBorra el spam, pon el modo lento,\nque el chat se desmadra en cada momento.\nCon la espada verde y el café ya frío,\npero sin este directo yo me aburro, tío.",
                loreNote = "Ganadora indiscutible del primer concurso comunitario de canciones homenaje a los mods.",
                releaseDate = "2025-11-21",
                isFeatured = false,
            ),
            Track(
                id = "trk-pixel-y-neon",
                title = "Píxel y Neón",
                credits = TrackCredits(
                    lyricists = listOf("VegaSynth"),
                    producersOrTools = listOf("VegaSynth", "Reaper", "Vital Synth"),
                    featuredIn = "Maratón Retro Indie",
                ),
                style = "Synthwave / Outrun",
                eraId = "era-neon-madrugada",
                durationSec = 227,
                audioUrl = "https://cdn.arixumusic.community/audio/pixel-y-neon.mp3",
                coverUrl = "https://cdn.arixumusic.community/covers/tracks/pixel-y-neon.webp",
                lyrics = "[Puente]\nLuces violetas sobre el monitor,\ncada partida sabe mucho mejor.\nEntre sintetizadores y un nuevo nivel,\nla noche entera brilla en cada píxel.",
                loreNote = "Se convirtió en la cortinilla oficial de espera durante la maratón de juegos indie.",
                releaseDate = "2026-07-19",
                isFeatured = true,
            ),
            Track(
                id = "trk-outro-del-directo",
                title = "Hasta Mañana, Gente (Outro Acústico)",
                credits = TrackCredits(
                    lyricists = listOf("SofiAcustica", "Comunidad ImArixu"),
                    producersOrTools = listOf("SofiAcustica", "Guitarra acústica", "GarageBand"),
                    featuredIn = "Cierre de Temporada 2026",
                ),
                style = "Indie Folk / Acoustic",
                eraId = "era-origenes",
                durationSec = 185,
                audioUrl = "https://cdn.arixumusic.community/audio/outro-del-directo.mp3",
                coverUrl = "https://cdn.arixumusic.community/covers/tracks/outro-del-directo.webp",
                lyrics = "[Final]\nSe apagan los focos, queda la canción,\ngracias por estar hoy en esta reunión.\nGuarda tus clips, nos vemos después,\nArixuMusic suena otra vez.",
                loreNote = "La letra final se escribió recopilando frases reales enviadas por el chat en directo.",
                releaseDate = "2026-10-30",
                isFeatured = false,
            ),
        ),
    )

    override suspend fun getCatalog(): Catalog = mockCatalog

    override suspend fun getTrackById(trackId: String): Track? =
        mockCatalog.tracks.firstOrNull { it.id == trackId }

    override suspend fun getPlaylistById(playlistId: String): Playlist? =
        mockCatalog.playlists.firstOrNull { it.id == playlistId }

    override suspend fun getTracksByEra(eraId: String): List<Track> =
        mockCatalog.tracks.filter { it.eraId == eraId }
}
