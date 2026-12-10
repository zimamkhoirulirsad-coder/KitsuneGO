package com.example.data.curriculum

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Complete Irodori Starter (入門) — Bab 0..18, A1 (初級1) — Bab 1..18, A2 (初級2) — Bab 1..18.
 * Bab 0 is built-in for instant startup; Starter/A1/A2 packs are lazy-loaded from lightweight
 * JSON assets so APK size and startup RAM stay minimal.
 */
object IrodoriCatalog {

    private val loadedPacks = linkedMapOf<IrodoriLevel, CurriculumPack>()
    private val loadLock = Any()
    private val _catalogVersion = MutableStateFlow(0)
    val catalogVersion: StateFlow<Int> = _catalogVersion.asStateFlow()

    fun ensureLoaded(context: Context) {
        IrodoriLevel.entries.forEach { ensureLevelLoaded(context, it) }
    }

    fun ensureLevelLoaded(context: Context, level: IrodoriLevel) {
        synchronized(loadLock) {
            if (loadedPacks.containsKey(level)) return
            val pack = IrodoriCurriculumLoader.loadLevelFromAssets(context.applicationContext, level)
            if (pack != null) {
                loadedPacks[level] = pack
                _catalogVersion.value += 1
            }
        }
    }

    val bab0Phrases: List<IrodoriPhrase> = listOf(
        // Section 1: 1. 出席をとります (Track 00-01 — PDF Halaman 1)
        IrodoriPhrase(
            id = "L00_PH_01",
            lessonId = "L00",
            unitId = "L00_U01",
            japanese = "出席をとります。",
            furigana = "しゅっせきをとります。",
            romaji = "Shusseki o torimasu.",
            indonesian = "Saya akan mengabsen.",
            speakerRole = "Sensei",
            usageNoteId = "Diucapkan guru di awal kelas sambil memegang daftar hadir sebelum memanggil nama siswa.",
            labelTag = "1",
            sceneCueId = "Guru berdiri di depan kelas membuka buku absensi."
        ),
        IrodoriPhrase(
            id = "L00_PH_02",
            lessonId = "L00",
            unitId = "L00_U01",
            japanese = "トンさん。",
            furigana = "トンさん。",
            romaji = "Ton-san.",
            indonesian = "Saudara/i Ton.",
            speakerRole = "Sensei",
            usageNoteId = "Akhiran 「〜さん」 adalah sapaan sopan untuk memanggil nama siswa/teman.",
            labelTag = "2",
            sceneCueId = "Guru memanggil nama siswa pertama: Ton."
        ),
        IrodoriPhrase(
            id = "L00_PH_03",
            lessonId = "L00",
            unitId = "L00_U01",
            japanese = "はい。",
            furigana = "はい。",
            romaji = "Hai.",
            indonesian = "Ya / Hadir.",
            speakerRole = "Siswa (Ton)",
            usageNoteId = "Jawaban sopan saat nama dipanggil absensi sambil mengangkat tangan.",
            labelTag = "3",
            sceneCueId = "Ton mengangkat tangan di kursinya saat namanya dipanggil."
        ),
        IrodoriPhrase(
            id = "L00_PH_03B",
            lessonId = "L00",
            unitId = "L00_U01",
            japanese = "マルシアさん。",
            furigana = "マルシアさん。",
            romaji = "Marushia-san.",
            indonesian = "Saudari Márcia.",
            speakerRole = "Sensei",
            usageNoteId = "Nama asing ditulis dengan huruf Katakana (マルシア) lalu ditambah 「さん」.",
            labelTag = "4",
            sceneCueId = "Guru melanjutkan absensi memanggil siswa berikutnya: Márcia."
        ),
        IrodoriPhrase(
            id = "L00_PH_03C",
            lessonId = "L00",
            unitId = "L00_U01",
            japanese = "はい。",
            furigana = "はい。",
            romaji = "Hai.",
            indonesian = "Ya / Hadir.",
            speakerRole = "Siswa (Márcia)",
            usageNoteId = "Jawab dengan jelas dan tegas 「はい。」 setiap kali guru memanggil namamu.",
            labelTag = "5",
            sceneCueId = "Márcia mengangkat tangan menjawab panggilan guru."
        ),
        // Section 2: 2. 始めましょう (Track 00-02 — PDF Halaman 1)
        IrodoriPhrase(
            id = "L00_PH_04",
            lessonId = "L00",
            unitId = "L00_U02",
            japanese = "始めましょう。",
            furigana = "はじめましょう。",
            romaji = "Hajimemashoo.",
            indonesian = "Mari kita mulai.",
            speakerRole = "Sensei",
            usageNoteId = "Pola 「〜ましょう」 berarti ajakan 'Mari kita...' di awal sesi pelajaran (授業 / jugyoo).",
            labelTag = "Mulai",
            sceneCueId = "Menandai dimulainya sesi pelajaran (授業 / jugyoo) pada jadwal kelas."
        ),
        IrodoriPhrase(
            id = "L00_PH_05",
            lessonId = "L00",
            unitId = "L00_U02",
            japanese = "休みましょう。",
            furigana = "やすみましょう。",
            romaji = "Yasumimashoo.",
            indonesian = "Mari kita istirahat.",
            speakerRole = "Sensei",
            usageNoteId = "Menandakan masuk ke waktu istirahat (休み時間 / yasumi-jikan) di sela pelajaran.",
            labelTag = "Istirahat",
            sceneCueId = "Menandai jeda waktu istirahat (休み時間 / yasumi-jikan) antar sesi."
        ),
        IrodoriPhrase(
            id = "L00_PH_06",
            lessonId = "L00",
            unitId = "L00_U02",
            japanese = "終わりましょう。",
            furigana = "おわりましょう。",
            romaji = "Owarimashoo.",
            indonesian = "Mari kita akhiri di sini.",
            speakerRole = "Sensei",
            usageNoteId = "Digunakan guru untuk menutup sesi pelajaran terakhir (授業) hari ini.",
            labelTag = "Selesai",
            sceneCueId = "Menandai berakhirnya seluruh sesi pelajaran (授業 / jugyoo)."
        ),
        // Section 3: 3. はい／いいえ (Track 00-03 — PDF Halaman 1)
        IrodoriPhrase(
            id = "L00_PH_07",
            lessonId = "L00",
            unitId = "L00_U03",
            japanese = "できましたか？",
            furigana = "できましたか？",
            romaji = "Dekimashita ka?",
            indonesian = "Apakah sudah selesai?",
            speakerRole = "Sensei",
            usageNoteId = "Guru menanyakan apakah latihan atau tugas kelas sudah selesai dikerjakan.",
            labelTag = "Tanya",
            sceneCueId = "Guru tersenyum menanyakan progres tugas seluruh kelas."
        ),
        IrodoriPhrase(
            id = "L00_PH_07B",
            lessonId = "L00",
            unitId = "L00_U03",
            japanese = "はい。",
            furigana = "はい。",
            romaji = "Hai.",
            indonesian = "Ya, sudah.",
            speakerRole = "Siswa 1",
            usageNoteId = "Jawaban singkat dan sopan ketika kamu sudah selesai mengerjakan tugas.",
            labelTag = "Sudah",
            sceneCueId = "Siswa yang sudah selesai tersenyum dan mengangguk sambil memegang bukunya."
        ),
        IrodoriPhrase(
            id = "L00_PH_08",
            lessonId = "L00",
            unitId = "L00_U03",
            japanese = "いいえ、まだです。",
            furigana = "いいえ、まだです。",
            romaji = "Iie, mada desu.",
            indonesian = "Tidak, belum.",
            speakerRole = "Siswa 2",
            usageNoteId = "Ungkapan sopan ketika belum selesai mengerjakan latihan ('まだ' = masih/belum).",
            labelTag = "Belum",
            sceneCueId = "Siswa masih berpikir dan menulis dengan pensil karena tugasnya belum selesai."
        ),
        // Section 4: 4. 聞いてください (Track 00-04 — PDF Halaman 2, item a–i)
        IrodoriPhrase(
            id = "L00_PH_09",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "聞いてください。",
            furigana = "きいてください。",
            romaji = "Kiite kudasai.",
            indonesian = "Tolong dengarkan.",
            speakerRole = "Sensei",
            usageNoteId = "Bentuk 「〜てください」 adalah permintaan sopan ('Tolong...'). Vokal 'i' panjang: ki-i-te.",
            labelTag = "a.",
            sceneCueId = "Guru memutar audio/CD dan meminta siswa menyimak dengan saksama."
        ),
        IrodoriPhrase(
            id = "L00_PH_10",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "言ってください。",
            furigana = "いってください。",
            romaji = "Itte kudasai.",
            indonesian = "Tolong ucapkan.",
            speakerRole = "Sensei",
            usageNoteId = "Guru memberi contoh ucapan lalu meminta siswa menirukan dengan suara lantang.",
            labelTag = "b.",
            sceneCueId = "Guru mengucapkan kata dan siswa menirukan pelafalannya bersama-sama."
        ),
        IrodoriPhrase(
            id = "L00_PH_11",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "見てください。",
            furigana = "みてください。",
            romaji = "Mite kudasai.",
            indonesian = "Tolong lihat.",
            speakerRole = "Sensei",
            usageNoteId = "Meminta perhatian siswa melihat ke papan tulis, layar, atau kartu gambar.",
            labelTag = "c.",
            sceneCueId = "Guru menunjuk ke papan tulis di depan kelas."
        ),
        IrodoriPhrase(
            id = "L00_PH_12",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "3ページを見てください。",
            furigana = "さんページをみてください。",
            romaji = "San-peeji o mite kudasai.",
            indonesian = "Tolong lihat halaman 3.",
            speakerRole = "Sensei",
            usageNoteId = "「ページ (peeji)」 berasal dari kata 'page' (halaman); angka 3 dibaca 「さん (san)」.",
            labelTag = "d.",
            sceneCueId = "Guru memegang buku terbuka dan siswa membuka buku di halaman 3."
        ),
        IrodoriPhrase(
            id = "L00_PH_13",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "ペアで話してください。",
            furigana = "ペアではなしてください。",
            romaji = "Pea de hanashite kudasai.",
            indonesian = "Tolong berbicara berpasangan.",
            speakerRole = "Sensei",
            usageNoteId = "「ペアで」 berarti secara berpasangan (2 orang) untuk latihan percakapan (kaiwa).",
            labelTag = "e.",
            sceneCueId = "Dua siswa saling berhadapan dan berlatih percakapan berpasangan."
        ),
        IrodoriPhrase(
            id = "L00_PH_14",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "読んでください。",
            furigana = "よんでください。",
            romaji = "Yonde kudasai.",
            indonesian = "Tolong baca.",
            speakerRole = "Sensei",
            usageNoteId = "Meminta siswa membaca teks di buku pelajaran atau lembar bacaan.",
            labelTag = "f.",
            sceneCueId = "Siswa memegang buku dan membaca teks bacaan dengan cermat."
        ),
        IrodoriPhrase(
            id = "L00_PH_15",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "書いてください。",
            furigana = "かいてください。",
            romaji = "Kaite kudasai.",
            indonesian = "Tolong tulis.",
            speakerRole = "Sensei",
            usageNoteId = "Meminta siswa menulis jawaban atau kosakata di buku catatan.",
            labelTag = "g.",
            sceneCueId = "Siswa menulis di buku catatan menggunakan pensil."
        ),
        IrodoriPhrase(
            id = "L00_PH_16",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "見せてください。",
            furigana = "みせてください。",
            romaji = "Misete kudasai.",
            indonesian = "Tolong perlihatkan.",
            speakerRole = "Sensei",
            usageNoteId = "Bedakan 「見てください (mite)」 = lihat vs 「見せてください (misete)」 = perlihatkan.",
            labelTag = "h.",
            sceneCueId = "Siswa mengangkat dan memperlihatkan hasil tulisannya kepada guru."
        ),
        IrodoriPhrase(
            id = "L00_PH_17",
            lessonId = "L00",
            unitId = "L00_U04",
            japanese = "来てください。",
            furigana = "きてください。",
            romaji = "Kite kudasai.",
            indonesian = "Tolong datang ke sini.",
            speakerRole = "Sensei",
            usageNoteId = "Perhatikan bunyi vokal pendek 「きて」 (datang) vs panjang 「きいて」 (dengarkan).",
            labelTag = "i.",
            sceneCueId = "Guru melambaikan tangan memanggil siswa maju ke depan kelas."
        ),
        // Section 5: 5. 質問があります (Track 00-05 — PDF Halaman 2)
        IrodoriPhrase(
            id = "L00_PH_18",
            lessonId = "L00",
            unitId = "L00_U05",
            japanese = "先生、質問があります。",
            furigana = "せんせい、しつもんがあります。",
            romaji = "Sensee, shitsumon ga arimasu.",
            indonesian = "Sensei, saya ada pertanyaan.",
            speakerRole = "Siswa 1",
            usageNoteId = "Angkat tangan di meja lalu ucapkan kalimat ini saat ingin bertanya kepada guru.",
            labelTag = "Tanya",
            sceneCueId = "Siswa mengangkat tangan sambil duduk di kursinya untuk bertanya ke guru."
        ),
        IrodoriPhrase(
            id = "L00_PH_19",
            lessonId = "L00",
            unitId = "L00_U05",
            japanese = "すみません。トイレに行ってもいいですか？",
            furigana = "すみません。トイレにいってもいいですか？",
            romaji = "Sumimasen. Toire ni ittemo ii desu ka?",
            indonesian = "Permisi. Bolehkah saya pergi ke toilet?",
            speakerRole = "Siswa 2",
            usageNoteId = "Pola 「〜てもいいですか？」 sangat berguna untuk meminta izin secara sopan di Jepang.",
            labelTag = "Izin",
            sceneCueId = "Siswa meminta izin dengan sopan kepada guru untuk pergi ke toilet."
        )
    )

