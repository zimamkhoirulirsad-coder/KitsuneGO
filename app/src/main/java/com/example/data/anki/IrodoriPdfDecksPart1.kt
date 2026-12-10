package com.example.data.anki

/**
 * Complete Irodori Starter (いろどり入門) Kotoba & Kanji flashcards from the user's 24-page PDF
 * (第1課 – 第18課). Part 1 contains deck definitions, kana-to-romaji helper, and Bab 1–6 (206 cards).
 */
object IrodoriPdfDecks {

    val decks: List<FlashcardDeck> = listOf(
        FlashcardDeck("deck_irodori_01", "Irodori 入門 • Bab 1", "第1課 • Salam, sapaan & ungkapan awal", DeckCategory.IRODORI, "第1課 • 37", DeckAccent.TORII),
        FlashcardDeck("deck_irodori_02", "Irodori 入門 • Bab 2", "第2課 • Bertanya ulang, kelas & bahasa serapan", DeckCategory.IRODORI, "第2課 • 25", DeckAccent.FUJI),
        FlashcardDeck("deck_irodori_03", "Irodori 入門 • Bab 3", "第3課 • Perkenalan diri, formulir & identitas", DeckCategory.IRODORI, "第3課 • 35", DeckAccent.SAKURA),
        FlashcardDeck("deck_irodori_04", "Irodori 入門 • Bab 4", "第4課 • Keluarga, tempat kerja & usia", DeckCategory.IRODORI, "第4課 • 46", DeckAccent.SORA),
        FlashcardDeck("deck_irodori_05", "Irodori 入門 • Bab 5", "第5課 • Makanan khas Jepang & kesukaan", DeckCategory.IRODORI, "第5課 • 33", DeckAccent.MATCHA),
        FlashcardDeck("deck_irodori_06", "Irodori 入門 • Bab 6", "第6課 • Memesan makanan di kedai & restoran", DeckCategory.IRODORI, "第6課 • 30", DeckAccent.FUJI),
        FlashcardDeck("deck_irodori_07", "Irodori 入門 • Bab 7", "第7課 • Rumah, ruangan & peralatan elektronik", DeckCategory.IRODORI, "第7課 • 62", DeckAccent.MATCHA),
        FlashcardDeck("deck_irodori_08", "Irodori 入門 • Bab 8", "第8課 • Kantor, fasilitas kerja & posisi benda", DeckCategory.IRODORI, "第8課 • 38", DeckAccent.FUJI),
        FlashcardDeck("deck_irodori_09", "Irodori 入門 • Bab 9", "第9課 • Jam, hari, jadwal & rutinitas kerja", DeckCategory.IRODORI, "第9課 • 57", DeckAccent.SORA),
        FlashcardDeck("deck_irodori_10", "Irodori 入門 • Bab 10", "第10課 • Instruksi kerja, alat kantor & barang", DeckCategory.IRODORI, "第10課 • 73", DeckAccent.KOBAN),
        FlashcardDeck("deck_irodori_11", "Irodori 入門 • Bab 11", "第11課 • Hobi, olahraga, film & waktu luang", DeckCategory.IRODORI, "第11課 • 39", DeckAccent.SORA),
        FlashcardDeck("deck_irodori_12", "Irodori 入門 • Bab 12", "第12課 • Festival, acara & mengajak teman", DeckCategory.IRODORI, "第12課 • 38", DeckAccent.MATCHA),
        FlashcardDeck("deck_irodori_13", "Irodori 入門 • Bab 13", "第13課 • Transportasi, stasiun & rute kereta", DeckCategory.IRODORI, "第13課 • 64", DeckAccent.SORA),
        FlashcardDeck("deck_irodori_14", "Irodori 入門 • Bab 14", "第14課 • Bangunan, kota & papan petunjuk", DeckCategory.IRODORI, "第14課 • 65", DeckAccent.FUJI),
        FlashcardDeck("deck_irodori_15", "Irodori 入門 • Bab 15", "第15課 • Belanja, lantai mal & pakaian", DeckCategory.IRODORI, "第15課 • 68", DeckAccent.KOBAN),
        FlashcardDeck("deck_irodori_16", "Irodori 入門 • Bab 16", "第16課 • Harga, kasir, jajanan & diskon", DeckCategory.IRODORI, "第16課 • 55", DeckAccent.KOBAN),
        FlashcardDeck("deck_irodori_17", "Irodori 入門 • Bab 17", "第17課 • Liburan, kesan & tempat wisata", DeckCategory.IRODORI, "第17課 • 52", DeckAccent.MATCHA),
        FlashcardDeck("deck_irodori_18", "Irodori 入門 • Bab 18", "第18課 • Rencana libur panjang & tamasya", DeckCategory.IRODORI, "第18課 • 24", DeckAccent.SORA)
    )

