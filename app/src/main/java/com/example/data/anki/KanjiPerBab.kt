package com.example.data.anki

/**
 * Deck Kanji per bab Irodori 入門 (Bab 3–12), digenerate 11 Des 2026 dari
 * daftar kanji sensei/buku kita (gen-kanji-3-10.py, gen-tugas-bab11/12.py);
 * on/kun/goresan dilengkapi dari kanji-data.json kita. Bab 1–2 dan 13–18
 * tidak punya daftar kanji per bab di data kita, jadi tidak dibuatkan deck.
 * Kanji yang muncul lagi di bab berikutnya (mis. 水・日 di Bab 9 set hari)
 * dipertahankan sesuai set PR sensei.
 */
object KanjiPerBab {

    private fun kanji(
        id: String,
        deckId: String,
        ch: String,
        meaningId: String,
        on: String,
        kun: String,
        strokes: Int,
        mnemonic: String,
        exJp: String,
        exRead: String,
        exId: String,
        tag: String
    ) = FlashcardItem(
        id = id,
        deckId = deckId,
        category = DeckCategory.KANJI,
        front = ch,
        reading = if (kun != "-") kun else on,
        romaji = "",
        meaningId = meaningId,
        onyomi = on,
        kunyomi = kun,
        strokes = strokes,
        exampleJp = exJp,
        exampleReading = exRead,
        exampleId = exId,
        noteId = mnemonic,
        tag = tag
    )

    val decks: List<FlashcardDeck> = listOf(
        FlashcardDeck("deck_kanji_bab03", "Kanji 入門 • Bab 3", "第3課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第3課 • 4", DeckAccent.SORA),
        FlashcardDeck("deck_kanji_bab04", "Kanji 入門 • Bab 4", "第4課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第4課 • 5", DeckAccent.MATCHA),
        FlashcardDeck("deck_kanji_bab05", "Kanji 入門 • Bab 5", "第5課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第5課 • 3", DeckAccent.KOBAN),
        FlashcardDeck("deck_kanji_bab06", "Kanji 入門 • Bab 6", "第6課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第6課 • 3", DeckAccent.TORII),
        FlashcardDeck("deck_kanji_bab07", "Kanji 入門 • Bab 7", "第7課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第7課 • 4", DeckAccent.FUJI),
        FlashcardDeck("deck_kanji_bab08", "Kanji 入門 • Bab 8", "第8課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第8課 • 3", DeckAccent.SAKURA),
        FlashcardDeck("deck_kanji_bab09", "Kanji 入門 • Bab 9", "第9課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第9課 • 8", DeckAccent.SORA),
        FlashcardDeck("deck_kanji_bab10", "Kanji 入門 • Bab 10", "第10課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第10課 • 7", DeckAccent.MATCHA),
        FlashcardDeck("deck_kanji_bab11", "Kanji 入門 • Bab 11", "第11課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第11課 • 6", DeckAccent.KOBAN),
        FlashcardDeck("deck_kanji_bab12", "Kanji 入門 • Bab 12", "第12課 • Kanji baru daftar sensei/buku", DeckCategory.KANJI, "第12課 • 6", DeckAccent.TORII)
    )