    val bab0Units: List<IrodoriUnit> = listOf(
        // UNIT 0.1
        IrodoriUnit(
            id = "L00_U01",
            lessonId = "L00",
            order = 1,
            audioTrack = "X_00-01_kyoshitsu1",
            titleJp = "1. 出席をとります",
            titleFurigana = "しゅっせきをとります",
            titleId = "Absensi di Kelas",
            canDoId = "Memahami saat guru mengabsen (Ton-san, Márcia-san) dan menjawab 「はい。」 dengan sopan.",
            xpReward = 25,
            gemsReward = 10,
            accent = UnitAccent.TORII,
            pdfPageNumber = 1,
            studyLayout = StudyLayoutType.DIALOGUE,
            phrases = bab0Phrases.filter { it.unitId == "L00_U01" },
            exercises = listOf(
                QuizExercise(
                    id = "L00_U01_E1",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Apa arti ungkapan guru ini?",
                    japaneseText = "出席をとります。",
                    furiganaText = "しゅっせきをとります。",
                    romajiText = "Shusseki o torimasu.",
                    audioJapanese = "しゅっせきをとります。",
                    options = listOf(
                        "Saya akan mengabsen.",
                        "Mari kita istirahat.",
                        "Tolong dengarkan.",
                        "Saya ada pertanyaan."
                    ),
                    correctOption = "Saya akan mengabsen.",
                    explanationId = "「出席 (しゅっせき)」 berarti kehadiran/absensi, sehingga 「出席をとります」 artinya 'Saya akan mengabsen'."
                ),
                QuizExercise(
                    id = "L00_U01_E2",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Dengarkan audio lalu pilih jawaban yang tepat saat namamu dipanggil!",
                    japaneseText = "マルシアさん。",
                    furiganaText = "マルシアさん。",
                    romajiText = "Marushia-san.",
                    audioJapanese = "マルシアさん。",
                    options = listOf(
                        "はい。(Ya / Hadir)",
                        "いいえ、まだです。(Belum)",
                        "終わりましょう。(Mari akhiri)",
                        "書いてください。(Tolong tulis)"
                    ),
                    correctOption = "はい。(Ya / Hadir)",
                    explanationId = "Saat guru memanggil namamu dengan 「〜さん」, jawablah dengan 「はい。」 sambil mengangkat tangan."
                ),
                QuizExercise(
                    id = "L00_U01_E3",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Susun kalimat: 'Saya akan mengabsen.'",
                    japaneseText = "Saya akan mengabsen.",
                    audioJapanese = "しゅっせきをとります。",
                    wordBankTokens = listOf("出席", "を", "とります。", "はい。", "さん"),
                    correctSequence = listOf("出席", "を", "とります。"),
                    explanationId = "Urutan yang tepat adalah 「出席」 + partikel objek 「を」 + kata kerja 「とります。」."
                ),
                QuizExercise(
                    id = "L00_U01_E4",
                    type = ExerciseType.MATCH_PAIRS,
                    promptId = "Cocokkan ungkapan kelas dengan artinya!",
                    matchPairs = listOf(
                        MatchPair("p1", "教室の日本語", "きょうしつのにほんご", "Bahasa Jepang di Kelas"),
                        MatchPair("p2", "出席をとります", "しゅっせきをとります", "Saya akan mengabsen"),
                        MatchPair("p3", "トンさん", "トンさん", "Saudara/i Ton"),
                        MatchPair("p4", "はい", "はい", "Ya / Hadir")
                    ),
                    explanationId = "Hebat! Kamu sudah menguasai kosakata pembuka kelas di Irodori Bab 0."
                )
            )
        ),

        // UNIT 0.2
        IrodoriUnit(
            id = "L00_U02",
            lessonId = "L00",
            order = 2,
            audioTrack = "X_00-02_kyoshitsu2",
            titleJp = "2. 始めましょう",
            titleFurigana = "はじめましょう",
            titleId = "Jadwal Kelas & Aba-aba",
            canDoId = "Memahami aba-aba guru saat memulai pelajaran (授業), istirahat (休み時間), dan mengakhiri kelas.",
            xpReward = 30,
            gemsReward = 12,
            accent = UnitAccent.MATCHA,
            pdfPageNumber = 1,
            studyLayout = StudyLayoutType.SCHEDULE_TIMELINE,
            phrases = bab0Phrases.filter { it.unitId == "L00_U02" },
            exercises = listOf(
                QuizExercise(
                    id = "L00_U02_E1",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Guru berkata begini di awal kelas. Apa artinya?",
                    japaneseText = "始めましょう。",
                    furiganaText = "はじめましょう。",
                    romajiText = "Hajimemashoo.",
                    audioJapanese = "はじめましょう。",
                    options = listOf(
                        "Mari kita mulai.",
                        "Mari kita istirahat.",
                        "Mari kita akhiri.",
                        "Tolong baca."
                    ),
                    correctOption = "Mari kita mulai.",
                    explanationId = "「始めましょう (はじめましょう)」 digunakan guru untuk memulai pelajaran."
                ),
                QuizExercise(
                    id = "L00_U02_E2",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Dengarkan aba-aba guru! Aktivitas mana yang dimulai?",
                    japaneseText = "休みましょう。",
                    furiganaText = "やすみましょう。",
                    romajiText = "Yasumimashoo.",
                    audioJapanese = "やすみましょう。",
                    options = listOf(
                        "休み時間 (Waktu istirahat)",
                        "授業の始まり (Mulai pelajaran)",
                        "出席 (Absensi)",
                        "質問 (Bertanya)"
                    ),
                    correctOption = "休み時間 (Waktu istirahat)",
                    explanationId = "「休みましょう」 artinya 'Mari kita istirahat', menandakan masuknya 「休み時間 (やすみじかん)」."
                ),
                QuizExercise(
                    id = "L00_U02_E3",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Apa arti dari 「終わりましょう。」?",
                    japaneseText = "終わりましょう。",
                    furiganaText = "おわりましょう。",
                    romajiText = "Owarimashoo.",
                    audioJapanese = "おわりましょう。",
                    options = listOf(
                        "Mari kita akhiri di sini.",
                        "Mari kita mulai sekarang.",
                        "Tolong datang ke sini.",
                        "Apakah sudah selesai?"
                    ),
                    correctOption = "Mari kita akhiri di sini.",
                    explanationId = "「終わります (おわります)」 berarti selesai/berakhir, sehingga 「終わりましょう」 berarti 'Mari kita akhiri'."
                ),
                QuizExercise(
                    id = "L00_U02_E4",
                    type = ExerciseType.MATCH_PAIRS,
                    promptId = "Cocokkan jadwal kelas dan aba-abanya!",
                    matchPairs = listOf(
                        MatchPair("m1", "始めましょう", "はじめましょう", "Mari kita mulai"),
                        MatchPair("m2", "休みましょう", "やすみましょう", "Mari kita istirahat"),
                        MatchPair("m3", "終わりましょう", "おわりましょう", "Mari kita akhiri"),
                        MatchPair("m4", "授業", "じゅぎょう", "Pelajaran / Kelas")
                    ),
                    explanationId = "Mantap! Semua pola ajakan 「〜ましょう」 dan jadwal kelas sudah kamu kuasai."
                )
            )
        ),

        // UNIT 0.3
        IrodoriUnit(
            id = "L00_U03",
            lessonId = "L00",
            order = 3,
            audioTrack = "X_00-03_kyoshitsu3",
            titleJp = "3. はい／いいえ",
            titleFurigana = "はい／いいえ",
            titleId = "Sudah Selesai atau Belum?",
            canDoId = "Menjawab pertanyaan guru 「できましたか？」 dengan 「はい。」 atau 「いいえ、まだです。」.",
            xpReward = 25,
            gemsReward = 10,
            accent = UnitAccent.SORA,
            pdfPageNumber = 1,
            studyLayout = StudyLayoutType.DIALOGUE,
            phrases = bab0Phrases.filter { it.unitId == "L00_U03" },
            exercises = listOf(
                QuizExercise(
                    id = "L00_U03_E1",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Apa yang ditanyakan guru dengan kalimat ini?",
                    japaneseText = "できましたか？",
                    furiganaText = "できましたか？",
                    romajiText = "Dekimashita ka?",
                    audioJapanese = "できましたか？",
                    options = listOf(
                        "Apakah sudah selesai?",
                        "Bolehkah saya ke toilet?",
                        "Apakah kamu mendengarkan?",
                        "Mari kita mulai?"
                    ),
                    correctOption = "Apakah sudah selesai?",
                    explanationId = "「できましたか？」 dipakai guru untuk mengecek apakah siswa sudah selesai mengerjakan latihan."
                ),
                QuizExercise(
                    id = "L00_U03_E2",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Jika kamu BELUM selesai mengerjakan tugas, mana jawaban yang tepat?",
                    japaneseText = "できましたか？",
                    furiganaText = "できましたか？",
                    romajiText = "Dekimashita ka?",
                    audioJapanese = "できましたか？",
                    options = listOf(
                        "いいえ、まだです。",
                        "はい。",
                        "始めましょう。",
                        "出席をとります。"
                    ),
                    correctOption = "いいえ、まだです。",
                    explanationId = "「いいえ、まだです。」 artinya 'Belum.' (Tidak, masih belum selesai)."
                ),
                QuizExercise(
                    id = "L00_U03_E3",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Susun jawaban sopan untuk: 'Belum.'",
                    japaneseText = "Belum (masih mengerjakan).",
                    audioJapanese = "いいえ、まだです。",
                    wordBankTokens = listOf("いいえ、", "まだ", "です。", "はい、", "か？"),
                    correctSequence = listOf("いいえ、", "まだ", "です。"),
                    explanationId = "Kombinasi 「いいえ、」 + 「まだ」 (belum) + 「です。」 membentuk jawaban sopan yang natural."
                ),
                QuizExercise(
                    id = "L00_U03_E4",
                    type = ExerciseType.MATCH_PAIRS,
                    promptId = "Pasangkan ungkapan konfirmasi dengan maknanya!",
                    matchPairs = listOf(
                        MatchPair("c1", "できましたか？", "できましたか？", "Apakah sudah selesai?"),
                        MatchPair("c2", "はい。", "はい。", "Ya, sudah."),
                        MatchPair("c3", "いいえ、まだです。", "いいえ、まだです。", "Belum."),
                        MatchPair("c4", "休み時間", "やすみじかん", "Waktu istirahat")
                    ),
                    explanationId = "Keren! Sekarang kamu bisa merespons konfirmasi guru dengan percaya diri."
                )
            )
        ),

        // UNIT 0.4
        IrodoriUnit(
            id = "L00_U04",
            lessonId = "L00",
            order = 4,
            audioTrack = "X_00-04_kyoshitsu4",
            titleJp = "4. 聞いてください",
            titleFurigana = "きいてください",
            titleId = "9 Instruksi Kelas (a–i)",
            canDoId = "Memahami 9 instruksi kelas (a–i): dengar, ucapkan, lihat, halaman 3, bicara berpasangan, baca, tulis, perlihatkan, datang.",
            xpReward = 40,
            gemsReward = 15,
            accent = UnitAccent.FUJI,
            pdfPageNumber = 2,
            studyLayout = StudyLayoutType.INSTRUCTION_GRID,
            phrases = bab0Phrases.filter { it.unitId == "L00_U04" },
            exercises = listOf(
                QuizExercise(
                    id = "L00_U04_E1",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Dengarkan instruksi guru! Apa yang harus kamu lakukan?",
                    japaneseText = "聞いてください。",
                    furiganaText = "きいてください。",
                    romajiText = "Kiite kudasai.",
                    audioJapanese = "きいてください。",
                    options = listOf(
                        "Tolong dengarkan.",
                        "Tolong datang ke sini.",
                        "Tolong tulis.",
                        "Tolong baca."
                    ),
                    correctOption = "Tolong dengarkan.",
                    explanationId = "「聞いてください (きいてください)」 memiliki vokal 'i' panjang dan berarti 'Tolong dengarkan'."
                ),
                QuizExercise(
                    id = "L00_U04_E2",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Pilih arti yang tepat untuk instruksi ini:",
                    japaneseText = "3ページを見てください。",
                    furiganaText = "さんページをみてください。",
                    romajiText = "San-peeji o mite kudasai.",
                    audioJapanese = "さんページをみてください。",
                    options = listOf(
                        "Tolong lihat halaman 3.",
                        "Tolong baca 3 kali.",
                        "Tolong tulis di halaman 3.",
                        "Tolong berbicara berpasangan."
                    ),
                    correctOption = "Tolong lihat halaman 3.",
                    explanationId = "「3ページ (さんページ)」 adalah halaman 3, dan 「見てください」 adalah 'Tolong lihat'."
                ),
                QuizExercise(
                    id = "L00_U04_E3",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Susun kalimat: 'Tolong berbicara berpasangan.'",
                    japaneseText = "Tolong berbicara berpasangan.",
                    audioJapanese = "ペアではなしてください。",
                    wordBankTokens = listOf("ペアで", "話して", "ください。", "書いて", "見て"),
                    correctSequence = listOf("ペアで", "話して", "ください。"),
                    explanationId = "「ペアで話してください」 sering dipakai saat latihan percakapan berdua di kelas."
                ),
                QuizExercise(
                    id = "L00_U04_E4",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Hati-hati mirip! Apa arti 「見せてください。」?",
                    japaneseText = "見せてください。",
                    furiganaText = "みせてください。",
                    romajiText = "Misete kudasai.",
                    audioJapanese = "みせてください。",
                    options = listOf(
                        "Tolong perlihatkan.",
                        "Tolong lihat.",
                        "Tolong ucapkan.",
                        "Tolong datang ke sini."
                    ),
                    correctOption = "Tolong perlihatkan.",
                    explanationId = "「見てください (mite)」 = Tolong lihat, sedangkan 「見せてください (misete)」 = Tolong perlihatkan."
                ),
                QuizExercise(
                    id = "L00_U04_E5",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Instruksi (c): Guru menunjuk papan tulis dan berkata ini. Apa artinya?",
                    japaneseText = "見てください。",
                    furiganaText = "みてください。",
                    romajiText = "Mite kudasai.",
                    audioJapanese = "みてください。",
                    options = listOf(
                        "Tolong lihat.",
                        "Tolong perlihatkan.",
                        "Tolong baca.",
                        "Tolong tulis."
                    ),
                    correctOption = "Tolong lihat.",
                    explanationId = "Instruksi (c) 「見てください」 = Tolong lihat (misalnya ke papan tulis). Bedakan dengan (h) 「見せてください」 = Tolong perlihatkan."
                ),
                QuizExercise(
                    id = "L00_U04_E6",
                    type = ExerciseType.MATCH_PAIRS,
                    promptId = "Cocokkan instruksi guru (b, f, g, i) dengan artinya!",
                    matchPairs = listOf(
                        MatchPair("i1", "言ってください", "いってください", "Tolong ucapkan"),
                        MatchPair("i2", "読んでください", "よんでください", "Tolong baca"),
                        MatchPair("i3", "書いてください", "かいてください", "Tolong tulis"),
                        MatchPair("i4", "来てください", "きてください", "Tolong datang ke sini")
                    ),
                    explanationId = "Luar biasa! Kamu sudah menguasai ke-9 instruksi kelas Irodori (a–i) dengan sangat baik."
                )
            )
        ),

        // UNIT 0.5
        IrodoriUnit(
            id = "L00_U05",
            lessonId = "L00",
            order = 5,
            audioTrack = "X_00-05_kyoshitsu5",
            titleJp = "5. 質問があります",
            titleFurigana = "しつもんがあります",
            titleId = "Bertanya & Meminta Izin",
            canDoId = "Mengajukan pertanyaan kepada guru dan meminta izin ke toilet dengan sopan.",
            xpReward = 35,
            gemsReward = 15,
            accent = UnitAccent.TORII,
            pdfPageNumber = 2,
            studyLayout = StudyLayoutType.DIALOGUE,
            phrases = bab0Phrases.filter { it.unitId == "L00_U05" },
            exercises = listOf(
                QuizExercise(
                    id = "L00_U05_E1",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Kapan siswa mengucapkan kalimat ini?",
                    japaneseText = "先生、質問があります。",
                    furiganaText = "せんせい、しつもんがあります。",
                    romajiText = "Sensee, shitsumon ga arimasu.",
                    audioJapanese = "せんせい、しつもんがあります。",
                    options = listOf(
                        "Saat ingin mengajukan pertanyaan ke guru",
                        "Saat meminta izin keluar ke toilet",
                        "Saat kelas sudah selesai",
                        "Saat menjawab panggilan absen"
                    ),
                    correctOption = "Saat ingin mengajukan pertanyaan ke guru",
                    explanationId = "「質問 (しつもん)」 berarti pertanyaan, dan 「があります」 berarti 'ada'."
                ),
                QuizExercise(
                    id = "L00_U05_E2",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Dengarkan! Apa yang sedang diminta siswa ini?",
                    japaneseText = "すみません。トイレに行ってもいいですか？",
                    furiganaText = "すみません。トイレにいってもいいですか？",
                    romajiText = "Sumimasen. Toire ni ittemo ii desu ka?",
                    audioJapanese = "すみません。トイレにいってもいいですか？",
                    options = listOf(
                        "Meminta izin pergi ke toilet",
                        "Meminta guru mengulangi bacaan",
                        "Bertanya nomor halaman buku",
                        "Mengajak istirahat bersama"
                    ),
                    correctOption = "Meminta izin pergi ke toilet",
                    explanationId = "Awali dengan 「すみません。」 (Permisi), lalu 「トイレに行ってもいいですか？」."
                ),
                QuizExercise(
                    id = "L00_U05_E3",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Susun kalimat: 'Sensei, saya ada pertanyaan.'",
                    japaneseText = "Sensei, saya ada pertanyaan.",
                    audioJapanese = "せんせい、しつもんがあります。",
                    wordBankTokens = listOf("先生、", "質問が", "あります。", "トイレに", "いいですか？"),
                    correctSequence = listOf("先生、", "質問が", "あります。"),
                    explanationId = "Struktur natural: 「先生、」 + 「質問が」 + 「あります。」."
                ),
                QuizExercise(
                    id = "L00_U05_E4",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Susun izin sopan: 'Permisi. Bolehkah saya pergi ke toilet?'",
                    japaneseText = "Permisi. Bolehkah saya pergi ke toilet?",
                    audioJapanese = "すみません。トイレに行ってもいいですか？",
                    wordBankTokens = listOf("すみません。", "トイレに", "行っても", "いいですか？", "まだです。"),
                    correctSequence = listOf("すみません。", "トイレに", "行っても", "いいですか？"),
                    explanationId = "Pola 「〜てもいいですか？」 sangat penting untuk meminta izin dengan sopan di Jepang!"
                )
            )
        ),

        // UNIT 0.6 — BOSS REVIEW
        IrodoriUnit(
            id = "L00_BOSS",
            lessonId = "L00",
            order = 6,
            audioTrack = "00-ALL",
            titleJp = "総合テスト",
            titleFurigana = "そうごうテスト",
            titleId = "Ujian Akhir Bab 0",
            canDoId = "Menguji seluruh penguasaan Bahasa Jepang di Kelas (Absensi, Aba-aba, Instruksi, & Izin).",
            xpReward = 60,
            gemsReward = 25,
            accent = UnitAccent.KOBAN,
            isBossReview = true,
            pdfPageNumber = 2,
            studyLayout = StudyLayoutType.REVIEW_OVERVIEW,
            phrases = bab0Phrases,
            exercises = listOf(
                QuizExercise(
                    id = "L00_B_E1",
                    type = ExerciseType.LISTEN_AND_CHOOSE,
                    promptId = "Ujian Cepat 1: Dengarkan instruksi guru!",
                    japaneseText = "ペアで話してください。",
                    furiganaText = "ペアではなしてください。",
                    romajiText = "Pea de hanashite kudasai.",
                    audioJapanese = "ペアではなしてください。",
                    options = listOf(
                        "Tolong berbicara berpasangan.",
                        "Tolong lihat halaman 3.",
                        "Tolong tulis di buku.",
                        "Tolong perlihatkan."
                    ),
                    correctOption = "Tolong berbicara berpasangan.",
                    explanationId = "「ペアで話してください」 artinya berbicara berpasangan."
                ),
                QuizExercise(
                    id = "L00_B_E2",
                    type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                    promptId = "Ujian Cepat 2: Mana pasangan yang tepat untuk 'Tolong datang ke sini'?",
                    japaneseText = "Tolong datang ke sini.",
                    audioJapanese = "きてください。",
                    options = listOf(
                        "来てください。(Kite kudasai)",
                        "聞いてください。(Kiite kudasai)",
                        "書いてください。(Kaite kudasai)",
                        "言ってください。(Itte kudasai)"
                    ),
                    correctOption = "来てください。(Kite kudasai)",
                    explanationId = "Ingat perbedaan: 来て (kite = datang) vs 聞いて (kiite = dengar) vs 書いて (kaite = tulis)!"
                ),
                QuizExercise(
                    id = "L00_B_E3",
                    type = ExerciseType.WORD_BANK_BUILD,
                    promptId = "Ujian Cepat 3: Susun kalimat 'Tolong lihat halaman 3.'",
                    japaneseText = "Tolong lihat halaman 3.",
                    audioJapanese = "さんページをみてください。",
                    wordBankTokens = listOf("3ページを", "見て", "ください。", "読んで", "見せて"),
                    correctSequence = listOf("3ページを", "見て", "ください。"),
                    explanationId = "Tepat sekali! 「3ページを見てください。」."
                ),
                QuizExercise(
                    id = "L00_B_E4",
                    type = ExerciseType.MATCH_PAIRS,
                    promptId = "Ujian Cepat 4: Cocokkan semua kategori Bab 0!",
                    matchPairs = listOf(
                        MatchPair("b1", "出席をとります", "しゅっせきをとります", "Saya akan mengabsen"),
                        MatchPair("b2", "終わりましょう", "おわりましょう", "Mari kita akhiri"),
                        MatchPair("b3", "いいえ、まだです", "いいえ、まだです", "Belum"),
                        MatchPair("b4", "先生、質問があります", "せんせい、しつもんがあります", "Sensei, saya ada pertanyaan")
                    ),
                    explanationId = "Selamat! Kamu telah menaklukkan seluruh materi Irodori Bab 0: 教室の日本語!"
                )
            )
        )
    )