    internal fun card(
        bab: Int,
        idx: Int,
        front: String,
        reading: String,
        meaningId: String
    ): FlashcardItem {
        val babStr = bab.toString().padStart(2, '0')
        val idxStr = idx.toString().padStart(3, '0')
        val cleanReading = reading.ifBlank { front }
        return FlashcardItem(
            id = "iro_b${babStr}_${idxStr}",
            deckId = "deck_irodori_$babStr",
            category = DeckCategory.IRODORI,
            front = front,
            reading = cleanReading,
            romaji = kanaToRomaji(cleanReading),
            meaningId = meaningId,
            tag = "第${bab}課 • いろどり入門"
        )
    }

    internal fun buildLesson(bab: Int, rows: List<Triple<String, String, String>>): List<FlashcardItem> =
        rows.mapIndexed { index, (front, reading, meaning) ->
            card(bab, index + 1, front, reading, meaning)
        }

    val allCards: List<FlashcardItem> by lazy {
        part1Cards + IrodoriPdfDecksPart2.part2Cards + IrodoriPdfDecksPart3.part3Cards
    }

    // --- Bab 1 (第1課: 37 kartu) ---
    private val bab01 = buildLesson(1, listOf(
        Triple("初めて", "はじめて", "Pertama kalinya"),
        Triple("母語", "ぼご", "Bahasa utama, bahasa sehari-hari"),
        Triple("別れる", "わかれる", "Berpisah"),
        Triple("挨拶", "あいさつ", "Salam, sapaan"),
        Triple("時間", "じかん", "Waktu"),
        Triple("相手", "あいて", "Lawan bicara, partner"),
        Triple("おはようございます", "おはようございます", "Selamat pagi"),
        Triple("こんにちは", "こんにちは", "Selamat siang"),
        Triple("こんばんは", "こんばんは", "Selamat malam"),
        Triple("丁寧な", "ていねいな", "Sopan, rapi, hati-hati"),
        Triple("昼", "ひる", "Siang"),
        Triple("夜", "よる", "Malam"),
        Triple("場面", "ばめん", "Situasi, kondisi, adegan"),
        Triple("お先に失礼します", "おさきにしつれいします", "Maaf, saya permisi duluan"),
        Triple("お疲れ様です。", "おつかれさまです。", "Terima kasih kerjasamanya"),
        Triple("お休み", "おやすみ", "Selamat istirahat"),
        Triple("イラスト", "イラスト", "Ilustrasi, gambar"),
        Triple("職場", "しょくば", "Tempat kerja"),
        Triple("自由な", "じゆうな", "Bebas"),
        Triple("お礼", "おれい", "Salam ucapan terima kasih"),
        Triple("謝る", "あやまる", "Minta maaf"),
        Triple("選ぶ", "えらぶ", "Memilih"),
        Triple("飴", "あめ", "Permen"),
        Triple("確認する", "かくにんする", "Konfirmasi, kepastian"),
        Triple("メッセージスタンプ", "メッセージスタンプ", "Stamp message, gambar pesan"),
        Triple("意味", "いみ", "Arti"),
        Triple("理解", "りかい", "Pemahaman"),
        Triple("しりあい", "しりあい", "Kenalan"),
        Triple("送る", "おくる", "Mengirim"),
        Triple("朝", "あさ", "Pagi"),
        Triple("寝る", "ねる", "Tidur"),
        Triple("フォント", "フォント", "Font / jenis bentuk huruf"),
        Triple("新聞", "しんぶん", "Koran"),
        Triple("入力", "にゅうりょく", "Meng-input / memasukkan data dll."),
        Triple("数字", "すうじ", "Angka"),
        Triple("伸ばす音", "のばすおと", "Bunyi yang memanjang"),
        Triple("ジェスチャー", "ジェスチャー", "Gesture / gerak gerik badan")
    ))