    val cards: List<FlashcardItem> by lazy { listOf(
        kanji("kj_b03_01", "deck_kanji_bab03", "名", "nama", "メイ / ミョウ", "な / -な", 6, "Kanji baru Bab 3 (daftar sensei/buku). dari 名前 なまえ = nama | Bacaan di bab ini: な", "", "", "", "第3課 • Kanji"),
        kanji("kj_b03_02", "deck_kanji_bab03", "前", "depan", "ゼン", "まえ / -まえ", 9, "Kanji baru Bab 3 (daftar sensei/buku). dari 名前 | Bacaan di bab ini: まえ", "", "", "", "第3課 • Kanji"),
        kanji("kj_b03_03", "deck_kanji_bab03", "国", "negara", "コク", "くに", 8, "Kanji baru Bab 3 (daftar sensei/buku). Bacaan di bab ini: くに", "", "", "", "第3課 • Kanji"),
        kanji("kj_b03_04", "deck_kanji_bab03", "私", "saya", "シ", "わたくし / わたし", 7, "Kanji baru Bab 3 (daftar sensei/buku). Bacaan di bab ini: わたし", "", "", "", "第3課 • Kanji"),
        kanji("kj_b04_01", "deck_kanji_bab04", "父", "ayah", "フ", "ちち", 4, "Kanji baru Bab 4 (daftar sensei/buku). sendiri | Bacaan di bab ini: ちち", "", "", "", "第4課 • Kanji"),
        kanji("kj_b04_02", "deck_kanji_bab04", "母", "ibu", "ボ", "はは / も", 5, "Kanji baru Bab 4 (daftar sensei/buku). sendiri | Bacaan di bab ini: はは", "", "", "", "第4課 • Kanji"),
        kanji("kj_b04_03", "deck_kanji_bab04", "子", "anak", "シ / ス / ツ", "こ / -こ / ね", 3, "Kanji baru Bab 4 (daftar sensei/buku). 子ども こども | Bacaan di bab ini: こ", "", "", "", "第4課 • Kanji"),
        kanji("kj_b04_04", "deck_kanji_bab04", "日", "hari", "ニチ / ジツ", "ひ / -び / -か", 4, "Kanji baru Bab 4 (daftar sensei/buku). dari 日本 | Bacaan di bab ini: にち / ひ", "", "", "", "第4課 • Kanji"),
        kanji("kj_b04_05", "deck_kanji_bab04", "本", "asal/buku", "ホン", "もと", 5, "Kanji baru Bab 4 (daftar sensei/buku). 日本 にほん = Jepang | Bacaan di bab ini: ほん", "", "", "", "第4課 • Kanji"),
        kanji("kj_b05_01", "deck_kanji_bab05", "水", "air", "スイ", "みず / みず-", 4, "Kanji baru Bab 5 (daftar sensei/buku). Bacaan di bab ini: みず", "", "", "", "第5課 • Kanji"),
        kanji("kj_b05_02", "deck_kanji_bab05", "食", "makan", "ショク / ジキ", "く.う / く.らう / た.べる / は.む", 9, "Kanji baru Bab 5 (daftar sensei/buku). Bacaan di bab ini: た(べます)", "", "", "", "第5課 • Kanji"),
        kanji("kj_b05_03", "deck_kanji_bab05", "飲", "minum", "イン / オン", "の.む / -の.み", 12, "Kanji baru Bab 5 (daftar sensei/buku). Bacaan di bab ini: の(みます)", "", "", "", "第5課 • Kanji"),
        kanji("kj_b06_01", "deck_kanji_bab06", "魚", "ikan", "ギョ", "うお / さかな / -ざかな", 11, "Kanji baru Bab 6 (daftar sensei/buku). Bacaan di bab ini: さかな", "", "", "", "第6課 • Kanji"),
        kanji("kj_b06_02", "deck_kanji_bab06", "肉", "daging", "ニク", "しし", 6, "Kanji baru Bab 6 (daftar sensei/buku). Bacaan di bab ini: にく", "", "", "", "第6課 • Kanji"),
        kanji("kj_b06_03", "deck_kanji_bab06", "好", "suka", "コウ", "この.む / す.く / よ.い / い.い", 6, "Kanji baru Bab 6 (daftar sensei/buku). Bacaan di bab ini: す(き)", "", "", "", "第6課 • Kanji"),
        kanji("kj_b07_01", "deck_kanji_bab07", "家", "rumah", "カ / ケ", "いえ / や / うち", 10, "Kanji baru Bab 7 (daftar sensei/buku). Bacaan di bab ini: いえ", "", "", "", "第7課 • Kanji"),
        kanji("kj_b07_02", "deck_kanji_bab07", "新", "baru", "シン", "あたら.しい / あら.た / あら- / にい-", 13, "Kanji baru Bab 7 (daftar sensei/buku). Bacaan di bab ini: あたら(しい)", "", "", "", "第7課 • Kanji"),
        kanji("kj_b07_03", "deck_kanji_bab07", "広", "luas", "コウ", "ひろ.い / ひろ.まる / ひろ.める / ひろ.がる / ひろ.げる", 5, "Kanji baru Bab 7 (daftar sensei/buku). Bacaan di bab ini: ひろ(い)", "", "", "", "第7課 • Kanji"),
        kanji("kj_b07_04", "deck_kanji_bab07", "古", "tua, lama", "コ", "ふる.い / ふる- / -ふる.す", 5, "Kanji baru Bab 7 (daftar sensei/buku). Bacaan di bab ini: ふる(い)", "", "", "", "第7課 • Kanji"),
        kanji("kj_b08_01", "deck_kanji_bab08", "上", "atas", "ジョウ / ショウ / シャン", "うえ / -うえ / うわ- / かみ / あ.げる / -あ.げる / あ.がる / -あ.がる / あ.がり / -あ.がり / のぼ.る / のぼ.り / のぼ.せる / のぼ.す / たてまつ.る", 3, "Kanji baru Bab 8 (daftar sensei/buku). Bacaan di bab ini: うえ", "", "", "", "第8課 • Kanji"),
        kanji("kj_b08_02", "deck_kanji_bab08", "下", "bawah", "カ / ゲ", "した / しも / もと / さ.げる / さ.がる / くだ.る / くだ.り / くだ.す / -くだ.す / くだ.さる / お.ろす / お.りる", 3, "Kanji baru Bab 8 (daftar sensei/buku). Bacaan di bab ini: した", "", "", "", "第8課 • Kanji"),
        kanji("kj_b08_03", "deck_kanji_bab08", "中", "dalam, tengah", "チュウ", "なか / うち / あた.る", 4, "Kanji baru Bab 8 (daftar sensei/buku). Bacaan di bab ini: なか", "", "", "", "第8課 • Kanji"),
        kanji("kj_b09_01", "deck_kanji_bab09", "月", "bulan", "ゲツ / ガツ", "つき", 4, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: つき / がつ", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_02", "deck_kanji_bab09", "火", "api", "カ", "ひ / -び / ほ-", 4, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: ひ / か", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_03", "deck_kanji_bab09", "水", "air", "スイ", "みず / みず-", 4, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: みず / すい", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_04", "deck_kanji_bab09", "木", "pohon", "ボク / モク", "き / こ-", 4, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: き / もく", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_05", "deck_kanji_bab09", "金", "uang", "キン / コン / ゴン", "かね / かな- / -がね", 8, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: かね / きん", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_06", "deck_kanji_bab09", "土", "tanah", "ド / ト", "つち", 3, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: つち / ど", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_07", "deck_kanji_bab09", "日", "hari", "ニチ / ジツ", "ひ / -び / -か", 4, "Kanji baru Bab 9 (daftar sensei/buku). Bacaan di bab ini: ひ / にち", "", "", "", "第9課 • Kanji"),
        kanji("kj_b09_08", "deck_kanji_bab09", "曜", "nama hari", "ヨウ", "-", 18, "Kanji baru Bab 9 (daftar sensei/buku). nama hari | Bacaan di bab ini: よう", "", "", "", "第9課 • Kanji"),
        kanji("kj_b10_01", "deck_kanji_bab10", "朝", "pagi", "チョウ", "あさ", 12, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: あさ", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_02", "deck_kanji_bab10", "昼", "siang", "チュウ", "ひる", 9, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: ひる", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_03", "deck_kanji_bab10", "夜", "malam", "ヤ", "よ / よる", 8, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: よる", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_04", "deck_kanji_bab10", "時", "jam", "ジ", "とき / -どき", 10, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: じ", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_05", "deck_kanji_bab10", "分", "menit", "ブン / フン / ブ", "わ.ける / わ.け / わ.かれる / わ.かる / わ.かつ", 4, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: ふん / ぷん", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_06", "deck_kanji_bab10", "半", "setengah", "ハン", "なか.ば", 5, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: はん", "", "", "", "第10課 • Kanji"),
        kanji("kj_b10_07", "deck_kanji_bab10", "枚", "lembar", "マイ / バイ", "-", 8, "Kanji baru Bab 10 (daftar sensei/buku). Bacaan di bab ini: まい", "", "", "", "第10課 • Kanji"),
        kanji("kj_b11_01", "deck_kanji_bab11", "読", "Membaca", "ドク / トク / トウ", "よ.む / -よ.み", 14, "Kanji baru Bab 11 (daftar sensei/buku).", "読みます", "よみます", "Membaca", "第11課 • Kanji"),
        kanji("kj_b11_02", "deck_kanji_bab11", "聞", "Mendengar, bertanya", "ブン / モン", "き.く / き.こえる", 14, "Kanji baru Bab 11 (daftar sensei/buku).", "聞きます", "ききます", "Mendengar, bertanya", "第11課 • Kanji"),
        kanji("kj_b11_03", "deck_kanji_bab11", "見", "Melihat", "ケン", "み.る / み.える / み.せる", 7, "Kanji baru Bab 11 (daftar sensei/buku).", "見ます", "みます", "Melihat", "第11課 • Kanji"),
        kanji("kj_b11_04", "deck_kanji_bab11", "本", "Buku", "ホン", "もと", 5, "Kanji baru Bab 11 (daftar sensei/buku).", "本", "ほん", "Buku", "第11課 • Kanji"),
        kanji("kj_b11_05", "deck_kanji_bab11", "友", "Teman", "ユウ", "とも", 4, "Kanji baru Bab 11 (daftar sensei/buku).", "友だち", "ともだち", "Teman", "第11課 • Kanji"),
        kanji("kj_b11_06", "deck_kanji_bab11", "何", "Apa", "カ", "なに / なん / なに- / なん-", 7, "Kanji baru Bab 11 (daftar sensei/buku).", "何", "なに", "Apa", "第11課 • Kanji"),
        kanji("kj_b12_01", "deck_kanji_bab12", "年", "Tahun", "ネン", "とし", 6, "Kanji baru Bab 12 (daftar sensei/buku).", "〜年", "ねん", "Tahun", "第12課 • Kanji"),
        kanji("kj_b12_02", "deck_kanji_bab12", "月", "Bulan", "ゲツ / ガツ", "つき", 4, "Kanji baru Bab 12 (daftar sensei/buku).", "〜月", "がつ", "Bulan", "第12課 • Kanji"),
        kanji("kj_b12_03", "deck_kanji_bab12", "日", "Tanggal, hari", "ニチ / ジツ", "ひ / -び / -か", 4, "Kanji baru Bab 12 (daftar sensei/buku).", "〜日", "にち", "Tanggal, hari", "第12課 • Kanji"),
        kanji("kj_b12_04", "deck_kanji_bab12", "今", "Hari ini", "コン / キン", "いま", 4, "Kanji baru Bab 12 (daftar sensei/buku).", "今日", "きょう", "Hari ini", "第12課 • Kanji"),
        kanji("kj_b12_05", "deck_kanji_bab12", "週", "Minggu ini", "シュウ", "-", 11, "Kanji baru Bab 12 (daftar sensei/buku).", "今週", "こんしゅう", "Minggu ini", "第12課 • Kanji"),
        kanji("kj_b12_06", "deck_kanji_bab12", "度", "Lain kali", "ド / ト / タク", "たび / -た.い", 9, "Kanji baru Bab 12 (daftar sensei/buku).", "今度", "こんど", "Lain kali", "第12課 • Kanji")
    ) }
}