    private val bab0Lessons: List<IrodoriLesson> = listOf(
        IrodoriLesson(
            id = "L00",
            numberLabel = "Bab 0",
            titleJp = "教室の日本語",
            titleFurigana = "きょうしつのにほんご",
            titleId = "Bahasa Jepang di Kelas",
            subtitleId = "Absensi, aba-aba pelajaran, 9 instruksi guru, bertanya & meminta izin",
            levelTag = "Irodori 入門 (Starter)",
            status = LessonStatus.READY,
            units = bab0Units,
            levelId = IrodoriLevel.STARTER.id
        )
    )

    val lessons: List<IrodoriLesson>
        get() = synchronized(loadLock) {
            bab0Lessons + IrodoriLevel.entries.flatMap { loadedPacks[it]?.lessons.orEmpty() }
        }

    fun lessonsForLevel(level: IrodoriLevel): List<IrodoriLesson> = synchronized(loadLock) {
        val base = if (level == IrodoriLevel.STARTER) bab0Lessons else emptyList()
        base + loadedPacks[level]?.lessons.orEmpty()
    }

    private val bab0KotobaCards: List<KotobaCard> = listOf(
        KotobaCard("L00_KOT_01", "L00", "教室", "きょうしつ", "kyooshitsu", "Ruang kelas", "Tempat", "教室の日本語を勉強します。", "Belajar bahasa Jepang di kelas."),
        KotobaCard("L00_KOT_02", "L00", "日本語", "にほんご", "nihongo", "Bahasa Jepang", "Bahasa", "教室の日本語", "Bahasa Jepang di kelas"),
        KotobaCard("L00_KOT_03", "L00", "出席", "しゅっせき", "shusseki", "Kehadiran / Absensi", "Aktivitas", "出席をとります。", "Saya akan mengabsen."),
        KotobaCard("L00_KOT_03B", "L00", "はい", "はい", "hai", "Ya / Hadir / Sudah", "Respons", "マルシアさん。— はい。", "Márcia-san. — Hadir."),
        KotobaCard("L00_KOT_04", "L00", "授業", "じゅぎょう", "jugyoo", "Pelajaran / Kelas", "Jadwal", "授業を始めましょう。", "Mari kita mulai pelajaran."),
        KotobaCard("L00_KOT_05", "L00", "休み時間", "やすみじかん", "yasumi-jikan", "Waktu istirahat", "Jadwal", "休み時間です。休みましょう。", "Waktu istirahat. Mari beristirahat."),
        KotobaCard("L00_KOT_06", "L00", "始めましょう", "はじめましょう", "hajimemashoo", "Mari kita mulai", "Aba-aba", "はい、始めましょう。", "Baik, mari kita mulai."),
        KotobaCard("L00_KOT_07", "L00", "休みましょう", "やすみましょう", "yasumimashoo", "Mari kita istirahat", "Aba-aba", "少し休みましょう。", "Mari istirahat sebentar."),
        KotobaCard("L00_KOT_08", "L00", "終わりましょう", "おわりましょう", "owarimashoo", "Mari kita akhiri", "Aba-aba", "今日は終わりましょう。", "Mari kita akhiri hari ini."),
        KotobaCard("L00_KOT_09", "L00", "できましたか？", "できましたか？", "dekimashita ka?", "Apakah sudah selesai?", "Konfirmasi", "みなさん、できましたか？", "Semuanya, apakah sudah selesai?"),
        KotobaCard("L00_KOT_10", "L00", "いいえ、まだです", "いいえ、まだです", "iie, mada desu", "Tidak, belum", "Konfirmasi", "いいえ、まだです。", "Tidak, belum selesai."),
        KotobaCard("L00_KOT_11", "L00", "聞いてください", "きいてください", "kiite kudasai", "Tolong dengarkan", "Instruksi", "CDを聞いてください。", "Tolong dengarkan CD."),
        KotobaCard("L00_KOT_12", "L00", "言ってください", "いってください", "itte kudasai", "Tolong ucapkan", "Instruksi", "もう一度言ってください。", "Tolong ucapkan sekali lagi."),
        KotobaCard("L00_KOT_13", "L00", "見てください", "みてください", "mite kudasai", "Tolong lihat", "Instruksi", "3ページを見てください。", "Tolong lihat halaman 3."),
        KotobaCard("L00_KOT_13B", "L00", "ページ", "ページ", "peeji", "Halaman (buku)", "Benda", "3ページを見てください。", "Tolong lihat halaman 3."),
        KotobaCard("L00_KOT_13C", "L00", "ペア", "ペア", "pea", "Pasangan / Berdua", "Aktivitas", "ペアで話してください。", "Tolong berbicara berpasangan."),
        KotobaCard("L00_KOT_14", "L00", "ペアで話してください", "ペアではなしてください", "pea de hanashite kudasai", "Tolong bicara berpasangan", "Instruksi", "ペアで話してください。", "Tolong berbicara berpasangan."),
        KotobaCard("L00_KOT_15", "L00", "読んでください", "よんでください", "yonde kudasai", "Tolong baca", "Instruksi", "ここを読んでください。", "Tolong baca bagian ini."),
        KotobaCard("L00_KOT_16", "L00", "書いてください", "かいてください", "kaite kudasai", "Tolong tulis", "Instruksi", "ノートに書いてください。", "Tolong tulis di buku catatan."),
        KotobaCard("L00_KOT_17", "L00", "見せてください", "みせてください", "misete kudasai", "Tolong perlihatkan", "Instruksi", "ノートを見せてください。", "Tolong perlihatkan catatanmu."),
        KotobaCard("L00_KOT_18", "L00", "来てください", "きてください", "kite kudasai", "Tolong datang ke sini", "Instruksi", "前に来てください。", "Tolong datang ke depan."),
        KotobaCard("L00_KOT_19", "L00", "先生", "せんせい", "sensee", "Guru / Sensei", "Orang", "先生、質問があります。", "Sensei, saya ada pertanyaan."),
        KotobaCard("L00_KOT_20", "L00", "質問", "しつもん", "shitsumon", "Pertanyaan", "Komunikasi", "質問があります。", "Saya ada pertanyaan."),
        KotobaCard("L00_KOT_21", "L00", "トイレ", "トイレ", "toire", "Toilet", "Tempat", "トイレに行ってもいいですか？", "Bolehkah saya pergi ke toilet?")
    )