    // --- Bab 2 (第2課: 25 kartu) ---
    private val bab02 = buildLesson(2, listOf(
        Triple("もう一度", "もういちど", "Sekali lagi"),
        Triple("聞き返す", "ききかえす", "Bertanya kembali"),
        Triple("３人", "さんにん", "3 orang"),
        Triple("話す", "はなす", "Bicara"),
        Triple("もう少し", "もうすこし", "Sedikit lagi"),
        Triple("ゆっくり", "ゆっくり", "Pelan-pelan"),
        Triple("在留カード", "ざいりゅうカード", "Kartu tanda domisili"),
        Triple("思う", "おもう", "Berpikir, merasa"),
        Triple("部屋", "へや", "Kamar"),
        Triple("番号", "ばんごう", "Nomor"),
        Triple("入れ替える", "いれかえる", "Mengganti ulang"),
        Triple("できる", "できる", "Bisa, siap, selesai"),
        Triple("質問", "しつもん", "Pertanyaan"),
        Triple("少し", "すこし", "Sedikit"),
        Triple("…について", "…について", "Tentang …"),
        Triple("お互いに", "おたがいに", "Saling"),
        Triple("何と言いますか", "なんといいますか", "Apa disebutnya?"),
        Triple("言い方", "いいかた", "Cara bicara"),
        Triple("消しゴム", "けしゴム", "Penghapus karet"),
        Triple("入る", "はいる", "Masuk"),
        Triple("メモします", "メモします", "Menulis catatan"),
        Triple("外来語", "がいらいご", "Bahasa serapan"),
        Triple("表す", "あらわす", "Menggambarkan"),
        Triple("表現", "ひょうげん", "Ungkapan"),
        Triple("使われる", "つかわれる", "Dipakai")
    ))

    // --- Bab 3 (第3課: 35 kartu) ---
    private val bab03 = buildLesson(3, listOf(
        Triple("事", "こと", "Hal, tentang"),
        Triple("初めて", "はじめて", "Pertama kalinya"),
        Triple("自己紹介", "じこしょうかい", "Perkenalan diri"),
        Triple("とき", "とき", "Ketika"),
        Triple("名前", "なまえ", "Nama"),
        Triple("出身", "しゅっしん", "Tempat kelahiran"),
        Triple("簡単な", "かんたんな", "Mudah, gampang, sederhana"),
        Triple("確認する", "かくにんする", "Memastikan"),
        Triple("設定", "せってい", "Menyetel, men-setting"),
        Triple("記入例", "きにゅうれい", "Contoh pengisian data dll."),
        Triple("自分", "じぶん", "Diri pribadi"),
        Triple("これから", "これから", "Sebentar lagi, mulai sekarang"),
        Triple("国際交流", "こくさいこうりゅう", "Pertukaran internasional"),
        Triple("受付", "うけつけ", "Penerima tamu, resepsionis"),
        Triple("名札", "なふだ", "Kartu tanda pengenal"),
        Triple("国名", "こくめい", "Nama negara"),
        Triple("質問する", "しつもんする", "Bertanya"),
        Triple("スクリプト", "スクリプト", "Script, tulisan bacaan"),
        Triple("同じ", "おなじ", "Sama"),
        Triple("会社", "かいしゃ", "Perusahaan, kantor"),
        Triple("ベトナム", "ベトナム", "Vietnam"),
        Triple("カンボジア", "カンボジア", "Kamboja"),
        Triple("文末", "ぶんまつ", "Akhir kalimat"),
        Triple("意味", "いみ", "Arti"),
        Triple("否定", "ひてい", "Penolakan"),
        Triple("お互いに", "おたがいに", "Saling"),
        Triple("申込書", "もうしこみしょ", "Form pendaftaran"),
        Triple("氏名", "しめい", "Nama"),
        Triple("国籍", "こくせき", "Kewarganegaraan"),
        Triple("生年月日", "せいねんがっぴ", "Tanggal lahir"),
        Triple("書き込み", "かきこみ", "Menulis-nulis"),
        Triple("イベント", "イベント", "Event, perayaan, festival"),
        Triple("連絡先", "れんらくさき", "Tempat menghubungi"),
        Triple("電話番号", "でんわばんごう", "Nomor telepon"),
        Triple("情報", "じょうほう", "Informasi")
    ))

