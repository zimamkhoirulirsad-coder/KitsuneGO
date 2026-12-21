package com.example.data.tryout

import androidx.compose.runtime.Immutable

enum class TryoutExamType(
    val code: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val durationMinutes: Int,
    val passThresholdPercent: Int
) {
    JLPT_N5(
        code = "JLPT_N5",
        title = "Tryout JLPT N5",
        subtitle = "Simulasi ujian resmi N5: Kanji & Kosakata, Tata Bahasa (Bunpou), dan Listening.",
        badge = "JLPT N5",
        durationMinutes = 10,
        passThresholdPercent = 65
    ),
    JLPT_N4(
        code = "JLPT_N4",
        title = "Tryout JLPT N4",
        subtitle = "Simulasi format resmi — soal latihan N4: Kanji & Kosakata dan Tata Bahasa (tanpa Listening).",
        badge = "JLPT N4",
        durationMinutes = 10,
        passThresholdPercent = 65
    ),
    JLPT_N3(
        code = "JLPT_N3",
        title = "Tryout JLPT N3",
        subtitle = "Simulasi format resmi — soal latihan N3: Kanji & Kosakata dan Tata Bahasa (tanpa Listening).",
        badge = "JLPT N3",
        durationMinutes = 10,
        passThresholdPercent = 65
    ),
    JFT_BASIC(
        code = "JFT_BASIC",
        title = "Tryout JFT-Basic A2",
        subtitle = "Simulasi format resmi — soal latihan JFT-Basic A1–A2: kosakata, percakapan, dan listening (skrip audio).",
        badge = "JFT-Basic A2",
        durationMinutes = 10,
        passThresholdPercent = 70
    )
}

enum class TryoutSection(val labelId: String) {
    VOCAB("Kanji & Kosakata"),
    GRAMMAR("Tata Bahasa"),
    LISTENING("Listening")
}

@Immutable
data class TryoutQuestion(
    val id: String,
    val section: TryoutSection,
    val instruction: String,
    val promptJp: String,
    val audioScriptJp: String = "",
    val options: List<String>,
    val correctIndex: Int,
    val explanationId: String
)

object TryoutExamBank {

    fun buildExamQuestions(examType: TryoutExamType): List<TryoutQuestion> {
        val bank = when (examType) {
            TryoutExamType.JLPT_N5 -> jlptN5Questions
            TryoutExamType.JLPT_N4 -> jlptN4Questions
            TryoutExamType.JLPT_N3 -> jlptN3Questions
            TryoutExamType.JFT_BASIC -> jftBasicQuestions
        }
        val vocab = bank.filter { it.section == TryoutSection.VOCAB }.shuffled().take(5)
        val grammar = bank.filter { it.section == TryoutSection.GRAMMAR }.shuffled().take(5)
        val listening = bank.filter { it.section == TryoutSection.LISTENING }.shuffled().take(5)
        return vocab + grammar + listening
    }