    val kotobaCards: List<KotobaCard>
        get() = synchronized(loadLock) {
            bab0KotobaCards + IrodoriLevel.entries.flatMap { loadedPacks[it]?.kotobaCards.orEmpty() }
        }

    fun kotobaForLevel(level: IrodoriLevel?): List<KotobaCard> =
        if (level == null) kotobaCards else kotobaCards.filter { it.levelId == level.id }

    private val bab0KanjiCards: List<KanjiCard> = listOf(
        KanjiCard("L00_KAN_01", "L00", "教", "Mengajar", "キョウ", "おし(える)", 11, "Tangan memegang petunjuk mengajar anak.", "教室", "きょうしつ", "Ruang kelas"),
        KanjiCard("L00_KAN_02", "L00", "室", "Ruangan", "シツ", "むろ", 9, "Atap di atas ruang tempat orang tiba.", "教室", "きょうしつ", "Ruang kelas"),
        KanjiCard("L00_KAN_03", "L00", "出", "Keluar / Hadir", "シュツ", "で(る)", 5, "Dua gunung bertumpuk melambangkan muncul keluar.", "出席", "しゅっせき", "Absensi / Kehadiran"),
        KanjiCard("L00_KAN_04", "L00", "席", "Kursi / Tempat", "セキ", "-", 10, "Tempat duduk di bawah naungan atap kelas.", "出席", "しゅっせき", "Absensi / Kehadiran"),
        KanjiCard("L00_KAN_05", "L00", "始", "Mulai", "シ", "はじ(める)", 8, "Awal mula suatu kegiatan atau pelajaran.", "始めましょう", "はじめましょう", "Mari kita mulai"),
        KanjiCard("L00_KAN_06", "L00", "休", "Istirahat", "キュウ", "やす(む)", 6, "Orang (亻) bersandar di samping pohon (木) untuk istirahat.", "休み時間", "やすみじかん", "Waktu istirahat"),
        KanjiCard("L00_KAN_07", "L00", "終", "Selesai / Akhir", "シュウ", "お(わる)", 11, "Benang (糸) bertemu musim dingin (冬) = akhir tahun/kegiatan.", "終わりましょう", "おわりましょう", "Mari kita akhiri"),
        KanjiCard("L00_KAN_08", "L00", "聞", "Mendengar", "ブン / モン", "き(く)", 14, "Telinga (耳) di dalam gerbang (門) untuk mendengarkan.", "聞いてください", "きいてください", "Tolong dengarkan"),
        KanjiCard("L00_KAN_09", "L00", "言", "Mengucapkan / Kata", "ゲン / ゴン", "い(う)", 7, "Gelombang suara keluar dari mulut (口).", "言ってください", "いってください", "Tolong ucapkan"),
        KanjiCard("L00_KAN_10", "L00", "見", "Melihat", "ケン", "み(る)", 7, "Mata besar (目) berdiri di atas dua kaki (儿).", "見てください", "みてください", "Tolong lihat"),
        KanjiCard("L00_KAN_11", "L00", "話", "Berbicara", "ワ", "はな(す)", 13, "Kata-kata (言) dan lidah (舌) = bercakap-cakap.", "話してください", "はなしてください", "Tolong berbicara"),
        KanjiCard("L00_KAN_12", "L00", "読", "Membaca", "ドク", "よ(む)", 14, "Kata-kata (言) yang dipelajari dan dibaca keras.", "読んでください", "よんでください", "Tolong baca"),
        KanjiCard("L00_KAN_13", "L00", "書", "Menulis", "ショ", "か(く)", 10, "Tangan memegang kuas menulis di atas kertas.", "書いてください", "かいてください", "Tolong tulis"),
        KanjiCard("L00_KAN_14", "L00", "来", "Datang", "ライ", "く(る)", 7, "Tunas gandum yang tumbuh dan datang membawa panen.", "来てください", "きてください", "Tolong datang"),
        KanjiCard("L00_KAN_15", "L00", "先", "Sebelumnya / Depan", "セン", "さき", 6, "Orang yang melangkah lebih dulu (membimbing).", "先生", "せんせい", "Guru / Sensei"),
        KanjiCard("L00_KAN_16", "L00", "生", "Hidup / Lahir", "セイ", "い(きる)", 5, "Tanaman tumbuh dari tanah; 先生 = yang lebih dulu lahir/belajar.", "先生", "せんせい", "Guru / Sensei"),
        KanjiCard("L00_KAN_17", "L00", "質", "Kualitas / Pertanyaan", "シツ", "-", 15, "Menimbang makna dan menanyakan kepastian.", "質問", "しつもん", "Pertanyaan"),
        KanjiCard("L00_KAN_18", "L00", "問", "Bertanya", "モン", "と(う)", 11, "Mulut (口) di gerbang (門) sedang bertanya.", "質問", "しつもん", "Pertanyaan"),
        KanjiCard("L00_KAN_19", "L00", "行", "Pergi", "コウ", "い(く)", 6, "Simpang jalan tempat orang melangkah pergi.", "行ってもいいですか", "いってもいいですか", "Bolehkah saya pergi?")
    )

