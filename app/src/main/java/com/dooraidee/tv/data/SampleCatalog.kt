package com.dooraidee.tv.data

import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform

object SampleCatalog {

    val items: List<MediaItem> = listOf(
        // ==================== MOVIES ====================
        MediaItem(
            id = "sample_movie_dune2",
            title = "ดูน ภาคสอง",
            subtitle = "Dune: Part Two",
            overview = "พอล อะเทรดีส ร่วมมือกับชานีและชาวเฟรเมนเพื่อล้างแค้นผู้สมคบคิดที่ทำลายครอบครัวของเขา พร้อมเผชิญทางเลือกระหว่างความรักกับชะตากรรมของจักรวาล",
            posterUrl = "https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/xOMo8BRK7PfcJv9JCnx7s5hj0PX.jpg",
            releaseDate = "2024-02-29",
            year = "2024",
            imdbRating = 8.5,
            imdbId = "tt15239678",
            category = Category.MOVIE,
            platforms = listOf(Platform.HBO_MAX, Platform.PRIME_VIDEO),
            directLinks = mapOf(
                Platform.HBO_MAX to "https://play.max.com/search?q=Dune+Part+Two",
                Platform.PRIME_VIDEO to "https://www.primevideo.com/search/ref=atv_nb_sr?phrase=Dune+Part+Two",
                Platform.YOUTUBE to "https://www.youtube.com/watch?v=Way9Dexny3w"
            ),
            isTrending = true,
            popularityScore = 46.8,
            genres = listOf("ไซไฟ", "ผจญภัย", "ดราม่า")
        ),
        MediaItem(
            id = "sample_movie_lahnmah",
            title = "หลานม่า",
            subtitle = "How to Make Millions Before Grandma Dies",
            overview = "เอ็ม ตัดสินใจลาออกจากเกมเมอร์มาดูแลอาม่าที่ป่วยระยะสุดท้ายเพื่อหวังมรดก แต่ช่วงเวลาที่ได้อยู่ด้วยกันกลับเปลี่ยนมุมมองชีวิตของเขาไปตลอดกาล",
            posterUrl = "https://image.tmdb.org/t/p/w500/9Xa0Grd2jq2lM2gqcoTB4F9TjMd.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/6Ypt0zspYChnZM6JWVOirbUaBx3.jpg",
            releaseDate = "2024-04-04",
            year = "2024",
            imdbRating = 8.0,
            imdbId = "tt31392609",
            category = Category.MOVIE,
            platforms = listOf(Platform.NETFLIX),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=How+to+Make+Millions+Before+Grandma+Dies"
            ),
            isTrending = true,
            popularityScore = 43.6,
            genres = listOf("ดราม่า", "ครอบครัว")
        ),
        MediaItem(
            id = "sample_movie_deadpool_wolverine",
            title = "เดดพูล & วูล์ฟเวอรีน",
            subtitle = "Deadpool & Wolverine",
            overview = "เวด วิลสัน ถูกดึงตัวเข้าสู่ภารกิจกอบกู้จักรวาลร่วมกับวูล์ฟเวอรีนจอมเดือดในศึกมัลติเวิร์สสุดป่วน",
            posterUrl = "https://image.tmdb.org/t/p/w500/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/yDHYTfA3R0jFYba16jBB1ef8oIt.jpg",
            releaseDate = "2024-07-24",
            year = "2024",
            imdbRating = 7.6,
            imdbId = "tt6263850",
            category = Category.MOVIE,
            platforms = listOf(Platform.DISNEY_PLUS),
            directLinks = mapOf(
                Platform.DISNEY_PLUS to "https://www.disneyplus.com/search?q=Deadpool+and+Wolverine"
            ),
            isTrending = true,
            popularityScore = 41.2,
            genres = listOf("แอ็กชัน", "ตลก", "ไซไฟ")
        ),
        MediaItem(
            id = "sample_movie_oppenheimer",
            title = "ออพเพนไฮเมอร์",
            subtitle = "Oppenheimer",
            overview = "เรื่องราวชีวิตของ เจ. โรเบิร์ต ออพเพนไฮเมอร์ นักฟิสิกส์ผู้เป็นหัวหน้าโครงการแมนฮัตตันในการสร้างระเบิดปรมาณูลูกแรกของโลก",
            posterUrl = "https://image.tmdb.org/t/p/w500/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/fm6KqXpk3M2HVveHwCrBSSBaO0V.jpg",
            releaseDate = "2023-07-20",
            year = "2023",
            imdbRating = 8.3,
            imdbId = "tt15398776",
            category = Category.MOVIE,
            platforms = listOf(Platform.NETFLIX, Platform.HBO_MAX),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=Oppenheimer",
                Platform.HBO_MAX to "https://play.max.com/search?q=Oppenheimer"
            ),
            isTrending = false,
            popularityScore = 30.8,
            genres = listOf("ดราม่า", "ประวัติศาสตร์")
        ),
        MediaItem(
            id = "sample_movie_inside_out2",
            title = "มหัศจรรย์อารมณ์อลเวง 2",
            subtitle = "Inside Out 2",
            overview = "เมื่อไรลีย์ก้าวเข้าสู่วัยรุ่น ศูนย์บัญชาการอารมณ์ต้องรับมือกับอารมณ์ใหม่ๆ อย่างความกังวล ความอิจฉา และความเขินอาย",
            posterUrl = "https://image.tmdb.org/t/p/w500/vpnVM9B6NMmQpWeZvzLvDESb2QY.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/stKGOm8UyhuLPR9sZLjs5AkmncA.jpg",
            releaseDate = "2024-06-12",
            year = "2024",
            imdbRating = 7.6,
            imdbId = "tt22022452",
            category = Category.MOVIE,
            platforms = listOf(Platform.DISNEY_PLUS),
            directLinks = mapOf(
                Platform.DISNEY_PLUS to "https://www.disneyplus.com/search?q=Inside+Out+2"
            ),
            isTrending = true,
            popularityScore = 35.6,
            genres = listOf("แอนิเมชัน", "ครอบครัว", "ตลก")
        ),
        MediaItem(
            id = "sample_movie_roadhouse",
            title = "โรดเฮาส์",
            subtitle = "Road House",
            overview = "อดีตนักสู้ UFC รับงานเป็นการ์ดประจำบาร์ริมถนนในฟลอริดาคีย์ส ก่อนพบว่าสวรรค์แห่งนี้ซ่อนแก๊งอิทธิพลมืดไว้เบื้องหลัง",
            posterUrl = "https://image.tmdb.org/t/p/w500/bXi6IQiQDHD00JFio5ZSZOeRSBh.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/oe7mWkvYhK4PLRNAVSvonzyUXNy.jpg",
            releaseDate = "2024-03-21",
            year = "2024",
            imdbRating = 6.2,
            imdbId = "tt3359350",
            category = Category.MOVIE,
            platforms = listOf(Platform.PRIME_VIDEO),
            directLinks = mapOf(
                Platform.PRIME_VIDEO to "https://www.primevideo.com/search/ref=atv_nb_sr?phrase=Road+House"
            ),
            isTrending = false,
            popularityScore = 11.6,
            genres = listOf("แอ็กชัน", "ระทึกขวัญ")
        ),
        MediaItem(
            id = "sample_movie_interstellar",
            title = "อินเตอร์สเตลลาร์ ทะยานดาวกู้โลก",
            subtitle = "Interstellar",
            overview = "ทีมนักสำรวจอวกาศเดินทางผ่านรูหนอนเพื่อค้นหาดาวดวงใหม่ให้มนุษยชาติท่ามกลางวิกฤตโลกกำลังล่มสลาย",
            posterUrl = "https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/xJHokMbljvjADYdit5fK5VQsXEG.jpg",
            releaseDate = "2014-11-06",
            year = "2014",
            imdbRating = 8.7,
            imdbId = "tt0816692",
            category = Category.MOVIE,
            platforms = listOf(Platform.NETFLIX, Platform.PRIME_VIDEO),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=Interstellar",
                Platform.PRIME_VIDEO to "https://www.primevideo.com/search/ref=atv_nb_sr?phrase=Interstellar"
            ),
            isTrending = false,
            popularityScore = 32.4,
            genres = listOf("ไซไฟ", "ผจญภัย", "ดราม่า")
        ),
        MediaItem(
            id = "sample_movie_twilight_warriors",
            title = "จอมยุทธแห่งเกาลูน",
            subtitle = "Twilight of the Warriors: Walled In",
            overview = "ชายหนุ่มผู้ลี้ภัยหลบหนีเข้าไปในนครกำแพงเกาลูนและได้พบมิตรภาพและการต่อสู้เพื่อปกป้องบ้านจากแก๊งมาเฟีย",
            posterUrl = "https://image.tmdb.org/t/p/w500/w46Vw536HwNnEzOa7J24YH9DPRS.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/z121dSTR7PY9KxKuvwiIFSYW8cf.jpg",
            releaseDate = "2024-05-01",
            year = "2024",
            imdbRating = 7.1,
            imdbId = "tt20316748",
            category = Category.MOVIE,
            platforms = listOf(Platform.IQIYI, Platform.NETFLIX),
            directLinks = mapOf(
                Platform.IQIYI to "https://iq.com/search?query=Twilight+of+the+Warriors",
                Platform.NETFLIX to "https://www.netflix.com/search?q=Twilight+of+the+Warriors"
            ),
            isTrending = true,
            popularityScore = 23.6,
            genres = listOf("แอ็กชัน", "อาชญากรรม")
        ),

        // ==================== SERIES ====================
        MediaItem(
            id = "sample_series_squid_game2",
            title = "สควิดเกม เล่นลุ้นตาย ซีซั่น 2",
            subtitle = "Squid Game Season 2",
            overview = "ซองกีฮุน กลับเข้าสู่เกมมรณะอีกครั้งพร้อมเป้าหมายในการเปิดโปงผู้อยู่เบื้องหลังและยุติเกมเดิมพันชีวิตนี้ให้ได้",
            posterUrl = "https://image.tmdb.org/t/p/w500/dDlEmu3EZ0Pgg93K2SVNLCjCSvE.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/2meX1nMdScFOoV4370rqHWKmXhY.jpg",
            releaseDate = "2024-12-26",
            year = "2024",
            imdbRating = 8.0,
            imdbId = "tt10919420",
            category = Category.SERIES,
            platforms = listOf(Platform.NETFLIX),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/title/81040344"
            ),
            isTrending = true,
            popularityScore = 49.2,
            genres = listOf("ระทึกขวัญ", "ดราม่า", "แอ็กชัน"),
            episodeCount = 7,
            latestEpisodeNumber = 7
        ),
        MediaItem(
            id = "sample_series_shogun",
            title = "โชกุน",
            subtitle = "Shōgun",
            overview = "ญี่ปุ่นยุค ค.ศ. 1600 เมื่อเรือยุโรปเกยตื้นในหมู่บ้านชาวประมง นำไปสู่เกมการเมืองและการช่วงชิงอำนาจครั้งประวัติศาสตร์",
            posterUrl = "https://image.tmdb.org/t/p/w500/7O4iVfOMQmdCSxhOg1WnzG1AgYT.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/5zmiBoMzeeVdQ62no55JOJMY498.jpg",
            releaseDate = "2024-02-27",
            year = "2024",
            imdbRating = 8.6,
            imdbId = "tt2788316",
            category = Category.SERIES,
            platforms = listOf(Platform.DISNEY_PLUS),
            directLinks = mapOf(
                Platform.DISNEY_PLUS to "https://www.disneyplus.com/search?q=Shogun"
            ),
            isTrending = true,
            popularityScore = 38.8,
            genres = listOf("ดราม่า", "ประวัติศาสตร์", "สงคราม"),
            episodeCount = 10,
            latestEpisodeNumber = 10
        ),
        MediaItem(
            id = "sample_series_the_last_of_us",
            title = "เดอะ ลาสต์ ออฟ อัส",
            subtitle = "The Last of Us",
            overview = "ยี่สิบปีหลังอารยธรรมล่มสลาย โจเอลต้องพาเอลลี่เด็กสาวผู้เป็นความหวังสุดท้ายของมนุษยชาติเดินทางข้ามสหรัฐอเมริกา",
            posterUrl = "https://image.tmdb.org/t/p/w500/uKvVjHNqB5VmOrdxqAt2F7J78ED.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/uDgy6hyPd82kOHh6I95FLtLnj6p.jpg",
            releaseDate = "2025-04-13",
            year = "2025",
            imdbRating = 8.7,
            imdbId = "tt3581920",
            category = Category.SERIES,
            platforms = listOf(Platform.HBO_MAX),
            directLinks = mapOf(
                Platform.HBO_MAX to "https://play.max.com/search?q=The+Last+of+Us"
            ),
            isTrending = true,
            popularityScore = 42.8,
            genres = listOf("ดราม่า", "ไซไฟ", "ระทึกขวัญ"),
            episodeCount = 16,
            latestEpisodeNumber = 7,
            latestEpisodeDate = "2025-05-25"
        ),
        MediaItem(
            id = "sample_series_fallout",
            title = "ฟอลล์เอาต์ ภารกิจฝ่าแดนฝุ่นมฤตยู",
            subtitle = "Fallout",
            overview = "ลูซี่ หญิงสาวจากหลุมหลบภัยใต้ดินต้องออกสู่พื้นผิวโลกหลังสงครามนิวเคลียร์ที่เต็มไปด้วยอันตรายและความลับ",
            posterUrl = "https://image.tmdb.org/t/p/w500/AnsSKR9LuK0T9bAOcPVA3PUvyWj.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/coaPCIqQBPUZsOnJcWZxhaORcDT.jpg",
            releaseDate = "2024-04-10",
            year = "2024",
            imdbRating = 8.4,
            imdbId = "tt12637874",
            category = Category.SERIES,
            platforms = listOf(Platform.PRIME_VIDEO),
            directLinks = mapOf(
                Platform.PRIME_VIDEO to "https://app.primevideo.com/search?phrase=Fallout"
            ),
            isTrending = true,
            popularityScore = 37.2,
            genres = listOf("ไซไฟ", "แอ็กชัน", "ผจญภัย"),
            episodeCount = 8,
            latestEpisodeNumber = 8
        ),
        MediaItem(
            id = "sample_series_house_of_dragon",
            title = "ตระกูลแห่งมังกร",
            subtitle = "House of the Dragon",
            overview = "เรื่องราวสงครามกลางเมืองของตระกูลทาร์แกเรียนและการแย่งชิงบัลลังก์เหล็กก่อนยุค Game of Thrones กว่า 200 ปี",
            posterUrl = "https://image.tmdb.org/t/p/w500/t9XkeE7HzOsdQcDDDapDYh8Rrmt.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/etj8E2o0Bud0HkONVQPjyCkIvpv.jpg",
            releaseDate = "2024-06-16",
            year = "2024",
            imdbRating = 8.4,
            imdbId = "tt11198330",
            category = Category.SERIES,
            platforms = listOf(Platform.HBO_MAX),
            directLinks = mapOf(
                Platform.HBO_MAX to "https://play.max.com/search?q=House+of+the+Dragon"
            ),
            isTrending = false,
            popularityScore = 31.6,
            genres = listOf("แฟนตาซี", "ดราม่า", "แอ็กชัน"),
            episodeCount = 18,
            latestEpisodeNumber = 8,
            latestEpisodeDate = "2024-08-04"
        ),
        MediaItem(
            id = "sample_series_fated_hearts",
            title = "อริรักลิขิตใจ",
            subtitle = "Story of Kunning Palace",
            overview = "เจียงเสวี่ยหนิง ได้รับโอกาสย้อนเวลากลับไปแก้ไขอดีตในวังหลวง พร้อมเผชิญเกมชิงอำนาจและความรักที่ไม่อาจคาดเดา",
            posterUrl = "https://image.tmdb.org/t/p/w500/8b8R8l88Qje9dn9OE8PY05Nxl1X.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/3V4kLQg0kSqPLctI5ziYWabAZYF.jpg",
            releaseDate = "2024-01-15",
            year = "2024",
            imdbRating = 8.1,
            imdbId = "tt27721378",
            category = Category.SERIES,
            platforms = listOf(Platform.IQIYI),
            directLinks = mapOf(
                Platform.IQIYI to "https://iq.com/search?query=Story+of+Kunning+Palace"
            ),
            isTrending = true,
            popularityScore = 25.2,
            genres = listOf("โรแมนติก", "ประวัติศาสตร์", "ดราม่า"),
            episodeCount = 38,
            latestEpisodeNumber = 38
        ),
        MediaItem(
            id = "sample_series_the_boys",
            title = "ก๊วนหนุ่มซ่าล่าซูเปอร์ฮีโร่",
            subtitle = "The Boys",
            overview = "กลุ่มศาลเตี้ยที่ลุกขึ้นสู้กับเหล่าซูเปอร์ฮีโร่ผู้ใช้อำนาจในทางที่ผิดและบริษัทวอทที่คอยปกปิดความลับ",
            posterUrl = "https://image.tmdb.org/t/p/w500/2zmTngn1tYC1AvfnrFLhxeD82hz.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/7cqKGQMnNabzOpi7qaIgZvQ7NGV.jpg",
            releaseDate = "2024-06-13",
            year = "2024",
            imdbRating = 8.7,
            imdbId = "tt1190634",
            category = Category.SERIES,
            platforms = listOf(Platform.PRIME_VIDEO),
            directLinks = mapOf(
                Platform.PRIME_VIDEO to "https://app.primevideo.com/search?phrase=The+Boys"
            ),
            isTrending = false,
            popularityScore = 34.0,
            genres = listOf("แอ็กชัน", "ไซไฟ", "ตลก"),
            episodeCount = 32,
            latestEpisodeNumber = 8,
            latestEpisodeDate = "2024-07-18"
        ),
        MediaItem(
            id = "sample_series_moving",
            title = "มูฟวิ่ง พลังเหนือมนุษย์",
            subtitle = "Moving",
            overview = "เด็กนักเรียนมัธยมปลายที่ซ่อนพลังวิเศษจากพ่อแม่ต้องร่วมมือกันรับมือภัยคุกคามจากองค์กรลับข้ามรุ่น",
            posterUrl = "https://image.tmdb.org/t/p/w500/vf9SNXNAFqzKBGksFwrXhkg9cb7.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/29jWaRhKtey1efp5G7Fu97NAmzz.jpg",
            releaseDate = "2023-08-09",
            year = "2023",
            imdbRating = 8.4,
            imdbId = "tt24640580",
            category = Category.SERIES,
            platforms = listOf(Platform.DISNEY_PLUS),
            directLinks = mapOf(
                Platform.DISNEY_PLUS to "https://www.disneyplus.com/search?q=Moving"
            ),
            isTrending = false,
            popularityScore = 27.6,
            genres = listOf("แอ็กชัน", "แฟนตาซี", "ดราม่า"),
            episodeCount = 20,
            latestEpisodeNumber = 20
        ),

        // ==================== ANIME ====================
        MediaItem(
            id = "sample_anime_solo_leveling",
            title = "โซโล่ เลเวลลิ่ง",
            subtitle = "Solo Leveling",
            overview = "ซองจินอู ฮันเตอร์แรงก์ E ที่อ่อนแอที่สุดได้รับระบบลึกลับที่ทำให้เขาสามารถเลเวลอัปได้เพียงคนเดียวในโลก",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx151807-it355ZgzquUd.png",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/151807-37yfQA3ym8PA.jpg",
            releaseDate = "2025-01-05",
            year = "2025",
            imdbRating = 8.6,
            imdbId = "tt21209876",
            category = Category.ANIME,
            platforms = listOf(Platform.CRUNCHYROLL, Platform.NETFLIX, Platform.BILIBILI, Platform.IQIYI),
            directLinks = mapOf(
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/series/GDKHZEJ0K/solo-leveling",
                Platform.NETFLIX to "https://www.netflix.com/title/81749761",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=Solo+Leveling",
                Platform.IQIYI to "https://iq.com/search?query=Solo+Leveling"
            ),
            isTrending = true,
            popularityScore = 48.4,
            genres = listOf("แอ็กชัน", "แฟนตาซี", "ผจญภัย"),
            episodeCount = 25,
            latestEpisodeNumber = 25,
            latestEpisodeDate = "2025-03-29"
        ),
        MediaItem(
            id = "sample_anime_frieren",
            title = "คำอธิษฐานในวันที่จากลา",
            subtitle = "Frieren: Beyond Journey's End",
            overview = "หลังปราบจอมมารสำเร็จ ฟรีเรนนักเวทเอลฟ์ออกเดินทางอีกครั้งเพื่อทำความเข้าใจความหมายของเวลาและหัวใจมนุษย์",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx154587-qQTzQnEJJ3oB.jpg",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/154587-ivXNJ23SM1xB.jpg",
            releaseDate = "2023-09-29",
            year = "2023",
            imdbRating = 8.9,
            imdbId = "tt22248376",
            category = Category.ANIME,
            platforms = listOf(Platform.NETFLIX, Platform.BILIBILI, Platform.CRUNCHYROLL, Platform.IQIYI),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=Frieren",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=Frieren",
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/search?q=Frieren",
                Platform.IQIYI to "https://iq.com/search?query=Frieren"
            ),
            isTrending = true,
            popularityScore = 46.0,
            genres = listOf("แฟนตาซี", "ผจญภัย", "ดราม่า"),
            episodeCount = 28,
            latestEpisodeNumber = 28
        ),
        MediaItem(
            id = "sample_anime_dandadan",
            title = "ดันดาดัน",
            subtitle = "DAN DA DAN",
            overview = "โมโมะผู้เชื่อเรื่องผีกับโอคารุนผู้เชื่อเรื่องเอเลี่ยนต้องร่วมมือกันเอาตัวรอดจากเหตุการณ์เหนือธรรมชาติสุดมันส์และฮา",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx171018-60q1B6GK2Ghb.jpg",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/171018-SpwPNAduszXl.jpg",
            releaseDate = "2024-10-04",
            year = "2024",
            imdbRating = 8.4,
            imdbId = "tt30217403",
            category = Category.ANIME,
            platforms = listOf(Platform.NETFLIX, Platform.CRUNCHYROLL, Platform.BILIBILI),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=DAN+DA+DAN",
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/search?q=DAN+DA+DAN",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=DAN+DA+DAN"
            ),
            isTrending = true,
            popularityScore = 42.0,
            genres = listOf("แอ็กชัน", "ตลก", "ไซไฟ"),
            episodeCount = 12,
            latestEpisodeNumber = 12,
            latestEpisodeDate = "2024-12-20"
        ),
        MediaItem(
            id = "sample_anime_jujutsu",
            title = "มหาเวทย์ผนึกมาร",
            subtitle = "Jujutsu Kaisen",
            overview = "อิตาโดริ ยูจิ กลืนนิ้วของราชาคำสาปสุคุนะและก้าวเข้าสู่โรงเรียนไสยเวทเพื่อต่อสู้กับคำสาปที่คุกคามมนุษย์",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx145064-hSNRJM03pvv1.jpg",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/145064-esDtAY2He7sk.jpg",
            releaseDate = "2023-07-06",
            year = "2023",
            imdbRating = 8.6,
            imdbId = "tt12343534",
            category = Category.ANIME,
            platforms = listOf(Platform.CRUNCHYROLL, Platform.NETFLIX, Platform.BILIBILI, Platform.IQIYI),
            directLinks = mapOf(
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/search?q=Jujutsu+Kaisen",
                Platform.NETFLIX to "https://www.netflix.com/search?q=Jujutsu+Kaisen",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=Jujutsu+Kaisen",
                Platform.IQIYI to "https://iq.com/search?query=Jujutsu+Kaisen"
            ),
            isTrending = false,
            popularityScore = 39.6,
            genres = listOf("แอ็กชัน", "แฟนตาซี"),
            episodeCount = 47,
            latestEpisodeNumber = 47
        ),
        MediaItem(
            id = "sample_anime_one_piece",
            title = "วันพีซ",
            subtitle = "One Piece",
            overview = "มังกี้ ดี. ลูฟี่ และกลุ่มโจรสลัดหมวกฟางออกเดินเรือสู่แกรนด์ไลน์เพื่อตามหาสมบัติในตำนานและเป็นราชาโจรสลัด",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21-YCDoj1EkAxFn.jpg",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/21-wf37VakJmZqs.jpg",
            releaseDate = "1999-10-20",
            year = "2025",
            imdbRating = 9.0,
            imdbId = "tt0388629",
            category = Category.ANIME,
            platforms = listOf(Platform.BILIBILI, Platform.IQIYI, Platform.NETFLIX, Platform.CRUNCHYROLL),
            directLinks = mapOf(
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=One+Piece",
                Platform.IQIYI to "https://iq.com/search?query=One+Piece",
                Platform.NETFLIX to "https://www.netflix.com/search?q=One+Piece",
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/search?q=One+Piece"
            ),
            isTrending = true,
            popularityScore = 45.2,
            genres = listOf("ผจญภัย", "แอ็กชัน", "แฟนตาซี"),
            episodeCount = 1130,
            latestEpisodeNumber = 1130,
            latestEpisodeDate = "2025-05-18"
        ),
        MediaItem(
            id = "sample_anime_demon_slayer",
            title = "ดาบพิฆาตอสูร ภาคการสั่งสอนของเสาหลัก",
            subtitle = "Demon Slayer: Hashira Training Arc",
            overview = "ทันจิโร่และเหล่าหน่วยพิฆาตอสูรเข้ารับการฝึกสุดโหดจากเหล่าเสาหลักเพื่อเตรียมพร้อมรับศึกสุดท้ายกับมุซัน",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx166240-PBV7zukIHW7V.png",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/166240-YdxoEhrfwNk0.jpg",
            releaseDate = "2024-05-12",
            year = "2024",
            imdbRating = 8.6,
            imdbId = "tt9335498",
            category = Category.ANIME,
            platforms = listOf(Platform.NETFLIX, Platform.BILIBILI, Platform.CRUNCHYROLL, Platform.IQIYI),
            directLinks = mapOf(
                Platform.NETFLIX to "https://www.netflix.com/search?q=Demon+Slayer",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=Demon+Slayer",
                Platform.CRUNCHYROLL to "https://www.crunchyroll.com/search?q=Demon+Slayer",
                Platform.IQIYI to "https://iq.com/search?query=Demon+Slayer"
            ),
            isTrending = false,
            popularityScore = 36.4,
            genres = listOf("แอ็กชัน", "แฟนตาซี"),
            episodeCount = 8,
            latestEpisodeNumber = 8
        ),
        MediaItem(
            id = "sample_anime_bleach_tybw",
            title = "บลีช เทพมรณะ สงครามเลือดพันปี",
            subtitle = "BLEACH: Thousand-Year Blood War",
            overview = "คุโรซากิ อิจิโกะ และโซลโซไซตี้ต้องเผชิญหน้ากับการรุกรานของจักรวรรดิควินซี่ในสงครามชี้ชะตาสามโลก",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx116674-p3zK4PUX2Aag.jpg",
            backdropUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/116674-l2YlIyJzvGSV.jpg",
            releaseDate = "2024-10-05",
            year = "2024",
            imdbRating = 9.0,
            imdbId = "tt14986406",
            category = Category.ANIME,
            platforms = listOf(Platform.DISNEY_PLUS, Platform.BILIBILI, Platform.IQIYI),
            directLinks = mapOf(
                Platform.DISNEY_PLUS to "https://www.disneyplus.com/search?q=Bleach",
                Platform.BILIBILI to "https://www.bilibili.tv/en/search-result?q=Bleach",
                Platform.IQIYI to "https://iq.com/search?query=Bleach"
            ),
            isTrending = true,
            popularityScore = 34.8,
            genres = listOf("แอ็กชัน", "ผจญภัย", "แฟนตาซี"),
            episodeCount = 40,
            latestEpisodeNumber = 40,
            latestEpisodeDate = "2024-12-28"
        )
    )
}
