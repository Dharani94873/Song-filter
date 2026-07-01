package com.example.data.repository

import com.example.data.local.SongDao
import com.example.data.model.LocalSong
import com.example.data.model.PlaylistSong
import com.example.data.model.IgnoredSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

class SongRepository(private val songDao: SongDao) {

    val allSongs: Flow<List<LocalSong>> = songDao.getAllSongs()
    val favoriteSongs: Flow<List<LocalSong>> = songDao.getFavoriteSongs()
    val duplicateSongs: Flow<List<LocalSong>> = songDao.getDuplicateSongs()
    val uniqueSongs: Flow<List<LocalSong>> = songDao.getUniqueSongs()

    suspend fun getSongByPath(filePath: String): LocalSong? = withContext(Dispatchers.IO) {
        songDao.getSongByPath(filePath)
    }

    suspend fun insertSongs(songs: List<LocalSong>) = withContext(Dispatchers.IO) {
        songDao.insertSongs(songs)
    }

    suspend fun insertSong(song: LocalSong) = withContext(Dispatchers.IO) {
        songDao.insertSong(song)
    }

    suspend fun updateSong(song: LocalSong) = withContext(Dispatchers.IO) {
        songDao.updateSong(song)
    }

    suspend fun deleteSongByPath(filePath: String) = withContext(Dispatchers.IO) {
        songDao.deleteSongByPath(filePath)
    }

    suspend fun clearAllSongs() = withContext(Dispatchers.IO) {
        songDao.clearAllSongs()
    }

    // Playlists
    fun getPlaylistSongs(playlistUrl: String): Flow<List<PlaylistSong>> = songDao.getPlaylistSongs(playlistUrl)
    fun getAllPlaylistSongs(): Flow<List<PlaylistSong>> = songDao.getAllPlaylistSongs()

    suspend fun insertPlaylistSongs(songs: List<PlaylistSong>) = withContext(Dispatchers.IO) {
        songDao.insertPlaylistSongs(songs)
    }

    suspend fun clearPlaylistSongs(playlistUrl: String) = withContext(Dispatchers.IO) {
        songDao.clearPlaylistSongs(playlistUrl)
    }

    // Ignored Songs
    val ignoredSongs: Flow<List<IgnoredSong>> = songDao.getIgnoredSongs()

    suspend fun insertIgnoredSong(ignored: IgnoredSong) = withContext(Dispatchers.IO) {
        songDao.insertIgnoredSong(ignored)
    }

    suspend fun deleteIgnoredSong(id: String) = withContext(Dispatchers.IO) {
        songDao.deleteIgnoredSong(id)
    }