    private val jlptN5QuestionsBase: List<TryoutQuestion> = listOf(
        // --- VOCAB & KANJI (7 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "n5_v1",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca Hiragana yang tepat untuk kata bergaris bawah:",
            promptJp = "毎日【学校】へ行きます。",
            options = listOf("がっこう", "がくこう", "かっこう", "がこ"),
            correctIndex = 0,
            explanationId = "学校 dibaca がっこう (gakkou), artinya sekolah."
        ),
        TryoutQuestion(
            id = "n5_v2",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca Hiragana yang tepat:",
            promptJp = "あしたは【天気】がいいです。",
            options = listOf("でんき", "てんき", "げんき", "てんぎ"),
            correctIndex = 1,
            explanationId = "天気 dibaca てんき (tenki = cuaca). でんき adalah listrik (電気)."
        ),
        TryoutQuestion(
            id = "n5_v3",
            section = TryoutSection.VOCAB,
            instruction = "Pilih arti bahasa Indonesia yang tepat untuk kata dalam kurung:",
            promptJp = "このカメラはとても【たかい】です。",
            options = listOf("Murah", "Baru", "Mahal / Tinggi", "Berat"),
            correctIndex = 2,
            explanationId = "高い (たかい / takai) berarti mahal atau tinggi."
        ),
        TryoutQuestion(
            id = "n5_v4",
            section = TryoutSection.VOCAB,
            instruction = "Pilih Kanji yang tepat untuk kata dalam kurung:",
            promptJp = "いっしょに【ひるごはん】をたべましょう。",
            options = listOf("朝ごはん", "昼ごはん", "晩ごはん", "夜ごはん"),
            correctIndex = 1,
            explanationId = "昼ごはん (ひるごはん) artinya makan siang. 朝 = pagi, 晩/夜 = malam."
        ),
        TryoutQuestion(
            id = "n5_v5",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca Hiragana yang tepat:",
            promptJp = "駅の【北】に大きい公園があります。",
            options = listOf("みなみ", "ひがし", "にし", "きた"),
            correctIndex = 3,
            explanationId = "北 dibaca きた (kita = utara). 南=selatan, 東=timur, 西=barat."
        ),
        TryoutQuestion(
            id = "n5_v6",
            section = TryoutSection.VOCAB,
            instruction = "Pilih kata yang paling tepat melengkapi kalimat:",
            promptJp = "あついですから、まどを（　　）ください。",
            options = listOf("あけて", "しめて", "けして", "つけて"),
            correctIndex = 0,
            explanationId = "Karena panas (あつい), maka buka jendela = まどをあけてください."
        ),
        TryoutQuestion(
            id = "n5_v7",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca Hiragana yang tepat untuk kata waktu berikut:",
            promptJp = "【八月十日】に日本へ行きます。",
            options = listOf("はちがつじゅうか", "はちがつとおか", "やがつとおか", "はちがつとっか"),
            correctIndex = 1,
            explanationId = "八月 = はちがつ (Agustus), 十日 = とおか (tanggal 10)."
        ),

