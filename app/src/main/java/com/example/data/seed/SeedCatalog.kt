package com.example.data.seed

import com.example.R
import com.example.data.model.ChannelItem
import com.example.data.model.EpgProgram
import com.example.data.model.EpisodeItem
import com.example.data.model.MovieItem
import com.example.data.model.PlanItem
import com.example.data.model.SeriesItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SeedCatalog {
    // Public, legal open-source HLS / MP4 streams for immediate playback verification
    const val STREAM_HLS_BIPBOP = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
    const val STREAM_HLS_MUX = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    const val STREAM_MP4_TEARS = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
    const val STREAM_MP4_SINTEL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
    const val STREAM_MP4_BBB = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    const val STREAM_MP4_BLAZES = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"

    fun resolveArtworkRes(posterKey: String): Int = when (posterKey) {
        "hero" -> R.drawable.img_hero_cinema_1798382168658
        "action" -> R.drawable.img_poster_action_1798382168833
        "scifi" -> R.drawable.img_poster_scifi_1798382169512
        "drama" -> R.drawable.img_poster_drama_1798382170300
        "sport" -> R.drawable.img_live_sport_1798382170715
        else -> R.drawable.img_hero_cinema_1798382168658
    }

    val defaultPlans = listOf(
        PlanItem(
            id = "plan_basic",
            name = "Basic",
            durationDays = 30,
            priceUzs = 29000,
            maxDevices = 1,
            features = "Asosiy Live TV kanallar • HD sifat • 1 ta qurilma",
            active = true,
            sortOrder = 1
        ),
        PlanItem(
            id = "plan_standard",
            name = "Standard",
            durationDays = 30,
            priceUzs = 45000,
            maxDevices = 3,
            features = "Barcha Live TV + Filmlar va Seriallar • Full HD • 3 ta qurilma • EPG arxiv",
            active = true,
            sortOrder = 2
        ),
        PlanItem(
            id = "plan_premium",
            name = "Premium",
            durationDays = 30,
            priceUzs = 69000,
            maxDevices = 5,
            features = "To‘liq katalog + 4K HDR premyeralar • 5 ta qurilma • Ustuvor qo‘llab-quvvatlash",
            active = true,
            sortOrder = 3
        )
    )

    val defaultChannels = listOf(
        ChannelItem(
            id = "ch_zeno_sport",
            providerStreamId = "xt_101",
            name = "ZENO Sport HD",
            category = "Sport",
            channelNumber = 1,
            badgeCode = "ZSP",
            streamUrl = STREAM_HLS_MUX,
            qualityLabel = "FHD",
            catchupSupported = true,
            catchupDays = 7,
            nowTitle = "Chempionlar ligasi: Final sharhi",
            nextTitle = "Futbol tahlil studiyasi",
            published = true
        ),
        ChannelItem(
            id = "ch_zeno_kino",
            providerStreamId = "xt_102",
            name = "ZENO Kino 4K",
            category = "Kino",
            channelNumber = 2,
            badgeCode = "ZKN",
            streamUrl = STREAM_HLS_BIPBOP,
            qualityLabel = "4K",
            catchupSupported = true,
            catchupDays = 3,
            nowTitle = "Ufqdan Narida (Maxsus namoyish)",
            nextTitle = "Kino olami yangiliklari",
            published = true
        ),
        ChannelItem(
            id = "ch_zeno_news",
            providerStreamId = "xt_103",
            name = "ZENO Yangiliklar",
            category = "Yangiliklar",
            channelNumber = 3,
            badgeCode = "ZNW",
            streamUrl = STREAM_HLS_MUX,
            qualityLabel = "FHD",
            catchupSupported = true,
            catchupDays = 5,
            nowTitle = "So‘nggi xabarlar: Jonli efir",
            nextTitle = "Iqtisodiyot va texnologiya",
            published = true
        ),
        ChannelItem(
            id = "ch_zeno_doc",
            providerStreamId = "xt_104",
            name = "Ipak Yo‘li Doc",
            category = "Hujjatli",
            channelNumber = 4,
            badgeCode = "IYD",
            streamUrl = STREAM_HLS_BIPBOP,
            qualityLabel = "HD",
            catchupSupported = false,
            catchupDays = 0,
            nowTitle = "Samarqand sirlari",
            nextTitle = "Osiyo cho‘llari hayoti",
            published = true
        ),
        ChannelItem(
            id = "ch_zeno_kids",
            providerStreamId = "xt_105",
            name = "Bolajon HD",
            category = "Bolalar",
            channelNumber = 5,
            badgeCode = "BLJ",
            streamUrl = STREAM_MP4_BBB,
            qualityLabel = "HD",
            catchupSupported = true,
            catchupDays = 3,
            nowTitle = "Quvnoq sarguzashtlar",
            nextTitle = "Ertaklar dunyosi",
            published = true
        ),
        ChannelItem(
            id = "ch_zeno_music",
            providerStreamId = "xt_106",
            name = "Navo Pulse",
            category = "Musiqa",
            channelNumber = 6,
            badgeCode = "NVP",
            streamUrl = STREAM_HLS_MUX,
            qualityLabel = "FHD",
            catchupSupported = false,
            catchupDays = 0,
            nowTitle = "Tungi elektron ritmlar",
            nextTitle = "Top-20 xit parad",
            published = true
        )
    )

    val defaultMovies = listOf(
        MovieItem(
            id = "mv_ufqdan_narida",
            providerStreamId = "vod_201",
            title = "Ufqdan Narida",
            description = "Yaqin kelajakda qadimiy vodiy ustidagi sirli shaharga yo‘l olgan tadqiqotchi insoniyat taqdirini o‘zgartiradigan haqiqatga duch keladi.",
            genre = "Fantastika",
            year = 2026,
            durationMinutes = 128,
            rating = 8.9,
            qualityLabel = "4K HDR",
            posterKey = "hero",
            streamUrl = STREAM_MP4_TEARS,
            trailerUrl = STREAM_MP4_BLAZES,
            audioTracks = "O‘zbekcha, Ruscha, Inglizcha",
            subtitleTracks = "O‘zbekcha, Ruscha, Inglizcha",
            published = true
        ),
        MovieItem(
            id = "mv_tungi_trassa",
            providerStreamId = "vod_202",
            title = "Tungi Trassa",
            description = "Yomg‘irli megapolisda yashirin dalillarni yetkazib berishi kerak bo‘lgan haydovchi bir kechada butun shahar tizimiga qarshi chiqadi.",
            genre = "Jangari",
            year = 2025,
            durationMinutes = 114,
            rating = 8.4,
            qualityLabel = "FHD",
            posterKey = "action",
            streamUrl = STREAM_MP4_BLAZES,
            trailerUrl = STREAM_MP4_TEARS,
            audioTracks = "O‘zbekcha, Ruscha",
            subtitleTracks = "O‘zbekcha, Ruscha",
            published = true
        ),
        MovieItem(
            id = "mv_somon_yoli",
            providerStreamId = "vod_203",
            title = "Somon Yo‘li Sirlari",
            description = "Uzoq sayyora halqalari orasida aloqani tiklash uchun jo‘natilgan ekspeditsiya kutilmagan kosmik hodisaga guvoh bo‘ladi.",
            genre = "Fantastika",
            year = 2026,
            durationMinutes = 142,
            rating = 9.1,
            qualityLabel = "4K HDR",
            posterKey = "scifi",
            streamUrl = STREAM_MP4_SINTEL,
            trailerUrl = STREAM_MP4_TEARS,
            audioTracks = "O‘zbekcha, Inglizcha",
            subtitleTracks = "O‘zbekcha, Ruscha",
            published = true
        ),
        MovieItem(
            id = "mv_stadion_yuragi",
            providerStreamId = "vod_204",
            title = "Final Kechasi",
            description = "Katta chempionat oldidan yosh murabbiy va jamoa a’zolari ishonch, mehnat va g‘alaba yo‘lida birlashadilar.",
            genre = "Drama",
            year = 2024,
            durationMinutes = 109,
            rating = 8.2,
            qualityLabel = "FHD",
            posterKey = "sport",
            streamUrl = STREAM_MP4_BBB,
            trailerUrl = STREAM_MP4_BLAZES,
            audioTracks = "O‘zbekcha, Ruscha",
            subtitleTracks = "O‘zbekcha",
            published = true
        ),
    )

    val defaultSeries = listOf(
        SeriesItem(
            id = "sr_registon_soyalari",
            providerSeriesId = "ser_301",
            title = "Registon Soyalari",
            description = "Buyuk Ipak Yo‘li davrida Samarqandda sodir bo‘lgan tarixiy voqealar, sadoqat va ilm-fan rivoji haqidagi keng qamrovli serial.",
            genre = "Tarixiy drama",
            year = 2026,
            seasonsCount = 2,
            rating = 9.2,
            posterKey = "drama",
            streamUrl = STREAM_MP4_SINTEL,
            published = true
        ),
        SeriesItem(
            id = "sr_kiber_chizgi",
            providerSeriesId = "ser_302",
            title = "Neon Chiziq",
            description = "Tungi poytaxtda yashirin algoritmlar ortidagi sirni ochishga bel bog‘lagan jurnalist va dasturchining keskin tergovlari.",
            genre = "Triller",
            year = 2025,
            seasonsCount = 2,
            rating = 8.6,
            posterKey = "action",
            streamUrl = STREAM_MP4_TEARS,
            published = true
        ),
        SeriesItem(
            id = "sr_orbit_9",
            providerSeriesId = "ser_303",
            title = "Orbit 9",
            description = "Koinot stansiyasida yashovchi muhandislar jamoasi Yerdan kelgan oxirgi signalni izlab yangi sayyora tomon otlanadi.",
            genre = "Fantastika",
            year = 2026,
            seasonsCount = 3,
            rating = 8.8,
            posterKey = "scifi",
            streamUrl = STREAM_HLS_BIPBOP,
            published = true
        ),
    )

    fun buildEpgForChannel(channel: ChannelItem): List<EpgProgram> {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.set(Calendar.MINUTE, if (cal.get(Calendar.MINUTE) >= 30) 30 else 0)
        cal.set(Calendar.SECOND, 0)
        val currentStart = cal.timeInMillis

        val entries = listOf(
            Triple(-120, 60, "Tonggi dastur va sharhlar"),
            Triple(-60, 60, "Maxsus reportaj"),
            Triple(0, 60, channel.nowTitle.ifBlank { "Jonli efir dasturi" }),
            Triple(60, 60, channel.nextTitle.ifBlank { "Keyingi ko‘rsatuv" }),
            Triple(120, 60, "Kechki tahlil va mehmon"),
            Triple(180, 90, "Tungi kino / Sport takrori"),
        )
        val elapsedMinutes = ((System.currentTimeMillis() - currentStart) / 60000f).coerceIn(0f, 60f)

        return entries.mapIndexed { idx, (offsetMin, durationMin, title) ->
            val startMs = currentStart + offsetMin * 60_000L
            val endMs = startMs + durationMin * 60_000L
            val isCurrent = offsetMin == 0
            val isPast = offsetMin < 0
            EpgProgram(
                id = "${channel.id}_epg_$idx",
                title = title,
                startTimeText = formatter.format(startMs),
                endTimeText = formatter.format(endMs),
                description = "${channel.name} efir jadvali bo‘yicha rasmiy ko‘rsatuv.",
                current = isCurrent,
                progress = if (isCurrent) (elapsedMinutes / durationMin).coerceIn(0.08f, 0.96f) else 0f,
                hasArchive = isPast && channel.catchupSupported,
                archiveOffsetMinutes = if (isPast) -offsetMin else 0
            )
        }
    }

    fun buildEpisodesForSeries(series: SeriesItem, season: Int): List<EpisodeItem> {
        val titles = when (season) {
            1 -> listOf("Muqaddima", "Yashirin xarita", "Tungi uchrashuv", "Sadoqat sinovi", "Burilish nuqtasi")
            2 -> listOf("Yangi ufq", "Ko‘rinmas izlar", "Toshkentdan xat", "So‘nggi qaror")
            else -> listOf("Uchinchi bosqich", "Signal", "Qaytish yo‘li")
        }
        val streams = listOf(series.streamUrl.ifBlank { STREAM_MP4_SINTEL }, STREAM_MP4_TEARS, STREAM_HLS_BIPBOP, STREAM_MP4_BLAZES)
        return titles.mapIndexed { idx, title ->
            EpisodeItem(
                seasonNumber = season,
                episodeNumber = idx + 1,
                title = title,
                durationMinutes = 42 + (idx * 5),
                streamUrl = streams[idx % streams.size]
            )
        }
    }
}