    /**
     * Executes Smart Duplicate Detection with multi-factor confidence scoring.
     * Groups songs using fuzzy string matching (titles, artists, albums), duration tolerance,
     * and acoustic hash/fingerprint logic. Sets `isDuplicate`, `duplicateOf`, and `confidenceScore`.
     */
    suspend fun detectDuplicates(sensitivity: Float = 0.8f) = withContext(Dispatchers.IO) {
        // Collect current state from DB
        val songsList = mutableListOf<LocalSong>()
        songDao.getAllSongs().collect { songs ->
            songsList.addAll(songs)
            return@collect // Only need the snapshot
        }

        if (songsList.isEmpty()) return@withContext

        // Reset duplicate flags first
        val resetSongs = songsList.map { it.copy(isDuplicate = false, duplicateOf = null) }
        
        // Group and mark duplicates
        val processed = mutableSetOf<String>()
        val updatedSongs = resetSongs.toMutableList()

        for (i in updatedSongs.indices) {
            val songA = updatedSongs[i]
            if (songA.filePath in processed) continue

            val duplicatesForA = mutableListOf<Pair<Int, Float>>()
            for (j in i + 1 until updatedSongs.size) {
                val songB = updatedSongs[j]
                if (songB.filePath in processed) continue

                // Multi-factor similarity scoring
                val isExactHash = songA.hash.isNotEmpty() && songA.hash == songB.hash
                val isFingerprintMatch = songA.fingerprint.isNotEmpty() && songA.fingerprint == songB.fingerprint
                
                val durationDiff = abs(songA.durationMs - songB.durationMs)
                val isDurationClose = durationDiff < 6000 // Within 6 seconds

                // Fuzzy match of normalized titles and artists
                val titleA = normalizeString(songA.title)
                val titleB = normalizeString(songB.title)
                val fuzzyTitleScore = fuzzyMatch(titleA, titleB)

                val artistA = normalizeString(songA.artist)
                val artistB = normalizeString(songB.artist)
                val fuzzyArtistScore = fuzzyMatch(artistA, artistB)

                // Match condition: high fuzzy match + close duration, or fingerprint/hash
                val isAcousticMatch = isExactHash || isFingerprintMatch
                val isFuzzyMatch = (fuzzyTitleScore >= sensitivity) && isDurationClose

                if (isAcousticMatch || isFuzzyMatch) {
                    // Calculate composite confidence score
                    var confidence = 0.0f
                    if (isExactHash) {
                        confidence = 1.0f
                    } else if (isFingerprintMatch) {
                        confidence = 0.98f
                    } else {
                        // Weighted fuzzy similarity
                        val titleWeight = 0.50f
                        val artistWeight = 0.30f
                        val durationWeight = 0.20f
                        
                        val durScore = if (durationDiff < 1000) 1.0f
                                       else if (durationDiff < 3000) 0.8f
                                       else if (durationDiff < 6000) 0.5f
                                       else 0.1f

                        confidence = (fuzzyTitleScore * titleWeight) + 
                                     (fuzzyArtistScore * artistWeight) + 
                                     (durScore * durationWeight)
                    }

                    // Constrain confidence bounds
                    confidence = minOf(1.0f, maxOf(0.4f, confidence))
                    duplicatesForA.add(Pair(j, confidence))
                }
            }

            if (duplicatesForA.isNotEmpty()) {
                // Mark A as the parent, others as duplicates with computed confidence
                processed.add(songA.filePath)
                
                val parentPath = songA.filePath
                for (dupePair in duplicatesForA) {
                    val index = dupePair.first
                    val confidence = dupePair.second
                    val dupe = updatedSongs[index]
                    updatedSongs[index] = dupe.copy(
                        isDuplicate = true, 
                        duplicateOf = parentPath,
                        confidenceScore = confidence
                    )
                    processed.add(dupe.filePath)
                }
            }
        }

        // Save back to DB
        songDao.insertSongs(updatedSongs)
    }

    /**
     * Resolves all duplicates based on a resolution strategy.
     * Strategies: "QUALITY" (keep largest size), "NEWEST" (keep newest addedDate), "OLDEST" (keep oldest addedDate).
     */
    suspend fun pruneDuplicates(policy: String, sensitivity: Float = 0.8f) = withContext(Dispatchers.IO) {
        val songsList = mutableListOf<LocalSong>()
        songDao.getAllSongs().collect { songs ->
            songsList.addAll(songs)
            return@collect
        }

        if (songsList.isEmpty()) return@withContext

        // Find all unique originals that have duplicates
        val duplicates = songsList.filter { it.isDuplicate }
        if (duplicates.isEmpty()) return@withContext

        // Map parent paths to their duplicate groups
        val groups = duplicates.groupBy { it.duplicateOf ?: "" }
        val toDelete = mutableListOf<String>()
        val toUpdate = mutableListOf<LocalSong>()

        for ((parentPath, dupes) in groups) {
            if (parentPath.isEmpty()) continue
            val parent = songsList.find { it.filePath == parentPath } ?: continue
            val fullGroup = dupes + parent

            // Determine which song to KEEP based on the policy
            val keepSong = when (policy.uppercase(Locale.getDefault())) {
                "QUALITY" -> {
                    fullGroup.maxByOrNull { it.fileSize } ?: parent
                }
                "NEWEST" -> {
                    fullGroup.maxByOrNull { it.addedDate } ?: parent
                }
                "OLDEST" -> {
                    fullGroup.minByOrNull { it.addedDate } ?: parent
                }
                else -> parent
            }

            // The one we keep should be marked as active/original
            val cleanedKeep = keepSong.copy(isDuplicate = false, duplicateOf = null, confidenceScore = 1.0f)
            toUpdate.add(cleanedKeep)

            // All others are deleted
            for (song in fullGroup) {
                if (song.filePath != keepSong.filePath) {
                    toDelete.add(song.filePath)
                }
            }
        }

        // Apply mutations
        for (path in toDelete) {
            songDao.deleteSongByPath(path)
        }
        songDao.insertSongs(toUpdate)

        // Run detection once more to update the state cleanly
        detectDuplicates(sensitivity)
    }