    // --- Bab 4 (第4課: 46 kartu) ---
    private val bab04 = buildLesson(4, listOf(
        Triple("住んでいます", "すんでいます", "Tinggal, domisili"),
        Triple("家族", "かぞく", "Keluarga"),
        Triple("友達", "ともだち", "Teman"),
        Triple("ペット", "ペット", "Hewan peliharaan"),
        Triple("写真", "しゃしん", "Foto"),
        Triple("ほかの人", "ほかのひと", "Orang lain"),
        Triple("見せる", "みせる", "Memperlihatkan"),
        Triple("メンバー", "メンバー", "Member / anggota"),
        Triple("理解する", "りかいする", "Memahami"),
        Triple("準備", "じゅんび", "Persiapan"),
        Triple("父", "ちち", "Ayah kandung"),
        Triple("母", "はは", "Ibu kandung"),
        Triple("兄", "あに", "Kakak kandung laki-laki"),
        Triple("姉", "あね", "Kakak kandung perempuan"),
        Triple("弟", "おとうと", "Adik kandung laki-laki"),
        Triple("妹", "いもうと", "Adik kandung perempuan"),
        Triple("夫", "おっと", "Suami"),
        Triple("妻", "つま", "Istri"),
        Triple("子供", "こども", "Anak"),
        Triple("場面", "ばめん", "Situasi, kondisi, adegan"),
        Triple("近所", "きんじょ", "Tetangga"),
        Triple("職場", "しょくば", "Tempat kerja"),
        Triple("工場", "こうじょう", "Pabrik"),
        Triple("事務所", "じむしょ", "Kantor"),
        Triple("働く", "はたらく", "Bekerja"),
        Triple("いっしょに", "いっしょに", "Bersama-sama"),
        Triple("イベント", "イベント", "Event / perayaan / festival"),
        Triple("会場", "かいじょう", "Ruang pertemuan"),
        Triple("同僚", "どうりょう", "Teman kerja"),
        Triple("連れて来ます", "つれてきます", "Datang membawa (teman dll.)"),
        Triple("歳", "さい", "Usia, umur"),
        Triple("２５歳", "２５さい", "Umur 25 tahun"),
        Triple("年齢", "ねんれい", "Usia"),
        Triple("フィリピン", "フィリピン", "Filipina"),
        Triple("適当な", "てきとうな", "Tepat"),
        Triple("有名人", "ゆうめいじん", "Orang terkenal"),
        Triple("海", "うみ", "Laut"),
        Triple("短い", "みじかい", "Pendek"),
        Triple("投稿", "とうこう", "Meng-upload"),
        Triple("最高", "さいこう", "Paling tinggi, paling baik"),
        Triple("誕生日", "たんじょうび", "Ulang tahun"),
        Triple("お天気", "おてんき", "Cuaca"),
        Triple("書き込み", "かきこみ", "Menulis-nulis"),
        Triple("印", "しるし", "Tanda, petunjuk"),
        Triple("推測する", "すいそくする", "Memperkirakan"),
        Triple("ツーショット", "ツーショット", "2 orang, berdua")
    ))