    val kanjiCards: List<KanjiCard>
        get() = synchronized(loadLock) {
            bab0KanjiCards + IrodoriLevel.entries.flatMap { loadedPacks[it]?.kanjiCards.orEmpty() }
        }

    fun kanjiForLevel(level: IrodoriLevel?): List<KanjiCard> =
        if (level == null) kanjiCards else kanjiCards.filter { it.levelId == level.id }

    private val bab0KaiwaScenarios: List<KaiwaScenario> = listOf(
        KaiwaScenario(
            id = "L00_SC_01",
            lessonId = "L00",
            titleId = "Absensi & Awal Pelajaran",
            subtitleId = "Jawab panggilan absen Kitsune Sensei dan mulai kelas bersama",
            settingId = "Pagi hari di kelas Bahasa Jepang Irodori.",
            senseiRoleId = "Guru ramah yang mengabsen siswa baru lalu memulai pelajaran dan mengecek latihan.",
            targetPhrases = listOf("はい。", "いいえ、まだです。", "先生、質問があります。"),
            openingJapanese = "おはようございます！出席をとります。きょうの生徒さん、いますか？",
            openingFurigana = "おはようございます！しゅっせきをとります。きょうのせいとさん、いますか？",
            openingRomaji = "Ohayoo gozaimasu! Shusseki o torimasu. Kyoo no seito-san, imasu ka?",
            openingIndonesian = "Selamat pagi! Saya akan mengabsen. Murid hari ini, apakah hadir?",
            quickReplies = listOf(
                QuickReplyChip("はい！", "Hai!", "Hadir!"),
                QuickReplyChip("はい、できました。", "Hai, dekimashita.", "Ya, sudah selesai."),
                QuickReplyChip("いいえ、まだです。", "Iie, mada desu.", "Belum.")
            )
        ),
        KaiwaScenario(
            id = "L00_SC_02",
            lessonId = "L00",
            titleId = "Mengikuti Instruksi Kelas",
            subtitleId = "Merespons instruksi Sensei (lihat halaman 3, baca, tulis, bicara)",
            settingId = "Tengah sesi pelajaran 授業 bersama Kitsune Sensei.",
            senseiRoleId = "Guru yang memberikan instruksi kelas Irodori Bab 0 satu per satu (見てください, 読んでください, できましたか？).",
            targetPhrases = listOf("はい。", "いいえ、まだです。", "先生、質問があります。"),
            openingJapanese = "始めましょう！まず、3ページを見てください。できましたか？",
            openingFurigana = "はじめましょう！まず、さんページをみてください。できましたか？",
            openingRomaji = "Hajimemashoo! Mazu, san-peeji o mite kudasai. Dekimashita ka?",
            openingIndonesian = "Mari kita mulai! Pertama, tolong lihat halaman 3. Apakah sudah?",
            quickReplies = listOf(
                QuickReplyChip("はい！", "Hai!", "Ya, sudah!"),
                QuickReplyChip("いいえ、まだです。", "Iie, mada desu.", "Belum."),
                QuickReplyChip("先生、質問があります。", "Sensee, shitsumon ga arimasu.", "Sensei, saya ada pertanyaan.")
            )
        ),
        KaiwaScenario(
            id = "L00_SC_03",
            lessonId = "L00",
            titleId = "Bertanya & Meminta Izin",
            subtitleId = "Latih mengajukan pertanyaan dan meminta izin ke toilet dengan sopan",
            settingId = "Saat mengerjakan latihan di kelas, kamu ingin bertanya lalu izin ke toilet.",
            senseiRoleId = "Guru yang sangat suportif dan mendorong siswa berlatih 「先生、質問があります」 dan 「トイレに行ってもいいですか？」.",
            targetPhrases = listOf("先生、質問があります。", "すみません。トイレに行ってもいいですか？", "はい。"),
            openingJapanese = "今、書いてください。わからないことがあったら、言ってくださいね！",
            openingFurigana = "いま、かいてください。わからないことがあったら、いってくださいね！",
            openingRomaji = "Ima, kaite kudasai. Wakaranai koto ga attara, itte kudasai ne!",
            openingIndonesian = "Sekarang, tolong tulis ya. Kalau ada yang tidak dimengerti, beri tahu saya ya!",
            quickReplies = listOf(
                QuickReplyChip("先生、質問があります。", "Sensee, shitsumon ga arimasu.", "Sensei, saya ada pertanyaan."),
                QuickReplyChip("すみません。トイレに行ってもいいですか？", "Sumimasen. Toire ni ittemo ii desu ka?", "Permisi. Bolehkah saya ke toilet?"),
                QuickReplyChip("いいえ、まだです。", "Iie, mada desu.", "Belum.")
            )
        )
    )

    val kaiwaScenarios: List<KaiwaScenario>
        get() = synchronized(loadLock) {
            bab0KaiwaScenarios + IrodoriLevel.entries.flatMap { loadedPacks[it]?.kaiwaScenarios.orEmpty() }
        }

    fun kaiwaForLevel(level: IrodoriLevel?): List<KaiwaScenario> =
        if (level == null) kaiwaScenarios else kaiwaScenarios.filter { it.levelId == level.id }

    fun allPhrases(): List<IrodoriPhrase> = getAllUnits().flatMap { it.phrases }

    fun phrasesForLevel(level: IrodoriLevel?): List<IrodoriPhrase> =
        if (level == null) allPhrases()
        else lessonsForLevel(level).flatMap { it.units }.flatMap { it.phrases }

    fun getUnitsForLesson(lessonId: String): List<IrodoriUnit> =
        lessons.firstOrNull { it.id == lessonId }?.units ?: bab0Units

    fun getAllUnits(): List<IrodoriUnit> = lessons.flatMap { it.units }

    fun findUnit(unitId: String): IrodoriUnit? = getAllUnits().firstOrNull { it.id == unitId }
}