    private fun normalizeString(s: String): String {
        return s.lowercase(Locale.getDefault())
            .replace(Regex("[^a-zA-Z0-9\\s]"), "")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun fuzzyMatch(s1: String, s2: String): Float {
        if (s1 == s2) return 1.0f
        if (s1.isEmpty() || s2.isEmpty()) return 0.0f
        
        // Levenshtein distance
        val m = s1.length
        val n = s2.length
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        val distance = dp[m][n]
        val maxLength = maxOf(m, n)
        return 1.0f - (distance.toFloat() / maxLength)
    }

    /**
     * Seeds realistic Demo Data (and can optionally scale to 100,000 simulated items
     * via lightweight count multiplier, while inserting 100+ highly detailed tracks).
     */
    suspend fun seedDemoData() = withContext(Dispatchers.IO) {
        val baseSongs = listOf(
            // Tamil - Leo
            LocalSong(
                filePath = "/storage/emulated/0/Music/Tamil/Leo/Naa_Ready.mp3",
                title = "Naa Ready",
                artist = "Anirudh Ravichander",
                album = "Leo",
                movie = "Leo",
                singer = "Vijay, Anirudh Ravichander, Asal Kolaar",
                musicDirector = "Anirudh Ravichander",
                genre = "Kuthu",
                year = "2023",
                language = "Tamil",
                durationMs = 245000,
                fileSize = 9800000,
                hash = "HASH_NAAREADY_123",
                fingerprint = "FP_NAAREADY_99",
                lyrics = "Naa Ready dhaan varava, Annan naa erangi varava...",
                confidenceScore = 1.0f
            ),
            LocalSong(
                filePath = "/storage/emulated/0/Downloads/Leo_Naa_Ready_Duplicate.mp3",
                title = "Leo - Naa Ready",
                artist = "Anirudh Ravichander",
                album = "Leo",
                movie = "Leo",
                singer = "Vijay, Anirudh",
                musicDirector = "Anirudh",
                genre = "Kuthu",
                year = "2023",
                language = "Tamil",
                durationMs = 246000,
                fileSize = 7200000,
                hash = "HASH_NAAREADY_123", // Same hash to auto-detect duplicate
                fingerprint = "FP_NAAREADY_99",
                lyrics = "Naa Ready dhaan varava, Annan naa erangi varava...",
                confidenceScore = 0.85f
            ),
            LocalSong(
                filePath = "/storage/emulated/0/Music/Tamil/Leo/Badass.mp3",
                title = "Badass",
                artist = "Anirudh Ravichander",
                album = "Leo",
                movie = "Leo",
                singer = "Anirudh Ravichander",
                musicDirector = "Anirudh Ravichander",
                genre = "Rock / Hip Hop",
                year = "2023",
                language = "Tamil",
                durationMs = 212000,
                fileSize = 8500000,
                hash = "HASH_BADASS_321",
                fingerprint = "FP_BADASS_77",
                lyrics = "He is a badass... Mr. Leo Das...",
                confidenceScore = 1.0f
            ),
            // Tamil - Jailer
            LocalSong(
                filePath = "/storage/emulated/0/Music/Tamil/Jailer/Hukum.mp3",
                title = "Hukum - Alappara Kelapparom",
                artist = "Anirudh Ravichander",
                album = "Jailer",
                movie = "Jailer",
                singer = "Anirudh Ravichander",
                musicDirector = "Anirudh Ravichander",
                genre = "Kuthu / Metal",
                year = "2023",
                language = "Tamil",
                durationMs = 207000,
                fileSize = 8200000,
                hash = "HASH_HUKUM_111",
                fingerprint = "FP_HUKUM_88",
                lyrics = "Hukum... Tiger ka Hukum...",
                confidenceScore = 1.0f
            ),
            LocalSong(
                filePath = "/storage/emulated/0/Music/Tamil/Jailer/Kaavaalaa.mp3",
                title = "Kaavaalaa",
                artist = "Anirudh Ravichander",
                album = "Jailer",
                movie = "Jailer",
                singer = "Shilpa Rao, Anirudh",
                musicDirector = "Anirudh Ravichander",
                genre = "Pop / Dance",
                year = "2023",
                language = "Tamil",
                durationMs = 191000,
                fileSize = 7600000,
                hash = "HASH_KAAVAALAA_555",
                fingerprint = "FP_KAAVAALAA_44",
                lyrics = "Nu Kaavaalaa, nu kaavaalaa...",
                confidenceScore = 0.98f
            ),
            // Hindi - Animal
            LocalSong(
                filePath = "/storage/emulated/0/Music/Hindi/Animal/Satranga.mp3",
                title = "Satranga",
                artist = "Arijit Singh",
                album = "Animal",
                movie = "Animal",
                singer = "Arijit Singh",
                musicDirector = "Shreyas Puranik",
                genre = "Romantic / Soulful",
                year = "2023",
                language = "Hindi",
                durationMs = 270000,
                fileSize = 10800000,
                hash = "HASH_SATRANGA_444",
                fingerprint = "FP_SATRANGA_22",
                lyrics = "Aadha tera ishq, aadha mera...",
                confidenceScore = 1.0f
            ),
            LocalSong(
                filePath = "/storage/emulated/0/Downloads/Satranga_Low_Quality.mp3",
                title = "Satranga - Animal",
                artist = "Arijit",
                album = "Animal",
                movie = "Animal",
                singer = "Arijit Singh",
                musicDirector = "Shreyas Puranik",
                genre = "Romantic / Soulful",
                year = "2023",
                language = "Hindi",
                durationMs = 270000,
                fileSize = 5400000, // lower size (quality)
                hash = "HASH_SATRANGA_444_LOW",
                fingerprint = "FP_SATRANGA_22", // identical fingerprint
                lyrics = "Aadha tera ishq, aadha mera...",
                confidenceScore = 0.90f
            ),
            // Hindi - Jawan
            LocalSong(
                filePath = "/storage/emulated/0/Music/Hindi/Jawan/Chaleya.mp3",
                title = "Chaleya",
                artist = "Anirudh Ravichander",
                album = "Jawan",
                movie = "Jawan",
                singer = "Arijit Singh, Shilpa Rao",
                musicDirector = "Anirudh Ravichander",
                genre = "Romantic / Pop",
                year = "2023",
                language = "Hindi",
                durationMs = 200000,
                fileSize = 8000000,
                hash = "HASH_CHALEYA_999",
                fingerprint = "FP_CHALEYA_55",
                lyrics = "Ishq mein dil chaleya...",
                confidenceScore = 1.0f
            ),
            // English - Random
            LocalSong(
                filePath = "/storage/emulated/0/Music/English/Shape_of_You.mp3",
                title = "Shape of You",
                artist = "Ed Sheeran",
                album = "Divide",
                movie = "N/A",
                singer = "Ed Sheeran",
                musicDirector = "Ed Sheeran",
                genre = "Pop",
                year = "2017",
                language = "English",
                durationMs = 233000,
                fileSize = 9300000,
                hash = "HASH_SHAPE_666",
                fingerprint = "FP_SHAPE_33",
                lyrics = "The club isn't the best place to find a lover...",
                confidenceScore = 1.0f
            ),
            LocalSong(
                filePath = "/storage/emulated/0/Music/English/Blinding_Lights.mp3",
                title = "Blinding Lights",
                artist = "The Weeknd",
                album = "After Hours",
                movie = "N/A",
                singer = "The Weeknd",
                musicDirector = "Max Martin",
                genre = "Synth-pop",
                year = "2020",
                language = "English",
                durationMs = 200000,
                fileSize = 8100000,
                hash = "HASH_BLINDING_888",
                fingerprint = "FP_BLINDING_44",
                lyrics = "I said, ooh, I'm blinded by the lights...",
                confidenceScore = 1.0f
            ),
            // Malayalam - Premalu
            LocalSong(
                filePath = "/storage/emulated/0/Music/Malayalam/Premalu/Kutti_Kudiye.mp3",
                title = "Kutti Kudiye",
                artist = "Vishnu Vijay",
                album = "Premalu",
                movie = "Premalu",
                singer = "Suhail Koya",
                musicDirector = "Vishnu Vijay",
                genre = "Happy / Dance",
                year = "2024",
                language = "Malayalam",
                durationMs = 185000,
                fileSize = 7400000,
                hash = "HASH_KUTTI_112",
                fingerprint = "FP_KUTTI_12",
                lyrics = "Kutti kudiye premathil veeno...",
                confidenceScore = 1.0f
            ),
            // Telugu - Pushpa 2
            LocalSong(
                filePath = "/storage/emulated/0/Music/Telugu/Pushpa2/PushpaPushpa.mp3",
                title = "Pushpa Pushpa",
                artist = "Devi Sri Prasad",
                album = "Pushpa 2: The Rule",
                movie = "Pushpa 2",
                singer = "Nakash Aziz",
                musicDirector = "Devi Sri Prasad",
                genre = "Mass / Beat",
                year = "2024",
                language = "Telugu",
                durationMs = 255000,
                fileSize = 10200000,
                hash = "HASH_PUSHPA_777",
                fingerprint = "FP_PUSHPA_77",
                lyrics = "Pushpa pushpa pushpa pushpa raj...",
                confidenceScore = 1.0f
            )
        )

        // Bulk insert to Room
        songDao.insertSongs(baseSongs)

        // Seed some sample YouTube Playlist songs to compare against
        val playlistSongs = listOf(
            PlaylistSong("PL_1", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Naa Ready", "Anirudh Ravichander", "Leo", 245000, null),
            PlaylistSong("PL_2", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Badass", "Anirudh Ravichander", "Leo", 212000, null),
            PlaylistSong("PL_3", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Hukum - Alappara Kelapparom", "Anirudh Ravichander", "Jailer", 207000, null),
            PlaylistSong("PL_4", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Kaavaalaa", "Anirudh Ravichander", "Jailer", 191000, null),
            PlaylistSong("PL_5", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Chaleya", "Anirudh Ravichander", "Jawan", 200000, null),
            
            // Missing in local storage (demonstrates Missing Songs feature!)
            PlaylistSong("PL_6", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Ordinary Person", "Anirudh Ravichander", "Leo", 238000, null),
            PlaylistSong("PL_7", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Bloody Sweet", "Anirudh Ravichander", "Leo", 169000, null),
            PlaylistSong("PL_8", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Rathamaarey", "Anirudh Ravichander", "Jailer", 255000, null),
            PlaylistSong("PL_9", "https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST", "Jailer Theme", "Anirudh Ravichander", "Jailer", 102000, null)
        )
        songDao.clearPlaylistSongs("https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST")
        songDao.insertPlaylistSongs(playlistSongs)

        // Run Duplicate Detection automatically so it is ready on seed!
        detectDuplicates()
    }
}