        // --- GRAMMAR / BUNPOU (7 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "n5_g1",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih partikel yang tepat untuk melengkapi kalimat:",
            promptJp = "わたしは バス（　　）かいしゃへ 行きます。",
            options = listOf("を", "に", "で", "が"),
            correctIndex = 2,
            explanationId = "Partikel で digunakan untuk menyatakan alat transportasi (naik bus = バスで)."
        ),
        TryoutQuestion(
            id = "n5_g2",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih partikel yang tepat untuk melengkapi kalimat:",
            promptJp = "へやの中（　　）ねこが います。",
            options = listOf("に", "を", "へ", "と"),
            correctIndex = 0,
            explanationId = "Dengan kata kerja keberadaan います/あります, lokasi ditandai partikel に."
        ),
        TryoutQuestion(
            id = "n5_g3",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih bentuk kata kerja yang paling tepat:",
            promptJp = "ここで しゃしんを（　　）も いいですか。",
            options = listOf("とる", "とって", "とった", "とらない"),
            correctIndex = 1,
            explanationId = "Pola izin menggunakan bentuk-て + もいいですか (撮ってもいいですか = bolehkah memotret?)."
        ),
        TryoutQuestion(
            id = "n5_g4",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih kata sifat bentuk lampau yang benar:",
            promptJp = "きのうの テストは あまり（　　）。",
            options = listOf("むずかしかったです", "むずかしくないです", "むずかしくなかったです", "むずかしいでした"),
            correctIndex = 2,
            explanationId = "あまり diikuti bentuk negatif; karena きのう (kemarin), kata sifat-い menjadi 〜くなかったです."
        ),
        TryoutQuestion(
            id = "n5_g5",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih partikel perbandingan yang tepat:",
            promptJp = "ひこうきは しんかんせん（　　）はやいです。",
            options = listOf("から", "まで", "ほど", "より"),
            correctIndex = 3,
            explanationId = "Pola perbandingan 'A lebih ... daripada B' adalah Aは Bより [kata sifat]."
        ),
        TryoutQuestion(
            id = "n5_g6",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih bentuk kata kerja yang tepat untuk ajakan sopan:",
            promptJp = "つかれましたね。すこし やすみ（　　）。",
            options = listOf("ましょう", "ました", "ません", "ています"),
            correctIndex = 0,
            explanationId = "〜ましょう digunakan untuk mengajak: 'Ayo istirahat sebentar!'"
        ),
        TryoutQuestion(
            id = "n5_g7",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih kata yang tepat untuk melengkapi kalimat:",
            promptJp = "あめが ふっています（　　）、かさを もっていきます。",
            options = listOf("が", "から", "でも", "そして"),
            correctIndex = 1,
            explanationId = "から menyatakan sebab-akibat ('Karena sedang hujan, saya membawa payung')."
        ),

        // --- LISTENING (6 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "n5_l1",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Jam berapa rapat dimulai?",
            promptJp = "かいぎは なんじから ですか。",
            audioScriptJp = "すみません、きょうの かいぎは なんじから ですか。えっと、じゅうじはん から です。よろしく おねがいします。",
            options = listOf("09:30", "10:00", "10:30", "11:30"),
            correctIndex = 2,
            explanationId = "Pembicara mengatakan じゅうじはん (10:30) から です."
        ),
        TryoutQuestion(
            id = "n5_l2",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Apa yang dibeli di toko?",
            promptJp = "みせで なにを かいましたか。",
            audioScriptJp = "きのう スーパーで りんごと ぎゅうにゅうを かいました。パンは かいませんでした。",
            options = listOf("Apel dan susu", "Roti dan susu", "Apel dan roti", "Hanya roti"),
            correctIndex = 0,
            explanationId = "りんご (apel) と ぎゅうにゅう (susu) を かいました. パンは かいませんでした (tidak beli roti)."
        ),
        TryoutQuestion(
            id = "n5_l3",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Bagaimana cara pergi ke stasiun?",
            promptJp = "えきまで どうやって 行きますか。",
            audioScriptJp = "えきまで バスで 行きますか。いいえ、ちかいですから、あるいて 行きます。じゅっぷん ぐらい です。",
            options = listOf("Naik bus", "Naik sepeda", "Naik taksi", "Jalan kaki"),
            correctIndex = 3,
            explanationId = "あるいて 行きます artinya pergi dengan berjalan kaki (sekitar 10 menit)."
        ),
        TryoutQuestion(
            id = "n5_l4",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Di mana letak perpustakaan?",
            promptJp = "としょかんは どこに ありますか。",
            audioScriptJp = "すみません、としょかんは どこですか。まっすぐ 行って、ぎんこうの となりに ありますよ。",
            options = listOf("Di sebelah bank", "Di depan stasiun", "Di belakang sekolah", "Di dalam supermarket"),
            correctIndex = 0,
            explanationId = "ぎんこうの となり artinya di sebelah bank."
        ),
        TryoutQuestion(
            id = "n5_l5",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Hari apa toko ini tutup?",
            promptJp = "みせの やすみは なんようび ですか。",
            audioScriptJp = "この レストランは まいにち あいていますか。いいえ、すいようびが やすみ です。",
            options = listOf("Senin", "Rabu", "Jumat", "Minggu"),
            correctIndex = 1,
            explanationId = "すいようび (Suiyoubi) adalah hari Rabu."
        ),
        TryoutQuestion(
            id = "n5_l6",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan audio lalu jawab: Berapa harga totalnya?",
            promptJp = "ぜんぶで いくら ですか。",
            audioScriptJp = "この おにぎりは ひゃくごじゅうえん です。おちゃは ひゃくえん です。ぜんぶで にひゃくごじゅうえん です。",
            options = listOf("150 yen", "200 yen", "250 yen", "350 yen"),
            correctIndex = 2,
            explanationId = "にひゃくごじゅうえん = 250 yen (onigiri 150 + ocha 100)."
        )
    )

    private val jlptN5Questions: List<TryoutQuestion> =
        jlptN5QuestionsBase + JlptN5QuestionBank.questions

    private val jlptN4Questions: List<TryoutQuestion> = JlptN4QuestionBank.questions

    private val jlptN3Questions: List<TryoutQuestion> = JlptN3QuestionBank.questions

    private val jftBasicQuestionsBase: List<TryoutQuestion> = listOf(
        // --- VOCAB & WORKPLACE KANJI (7 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "jft_v1",
            section = TryoutSection.VOCAB,
            instruction = "Pilih arti yang tepat untuk istilah kerja Irodori berikut:",
            promptJp = "しごとの まえに【確認】して ください。",
            options = listOf("Mengonfirmasi / memeriksa", "Beristirahat", "Membersihkan", "Melaporkan"),
            correctIndex = 0,
            explanationId = "確認 (かくにん / kakunin) berarti memastikan / mengecek ulang — wajib hafal di dunia kerja Jepang."
        ),
        TryoutQuestion(
            id = "jft_v2",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca yang tepat untuk papan peringatan di tempat kerja:",
            promptJp = "【立入禁止】",
            options = listOf("たちいりきんし", "りつにゅうきんし", "たていりきし", "たちいりちゅうい"),
            correctIndex = 0,
            explanationId = "立入禁止 dibaca たちいりきんし (Dilarang masuk)."
        ),
        TryoutQuestion(
            id = "jft_v3",
            section = TryoutSection.VOCAB,
            instruction = "Pilih arti yang paling tepat dalam situasi kerja:",
            promptJp = "すみません、きょうは【残業】が ありますか。",
            options = listOf("Cuti sakit", "Lembur", "Gaji bulanan", "Rapat pagi"),
            correctIndex = 1,
            explanationId = "残業 (ざんぎょう / zangyou) artinya kerja lembur."
        ),
        TryoutQuestion(
            id = "jft_v4",
            section = TryoutSection.VOCAB,
            instruction = "Pilih ungkapan paling sopan saat selesai shift kerja:",
            promptJp = "Pulang lebih dulu dari rekan kerja di kantor/pabrik:",
            options = listOf("いただきます", "おさきに しつれいします", "おかえりなさい", "はじめまして"),
            correctIndex = 1,
            explanationId = "お先に失礼します (Osaki ni shitsurei shimasu) adalah salam standar saat pulang duluan."
        ),
        TryoutQuestion(
            id = "jft_v5",
            section = TryoutSection.VOCAB,
            instruction = "Pilih arti yang tepat untuk kata berikut:",
            promptJp = "あぶないですから、【ヘルメット】を かぶって ください。",
            options = listOf("Sarung tangan", "Sepatu bot", "Helm keselamatan", "Masker medis"),
            correctIndex = 2,
            explanationId = "ヘルメット (herumetto) = helm keselamatan; かぶる digunakan untuk benda di kepala."
        ),
        TryoutQuestion(
            id = "jft_v6",
            section = TryoutSection.VOCAB,
            instruction = "Pilih cara baca Hiragana yang tepat:",
            promptJp = "【燃えるゴミ】は 月曜日と 木曜日です。",
            options = listOf("もえるゴミ", "わけるゴミ", "すてるゴミ", "たべるゴミ"),
            correctIndex = 0,
            explanationId = "燃えるゴミ (もえるゴミ) artinya sampah yang dapat dibakar."
        ),
        TryoutQuestion(
            id = "jft_v7",
            section = TryoutSection.VOCAB,
            instruction = "Pilih kata yang paling sesuai untuk situasi kasir/konbini:",
            promptJp = "おべんとうを（　　）ましょうか。",
            options = listOf("あたため", "つめたく", "はらい", "すわり"),
            correctIndex = 0,
            explanationId = "おべんとうをあたためましょうか = 'Apakah bentonya mau dihangatkan?'"
        ),

        // --- GRAMMAR & CONVERSATION (7 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "jft_g1",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih pola tata bahasa yang tepat untuk aturan keselamatan:",
            promptJp = "この きかいに さわって（　　）。",
            options = listOf("もいいです", "はいけません", "ください", "みました"),
            correctIndex = 1,
            explanationId = "〜てはいけません berarti larangan keras ('Dilarang menyentuh mesin ini')."
        ),
        TryoutQuestion(
            id = "jft_g2",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih bentuk yang tepat untuk menyatakan pengalaman:",
            promptJp = "わたしは すしを つくった（　　）が あります。",
            options = listOf("もの", "とき", "こと", "ところ"),
            correctIndex = 2,
            explanationId = "Pola pengalaman 'pernah ...' menggunakan Bentuk-た + ことがあります."
        ),
        TryoutQuestion(
            id = "jft_g3",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih jawaban paling alami saat menerima pujian/bantuan:",
            promptJp = "A: にほんごが じょうずですね。\nB: （　　）",
            options = listOf("いいえ、まだまだです。", "はい、じょうずです。", "ごちそうさまでした。", "いってきます。"),
            correctIndex = 0,
            explanationId = "いいえ、まだまだです ('Tidak, saya masih harus banyak belajar') adalah respons rendah hati standar di Jepang."
        ),
        TryoutQuestion(
            id = "jft_g4",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih bentuk saran yang paling tepat:",
            promptJp = "かぜの ときは、はやく ねた（　　）いいですよ。",
            options = listOf("ほうが", "まえに", "あとで", "ために"),
            correctIndex = 0,
            explanationId = "Bentuk-た + ほうがいいですよ digunakan untuk memberi saran ('Sebaiknya tidur lebih awal')."
        ),
        TryoutQuestion(
            id = "jft_g5",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih bentuk kata kerja yang tepat untuk kewajiban:",
            promptJp = "あしたは テストですから、べんきょう（　　）。",
            options = listOf("しなくてもいいです", "しなければなりません", "したことがあります", "したいです"),
            correctIndex = 1,
            explanationId = "〜なければなりません berarti 'harus ...' (harus belajar karena besok ujian)."
        ),
        TryoutQuestion(
            id = "jft_g6",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih kata penghubung urutan kegiatan yang tepat:",
            promptJp = "しごとが おわった（　　）、みんなで ごはんを たべました。",
            options = listOf("まえに", "ながら", "あとで", "あいだに"),
            correctIndex = 2,
            explanationId = "Bentuk-た + あとで berarti 'setelah selesai bekerja'."
        ),
        TryoutQuestion(
            id = "jft_g7",
            section = TryoutSection.GRAMMAR,
            instruction = "Pilih ungkapan minta izin menelepon atasan saat terlambat:",
            promptJp = "でんしゃが おくれました。じゅっぷん ぐらい（　　）かもしれません。",
            options = listOf("おくれる", "おくれて", "おくれます", "おくれない"),
            correctIndex = 0,
            explanationId = "〜かもしれません (mungkin ...) didahului bentuk biasa (kamus): おくれるかもしれません."
        ),

        // --- LISTENING WORKPLACE & DAILY LIFE (6 soal, diambil 5 acak) ---
        TryoutQuestion(
            id = "jft_l1",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan pesan atasan lalu jawab: Apa yang harus dilakukan pertama kali?",
            promptJp = "さいしょに なにを しますか。",
            audioScriptJp = "おはよう。きょうは まず そうこを そうじして ください。そのあとで、にもつを はこびましょう。",
            options = listOf("Membersihkan gudang", "Mengangkat barang", "Membuat laporan", "Istirahat siang"),
            correctIndex = 0,
            explanationId = "まず そうこを そうじして ください = 'Pertama-tama, tolong bersihkan gudang.'"
        ),
        TryoutQuestion(
            id = "jft_l2",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan percakapan lalu jawab: Kenapa Andi tidak masuk kerja hari ini?",
            promptJp = "アンディさんは どうして やすみますか。",
            audioScriptJp = "もしもし、アンディです。きのうの よるから ねつが あります。きょうは びょういんへ 行きますから、しごとを やすんでも いいですか。",
            options = listOf("Kereta terlambat", "Demam dan pergi ke rumah sakit", "Urusan keluarga", "Libur nasional"),
            correctIndex = 1,
            explanationId = "ねつが あります (demam) dan びょういんへ 行きます (pergi ke rumah sakit)."
        ),
        TryoutQuestion(
            id = "jft_l3",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan pengumuman lalu jawab: Di mana tempat berkumpulnya?",
            promptJp = "どこに あつまりますか。",
            audioScriptJp = "みなさん、ごご にじに いっかいの ろびーに あつまって ください。おくれないように おねがいします。",
            options = listOf("Lantai 2 ruang rapat", "Kantin karyawan", "Lobi lantai 1", "Gerbang depan"),
            correctIndex = 2,
            explanationId = "いっかいの ロビーに あつまって ください = berkumpul di lobi lantai 1."
        ),
        TryoutQuestion(
            id = "jft_l4",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan dialog di konbini lalu jawab: Apa permintaan pembeli?",
            promptJp = "おきゃくさんは なにを おねがいしましたか。",
            audioScriptJp = "てんいん：ふくろは いりますか。きゃく：いいえ、だいじょうぶです。おべんとうだけ あたためて ください。",
            options = listOf("Minta kantong plastik", "Minta sumpit tambahan", "Hanya hangatkan bento tanpa kantong", "Membatalkan pembelian"),
            correctIndex = 2,
            explanationId = "Pembeli menolak kantong (いいえ、だいじょうぶです) dan meminta bento dihangatkan (あたためて ください)."
        ),
        TryoutQuestion(
            id = "jft_l5",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan info shift lalu jawab: Kapan jadwal istirahat siang?",
            promptJp = "ひるやすみは なんじから ですか。",
            audioScriptJp = "きょうの シフトです。しごとは くじから です。ひるやすみは じゅうにじから いちじまで です。",
            options = listOf("11:00 - 12:00", "12:00 - 13:00", "12:30 - 13:30", "13:00 - 14:00"),
            correctIndex = 1,
            explanationId = "ひるやすみは じゅうにじから いちじまで (istirahat siang pukul 12:00 sampai 13:00)."
        ),
        TryoutQuestion(
            id = "jft_l6",
            section = TryoutSection.LISTENING,
            instruction = "Dengarkan percakapan lalu jawab: Bagaimana cara membayar di mesin ini?",
            promptJp = "なにで はらえますか。",
            audioScriptJp = "すみません、この きかいは クレジットカードが つかえますか。すみません、げんきん だけ です。",
            options = listOf("Hanya tunai (uang cash)", "Kartu kredit saja", "Kartu IC Suica saja", "Transfer bank"),
            correctIndex = 0,
            explanationId = "げんきん だけ です artinya hanya bisa menggunakan uang tunai (cash)."
        )
    )

    // 100 soal latihan orisinal JFT-Basic (A1+A2, moji-goi + kaiwa-hyougen)
    // ditambahkan ke bank lama (yang memuat soal listening berskrip audio).
    private val jftBasicQuestions: List<TryoutQuestion> =
        jftBasicQuestionsBase + JftQuestionBank.latihanOrisinal

    /**
     * 9 contoh soal RESMI Japan Foundation (hak cipta Japan Foundation).
     * Tampilkan terpisah sebagai "Contoh soal resmi Japan Foundation";
     * sengaja TIDAK masuk bank simulasi berskor di atas.
     */
    val jftContohResmi: List<TryoutQuestion> = JftQuestionBank.contohResmi
}