    // --- Bab 5 (第5課: 33 kartu) ---
    private val bab05 = buildLesson(5, listOf(
        Triple("好き", "すき", "Suka"),
        Triple("食べ物", "たべもの", "Makanan"),
        Triple("嫌いな", "きらいな", "Tidak suka"),
        Triple("魚", "さかな", "Ikan"),
        Triple("食堂", "しょくどう", "Kantin, ruang makan"),
        Triple("昼ごはん", "ひるごはん", "Makan siang"),
        Triple("野菜", "やさい", "Sayur"),
        Triple("注目する", "ちゅうもくする", "Memperhatikan"),
        Triple("肉", "にく", "Daging"),
        Triple("わさび", "わさび", "Wasabi (cocolan sashimi & sushi; pedas menusuk hidung)"),
        Triple("刺身", "さしみ", "Sashimi (irisan ikan mentah khas Jepang)"),
        Triple("寿司", "すし", "Sushi (irisan ikan & sayuran digulung/dikepal dengan nasi cuka)"),
        Triple("天ぷら", "てんぷら", "Tempura (gorengan udang & sayuran dicocol saus manis asin)"),
        Triple("牛丼", "ぎゅうどん", "Gyudon (irisan daging sapi manis asin di atas semangkuk nasi)"),
        Triple("カレー", "カレー", "Kare (daging & sayuran bumbu cokelat disiram di atas nasi)"),
        Triple("ラーメン", "ラーメン", "Ramen (mie kuah khas Jepang berbagai rasa)"),
        Triple("うどん", "うどん", "Udon (mie putih tebal dimasak kuah atau goreng)"),
        Triple("そば", "そば", "Soba (mie soba dimasak kuah atau digoreng)"),
        Triple("納豆", "なっとう", "Nattou (kacang kedelai fermentasi lengket di atas nasi)"),
        Triple("梅干し", "うめぼし", "Umeboshi (buah plum kering berasa asam)"),
        Triple("お茶", "おちゃ", "Ocha (teh hijau khas Jepang)"),
        Triple("すすめる", "すすめる", "Menganjurkan"),
        Triple("居酒屋", "いざかや", "Kedai untuk minum-minum"),
        Triple("公園", "こうえん", "Taman umum"),
        Triple("断る", "ことわる", "Menolak"),
        Triple("シリアル", "シリアル", "Sereal"),
        Triple("果物", "くだもの", "Buah-buahan"),
        Triple("牛乳", "ぎゅうにゅう", "Susu sapi"),
        Triple("食事", "しょくじ", "Makan minum"),
        Triple("説明する", "せつめいする", "Menjelaskan"),
        Triple("投稿する", "とうこうする", "Meng-upload"),
        Triple("シェア", "シェア", "Mensosialisasikan info dll."),
        Triple("新規", "しんき", "Baru, membuat yang baru")
    ))

