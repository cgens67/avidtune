package com.cgens67.avidtune.utils

import android.icu.text.Transliterator
import android.os.Build
import androidx.annotation.RequiresApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.util.Locale

object TranslationHelper {
    private val client by lazy {
        HttpClient(CIO) {
            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = 10000
                socketTimeoutMillis = 15000
            }
        }
    }

    fun normalizeTargetLanguage(lang: String): String {
        val clean = lang.trim().replace('_', '-')
        val lower = clean.lowercase()
        return when {
            lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-hant") -> "zh-TW"
            lower.startsWith("zh") -> "zh-CN"
            lower.startsWith("pt-pt") -> "pt-PT"
            lower.startsWith("pt") -> "pt"
            lower == "he" || lower == "iw" -> "iw"
            lower == "id" || lower == "in" -> "id"
            lower.contains("-") -> lower.substringBefore("-")
            else -> lower
        }
    }

    fun getDefaultTargetLanguage(): String {
        val locale = Locale.getDefault()
        val code = locale.toLanguageTag().ifBlank { locale.language }
        return normalizeTargetLanguage(code)
    }

    private val TRAD_TO_SIMP: Map<Char, Char> = mapOf(
        '愛' to '爱', '這' to '这', '說' to '说', '們' to '们', '來' to '来',
        '會' to '会', '過' to '过', '為' to '为', '個' to '个', '時' to '时',
        '對' to '对', '開' to '开', '關' to '关', '門' to '门', '問' to '问',
        '間' to '间', '聽' to '听', '寫' to '写', '見' to '见', '頭' to '头',
        '長' to '长', '東' to '东', '車' to '车', '風' to '风', '雲' to '云',
        '電' to '电', '飛' to '飞', '夢' to '梦', '聲' to '声', '樂' to '乐',
        '歡' to '欢', '淚' to '泪', '臉' to '脸', '紅' to '红', '綠' to '绿',
        '藍' to '蓝', '黃' to '黄', '髮' to '发', '發' to '发', '後' to '后',
        '裡' to '里', '臺' to '台', '萬' to '万', '億' to '亿', '還' to '还',
        '覺' to '觉', '讓' to '让', '給' to '给', '著' to '着', '麼' to '么',
        '學' to '学', '實' to '实', '體' to '体', '無' to '无', '從' to '从',
        '經' to '经', '記' to '记', '憶' to '忆', '戀' to '恋', '離' to '离',
        '斷' to '断', '絕' to '绝', '終' to '终', '結' to '结', '變' to '变',
        '轉' to '转', '動' to '动', '靜' to '静', '遠' to '远', '鳥' to '鸟',
        '閃' to '闪', '銀' to '银', '鐘' to '钟', '燈' to '灯', '燒' to '烧',
        '熱' to '热', '溫' to '温', '凍' to '冻', '飄' to '飘', '蕩' to '荡',
        '搖' to '摇', '擁' to '拥', '緊' to '紧', '棄' to '弃', '尋' to '寻',
        '趕' to '赶', '躍' to '跃', '腳' to '脚', '蹤' to '踪', '跡' to '迹',
        '視' to '视', '線' to '线', '觀' to '观', '願' to '愿', '護' to '护',
        '隨' to '随', '幫' to '帮', '寬' to '宽', '錯' to '错', '誤' to '误',
        '敗' to '败', '勝' to '胜', '輸' to '输', '難' to '难', '艱' to '艰',
        '憊' to '惫', '遲' to '迟', '緩' to '缓', '張' to '张', '亂' to '乱',
        '懼' to '惧', '驚' to '惊', '訝' to '讶', '異' to '异', '謎' to '谜',
        '題' to '题', '釋' to '释', '證' to '证', '際' to '际', '誠' to '诚',
        '虛' to '虚', '靈' to '灵', '聖' to '圣', '獸' to '兽', '龍' to '龙',
        '鳳' to '凤', '魚' to '鱼', '蟲' to '虫', '葉' to '叶', '樹' to '树',
        '幹' to '干', '麥' to '麦', '飯' to '饭', '麵' to '面', '餅' to '饼',
        '湯' to '汤', '鍋' to '锅', '盤' to '盘', '壺' to '壶', '劍' to '剑',
        '槍' to '枪', '戰' to '战', '鬥' to '斗', '擊' to '击', '殺' to '杀',
        '傷' to '伤', '殘' to '残', '毀' to '毁', '滅' to '灭', '壞' to '坏',
        '錄' to '录', '簽' to '签', '買' to '买', '賣' to '卖', '賺' to '赚',
        '費' to '费', '錢' to '钱', '財' to '财', '貧' to '贫', '窮' to '穷',
        '貴' to '贵', '價' to '价', '數' to '数', '總' to '总', '齊' to '齐',
        '單' to '单', '雙' to '双', '兩' to '两', '幾' to '几', '許' to '许',
        '滿' to '满', '餘' to '余', '處' to '处', '區' to '区', '場' to '场',
        '環' to '环', '圍' to '围', '團' to '团', '圓' to '圆', '彎' to '弯',
        '淺' to '浅', '濁' to '浊', '淨' to '净', '潔' to '洁', '髒' to '脏',
        '舊' to '旧', '歲' to '岁', '歷' to '历', '節' to '节', '慶' to '庆',
        '禮' to '礼', '儀' to '仪', '規' to '规', '條' to '条', '準' to '准',
        '備' to '备', '確' to '确', '議' to '议', '論' to '论', '談' to '谈',
        '講' to '讲', '訴' to '诉', '語' to '语', '詞' to '词', '詩' to '诗',
        '韻' to '韵', '調' to '调', '響' to '响', '鳴' to '鸣', '嘆' to '叹',
        '氣' to '气', '脈' to '脉', '顫' to '颤', '湧' to '涌', '瀉' to '泻',
        '滾' to '滚', '騰' to '腾', '燼' to '烬', '塵' to '尘', '島' to '岛',
        '陸' to '陆', '橋' to '桥', '徑' to '径', '軌' to '轨', '輪' to '轮',
        '艦' to '舰', '機' to '机', '艙' to '舱', '樓' to '楼', '閣' to '阁',
        '簾' to '帘', '櫃' to '柜', '網' to '网', '訊' to '讯', '號' to '号',
        '碼' to '码', '鍵' to '键', '鏡' to '镜', '攝' to '摄', '頻' to '频',
        '選' to '选', '擇' to '择', '閉' to '闭', '啟' to '启', '隱' to '隐',
        '顯' to '显', '鎖' to '锁', '鑰' to '钥', '寶' to '宝', '謝' to '谢',
        '係' to '系', '聯' to '联', '連' to '连', '歸' to '归', '達' to '达',
        '試' to '试', '測' to '测', '評' to '评', '賞' to '赏', '讚' to '赞',
        '獎' to '奖', '勵' to '励', '懲' to '惩', '責' to '责', '義' to '义',
        '務' to '务', '權' to '权', '損' to '损', '險' to '险', '衛' to '卫',
        '醫' to '医', '藥' to '药', '癒' to '愈', '壯' to '壮', '強' to '强',
        '優' to '优', '惡' to '恶', '醜' to '丑', '鬧' to '闹', '獨' to '独',
        '鬱' to '郁', '悶' to '闷', '煩' to '烦', '惱' to '恼', '憂' to '忧',
        '憤' to '愤', '癡' to '痴', '聰' to '聪', '謀' to '谋', '恆' to '恒',
        '暫' to '暂', '剎' to '刹', '頃' to '顷', '雖' to '虽', '盡' to '尽',
        '簡' to '简', '徹' to '彻', '虧' to '亏', '興' to '兴', '奮' to '奋',
        '觸' to '触', '豔' to '艳', '燦' to '灿', '爛' to '烂', '輝' to '辉',
        '奪' to '夺', '擾' to '扰', '糾' to '纠', '纏' to '缠', '綿' to '绵',
        '貼' to '贴', '細' to '细', '膩' to '腻', '濕' to '湿', '潤' to '润',
        '乾' to '干', '濃' to '浓', '廣' to '广', '狹' to '狭', '闊' to '阔',
        '遼' to '辽', '偉' to '伟', '傳' to '传', '載' to '载', '續' to '续',
        '國' to '国', '華' to '华', '誰' to '谁', '請' to '请', '樣' to '样',
        '種' to '种', '嗎' to '吗', '點' to '点', '剛' to '刚', '將' to '将',
        '與' to '与', '卻' to '却', '該' to '该', '應' to '应', '當' to '当',
        '於' to '于', '現' to '现', '話' to '话', '進' to '进', '邊' to '边',
        '內' to '内', '霧' to '雾',
    )

    private val AMBIGUOUS_SIMP_IN_TRAD: Set<Char> = setOf(
        '台', '云', '后', '里', '余', '几', '丑', '干', '面', '系', '于', '准', '叶', '斗'
    )

    private val TRAD_ONLY_CHARS: Set<Char> by lazy { TRAD_TO_SIMP.keys - TRAD_TO_SIMP.values }
    private val SIMP_ONLY_CHARS: Set<Char> by lazy {
        (TRAD_TO_SIMP.values.toSet() - TRAD_TO_SIMP.keys) - AMBIGUOUS_SIMP_IN_TRAD
    }

    private val SIMP_TO_TRAD: Map<Char, Char> by lazy {
        buildMap {
            for ((trad, simp) in TRAD_TO_SIMP) {
                putIfAbsent(simp, trad)
            }
            // Prefer primary Traditional forms for one-to-many Simplified mappings (API < 29 fallback)
            put('发', '發')
            put('干', '幹')
            put('台', '台')
            put('后', '後')
            put('里', '裡')
            put('余', '餘')
            put('面', '面')
            put('云', '雲')
            put('系', '係')
            put('于', '於')
            put('准', '準')
            put('叶', '葉')
            put('斗', '鬥')
        }
    }

    fun isLikelyTraditionalChinese(text: String): Boolean {
        if (text.isBlank()) return false
        var cjkCount = 0
        var kanaOrHangulCount = 0
        var tradCount = 0
        var simpCount = 0

        for (ch in text) {
            val code = ch.code
            when {
                code in 0x3040..0x30FF || code in 0xAC00..0xD7AF -> kanaOrHangulCount++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> {
                    cjkCount++
                    if (ch in TRAD_ONLY_CHARS) tradCount++
                    else if (ch in SIMP_ONLY_CHARS) simpCount++
                }
            }
        }

        if (cjkCount < 2) return false
        if (kanaOrHangulCount >= 3 || kanaOrHangulCount * 5 > cjkCount) return false
        return tradCount >= 2 && tradCount > simpCount * 2
    }

    fun isLikelySimplifiedChinese(text: String): Boolean {
        if (text.isBlank()) return false
        var cjkCount = 0
        var kanaOrHangulCount = 0
        var tradCount = 0
        var simpCount = 0

        for (ch in text) {
            val code = ch.code
            when {
                code in 0x3040..0x30FF || code in 0xAC00..0xD7AF -> kanaOrHangulCount++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> {
                    cjkCount++
                    if (ch in TRAD_ONLY_CHARS) tradCount++
                    else if (ch in SIMP_ONLY_CHARS) simpCount++
                }
            }
        }

        if (cjkCount < 2) return false
        if (kanaOrHangulCount >= 3 || kanaOrHangulCount * 5 > cjkCount) return false
        return simpCount >= 2 && simpCount > tradCount * 2
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun transliterateTraditionalToSimplifiedQ(text: String): String {
        return Transliterator.getInstance("Traditional-Simplified").transliterate(text)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun transliterateSimplifiedToTraditionalQ(text: String): String {
        return Transliterator.getInstance("Simplified-Traditional").transliterate(text)
    }

    fun convertTraditionalToSimplified(text: String): String {
        if (text.isEmpty()) return text
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val icuResult = runCatching { transliterateTraditionalToSimplifiedQ(text) }.getOrNull()
            if (!icuResult.isNullOrEmpty()) return icuResult
        }
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(TRAD_TO_SIMP[ch] ?: ch)
        }
        return sb.toString()
    }

    fun convertSimplifiedToTraditional(text: String): String {
        if (text.isEmpty()) return text
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val icuResult = runCatching { transliterateSimplifiedToTraditionalQ(text) }.getOrNull()
            if (!icuResult.isNullOrEmpty()) return icuResult
        }
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(SIMP_TO_TRAD[ch] ?: ch)
        }
        return sb.toString()
    }

    private suspend fun executeTranslateRequest(chunk: String, targetLang: String): String? {
        val endpoints = listOf(
            "https://translate.googleapis.com/translate_a/single",
            "https://translate.google.com/translate_a/single",
            "https://clients5.google.com/translate_a/t"
        )

        for (endpoint in endpoints) {
            val isClients5 = endpoint.contains("clients5")
            val clientParam = if (isClients5) "dict-chrome-ex" else "gtx"

            // 1. Try POST with parameters in URL query string and text chunk in body (handles long texts without 400/414)
            val postUrl = "$endpoint?client=$clientParam&sl=auto&tl=$targetLang&dt=t"
            val postResult = runCatching {
                val response = client.post(postUrl) {
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    setBody(FormDataContent(parameters {
                        append("q", chunk)
                    }))
                }
                if (response.status == HttpStatusCode.OK) {
                    response.bodyAsText()
                } else null
            }.getOrNull()

            if (!postResult.isNullOrBlank()) {
                val parsed = parseTranslationResponse(postResult)
                if (!parsed.isNullOrBlank()) {
                    return parsed
                }
            }

            // 2. Try submitForm where parameters are passed in form body
            val formResult = runCatching {
                val response = client.submitForm(
                    url = endpoint,
                    formParameters = parameters {
                        append("client", clientParam)
                        append("sl", "auto")
                        append("tl", targetLang)
                        append("dt", "t")
                        append("q", chunk)
                    }
                ) {
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                }
                if (response.status == HttpStatusCode.OK) {
                    response.bodyAsText()
                } else null
            }.getOrNull()

            if (!formResult.isNullOrBlank()) {
                val parsed = parseTranslationResponse(formResult)
                if (!parsed.isNullOrBlank()) {
                    return parsed
                }
            }

            // 3. Fallback to GET request
            val getResult = runCatching {
                val response = client.get(endpoint) {
                    parameter("client", clientParam)
                    parameter("sl", "auto")
                    parameter("tl", targetLang)
                    parameter("dt", "t")
                    parameter("q", chunk)
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                }
                if (response.status == HttpStatusCode.OK) {
                    response.bodyAsText()
                } else null
            }.getOrNull()

            if (!getResult.isNullOrBlank()) {
                val parsed = parseTranslationResponse(getResult)
                if (!parsed.isNullOrBlank()) {
                    return parsed
                }
            }
        }
        return null
    }

    private fun parseTranslationResponse(response: String): String? {
        return runCatching {
            val jsonElement = Json.parseToJsonElement(response)
            if (jsonElement is JsonObject) {
                val sentences = jsonElement["sentences"] as? JsonArray
                if (sentences != null) {
                    val sb = StringBuilder()
                    for (sentence in sentences) {
                        val trans = (sentence as? JsonObject)?.get("trans")?.jsonPrimitive?.contentOrNull
                        if (!trans.isNullOrEmpty()) {
                            sb.append(trans)
                        }
                    }
                    if (sb.isNotEmpty()) return sb.toString()
                }
            }
            val jsonArray = jsonElement as? JsonArray ?: return null
            val translatedSegments = jsonArray.getOrNull(0) as? JsonArray ?: return null
            val sb = StringBuilder()
            for (segment in translatedSegments) {
                val segmentArray = segment as? JsonArray ?: continue
                val translatedSegment = (segmentArray.getOrNull(0) as? JsonPrimitive)?.contentOrNull
                if (!translatedSegment.isNullOrEmpty()) {
                    sb.append(translatedSegment)
                }
            }
            sb.toString()
        }.onFailure { Timber.e(it, "Failed to parse translation response") }.getOrNull()
    }

    suspend fun translate(text: String, targetLang: String = getDefaultTargetLanguage()): String? = runCatching {
        if (text.isBlank()) return null
        val normalizedTarget = normalizeTargetLanguage(targetLang)

        val lines = text.split("\n")
        val chunks = mutableListOf<String>()
        var currentChunk = StringBuilder()

        for (line in lines) {
            if (currentChunk.length + line.length > 1000) {
                if (currentChunk.isNotEmpty()) {
                    chunks.add(currentChunk.toString())
                    currentChunk = StringBuilder()
                }
            }
            currentChunk.append(line).append("\n")
        }
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString())
        }

        val resultBuilder = StringBuilder()
        for (chunk in chunks) {
            val parsedChunk = executeTranslateRequest(chunk, normalizedTarget) ?: return null
            resultBuilder.append(parsedChunk)
            if (!parsedChunk.endsWith("\n") && !resultBuilder.endsWith("\n")) {
                resultBuilder.append("\n")
            }
        }
        resultBuilder.toString().replace("\r", "").trimEnd()
    }.onFailure { Timber.e(it, "Failed to translate text") }.getOrNull()

    suspend fun romanize(
        lines: List<String>,
        enabledLanguages: Set<String> = com.cgens67.avidtune.lyrics.LyricsRomanizer.enabledLanguageSet(""),
        cyrillicByLine: Boolean = false,
    ): List<String> = com.cgens67.avidtune.lyrics.LyricsRomanizer.romanizeLines(
        lines = lines,
        enabledLanguages = enabledLanguages,
        cyrillicByLine = cyrillicByLine,
    )

    suspend fun detectLanguage(text: String): String? = runCatching {
        if (text.isBlank()) return null
        val sample = text.take(200)
        val endpoints = listOf(
            "https://translate.googleapis.com/translate_a/single",
            "https://clients5.google.com/translate_a/t"
        )
        for (endpoint in endpoints) {
            val isClients5 = endpoint.contains("clients5")
            val clientParam = if (isClients5) "dict-chrome-ex" else "gtx"
            val response = runCatching {
                client.get(endpoint) {
                    parameter("client", clientParam)
                    parameter("sl", "auto")
                    parameter("tl", "en")
                    parameter("dt", "t")
                    parameter("q", sample)
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                }
            }.getOrNull()
            if (response != null && response.status == HttpStatusCode.OK) {
                val responseBody = response.bodyAsText()
                val jsonElement = runCatching { Json.parseToJsonElement(responseBody) }.getOrNull()
                if (jsonElement is JsonObject) {
                    val src = jsonElement["src"]?.jsonPrimitive?.contentOrNull
                    if (!src.isNullOrBlank()) return src
                } else if (jsonElement is JsonArray) {
                    val lang = (jsonElement.getOrNull(2) as? JsonPrimitive)?.contentOrNull
                    if (!lang.isNullOrBlank()) return lang
                }
            }
        }
        null
    }.onFailure { Timber.e(it, "Failed to detect language") }.getOrNull()
}