    // --- Bab 6 (第6課: 30 kartu) ---
    private val bab06 = buildLesson(6, listOf(
        Triple("外", "そと", "Di luar"),
        Triple("店", "みせ", "Toko, kedai"),
        Triple("メニュー", "メニュー", "Menu"),
        Triple("お召上がり", "おめしあがり", "Makan (bahasa sopan makan)"),
        Triple("注文する", "ちゅうもんする", "Memesan makanan dll."),
        Triple("お客さん", "おきゃくさん", "Tamu, pengunjung, customer"),
        Triple("それぞれ", "それぞれ", "Masing-masing"),
        Triple("頼みます", "たのみます", "Meminta tolong, memohon"),
        Triple("持ち帰ります", "もちかえります", "Bawa pulang"),
        Triple("いらっしゃいませ", "いらっしゃいませ", "Selamat datang"),
        Triple("…下さい", "…ください", "Tolong berikan saya…"),
        Triple("お願いします", "おねがいします", "Minta tolong dibantu ya"),
        Triple("何になさいますか？", "なんになさいますか？", "Mau pesan apa?"),
        Triple("テイクアウト", "テイクアウト", "Take out, bawa pulang"),
        Triple("決める", "きめる", "Menentukan"),
        Triple("席", "せき", "Tempat duduk"),
        Triple("探す", "さがす", "Mencari"),
        Triple("感想", "かんそう", "Kesan"),
        Triple("枝豆", "えだまめ", "Edamame (sejenis kacang kedelai hijau)"),
        Triple("飲食店", "いんしょくてん", "Kedai makan dan minum"),
        Triple("お皿", "おさら", "Piring"),
        Triple("グラス", "グラス", "Gelas"),
        Triple("おつまみ", "おつまみ", "Cemilan"),
        Triple("唐揚げ", "からあげ", "Karaage (ayam filet berbumbu tepung digoreng kering)"),
        Triple("焼き鳥", "やきとり", "Yakitori (sate ayam ala Jepang)"),
        Triple("ウーロン茶", "ウーロンちゃ", "Teh Oolong (teh khas China)"),
        Triple("マヨネーズ", "マヨネーズ", "Mayones (saus dari minyak dan kuning telur)"),
        Triple("ケチャップ", "ケチャップ", "Saus tomat"),
        Triple("おしぼり", "おしぼり", "Lap basah"),
        Triple("看板", "かんばん", "Papan nama toko dll.")
    ))

    private val part1Cards: List<FlashcardItem> =
        bab01 + bab02 + bab03 + bab04 + bab05 + bab06

    // --- Lightweight Hepburn Kana -> Romaji converter for reading display & browser search ---
    private val digraphs = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
        "てぃ" to "ti", "でぃ" to "di", "じぇ" to "je", "ちぇ" to "che",
        "しぇ" to "she", "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
        "ゔぁ" to "va", "ゔぃ" to "vi", "ゔぇ" to "ve", "ゔぉ" to "vo"
    )

    private val singles = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "o", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo", 'ゔ' to "vu"
    )

    internal fun kanaToRomaji(input: String): String {
        // Normalize katakana -> hiragana and fullwidth digits -> ASCII digits
        val hira = buildString(input.length) {
            for (ch in input) {
                when {
                    ch in '\u30A1'..'\u30F6' -> append((ch.code - 0x60).toChar())
                    ch in '０'..'９' -> append(('0'.code + (ch - '０')).toChar())
                    else -> append(ch)
                }
            }
        }
        val sb = StringBuilder(hira.length * 2)
        var i = 0
        var doubleNext = false
        while (i < hira.length) {
            val ch = hira[i]
            if (ch == 'っ') {
                doubleNext = true
                i++
                continue
            }
            if (ch == 'ー') {
                val last = sb.lastOrNull()
                if (last != null && last in "aeiou") sb.append(last)
                i++
                continue
            }
            val pair = if (i + 1 < hira.length) hira.substring(i, i + 2) else null
            val mapped = if (pair != null) digraphs[pair] else null
            if (mapped != null) {
                if (doubleNext && mapped.isNotEmpty()) sb.append(mapped[0])
                sb.append(mapped)
                doubleNext = false
                i += 2
            } else {
                val single = singles[ch]
                if (single != null) {
                    if (doubleNext && single.isNotEmpty()) sb.append(single[0])
                    sb.append(single)
                    doubleNext = false
                } else {
                    doubleNext = false
                    when (ch) {
                        '・' -> sb.append(" / ")
                        '（' -> sb.append(" (")
                        '）' -> sb.append(")")
                        '？' -> sb.append("?")
                        '！' -> sb.append("!")
                        '。' -> Unit
                        '…' -> sb.append("...")
                        '―', '－' -> sb.append(" - ")
                        else -> sb.append(ch)
                    }
                }
                i++
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
