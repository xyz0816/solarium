package com.solarium.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object SolariumApi {
    // Zero API keys ever ship in the APK — all Coingecko Analyst calls route through our Worker proxy
    const val BASE_URL = "https://solarium-api.jingqi-horror-site.workers.dev"

    private suspend fun fetchJson(path: String): JSONObject = withContext(Dispatchers.IO) {
        val url = URL("$BASE_URL$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${text.take(140)}")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun postJson(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val url = URL("$BASE_URL$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${text.take(140)}")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun getPulse(): PulseData {
        val j = fetchJson("/api/pulse")
        val arr = j.optJSONArray("specimens") ?: JSONArray()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    PulseSpecimen(
                        id = o.optString("id"),
                        symbol = o.optString("symbol"),
                        name = o.optString("name"),
                        priceUsd = o.optDouble("priceUsd", 0.0),
                        change24h = o.optDouble("change24h", 0.0),
                        role = o.optString("role"),
                    )
                )
            }
        }
        return PulseData(
            solPriceUsd = j.optDouble("solPriceUsd", 0.0),
            solChange24h = j.optDouble("solChange24h", 0.0),
            buyPressurePct = j.optInt("buyPressurePct", 52),
            recentTradeCount = j.optInt("recentTradeCount", 0),
            totalLiquidityUsd = j.optDouble("totalLiquidityUsd", 0.0),
            marketTemp = j.optString("marketTemp", "Calm"),
            hapticPattern = j.optString("hapticPattern", "steady_tide"),
            hapticBpm = j.optInt("hapticBpm", 64),
            specimens = list,
            updatedAt = j.optString("updatedAt", ""),
        )
    }

    suspend fun getEcosystem(walletOrShowcase: String, plantedMints: Collection<String> = emptyList()): EcosystemData {
        val safe = walletOrShowcase.ifBlank { "showcase" }
        val query = if (plantedMints.isNotEmpty()) {
            "?planted=${URLEncoder.encode(plantedMints.joinToString(","), "UTF-8")}"
        } else {
            ""
        }
        val j = fetchJson("/api/ecosystem/$safe$query")
        val floraArr = j.optJSONArray("flora") ?: JSONArray()
        val flora = buildList {
            for (i in 0 until floraArr.length()) {
                val o = floraArr.getJSONObject(i)
                add(
                    FloraSpecimen(
                        mint = o.optString("mint"),
                        symbol = o.optString("symbol"),
                        name = o.optString("name"),
                        amount = o.optDouble("amount", 0.0),
                        priceUsd = o.optDouble("priceUsd", 0.0),
                        usdValue = o.optDouble("usdValue", 0.0),
                        change24h = o.optDouble("change24h", 0.0),
                        liquidityUsd = o.optDouble("liquidityUsd", 0.0),
                        category = o.optString("category", "defi"),
                        botanicalRole = o.optString("botanicalRole", "fern"),
                        reason = o.optString("reason"),
                        weight = o.optDouble("weight", 0.5).toFloat(),
                        planted = o.optBoolean("planted", false),
                    )
                )
            }
        }
        val weedsArr = j.optJSONArray("weeds") ?: JSONArray()
        val weeds = buildList {
            for (i in 0 until weedsArr.length()) {
                val o = weedsArr.getJSONObject(i)
                add(
                    SpamWeed(
                        mint = o.optString("mint"),
                        symbol = o.optString("symbol"),
                        name = o.optString("name"),
                        amount = o.optDouble("amount", 0.0),
                        claimedUsd = o.optDouble("claimedUsd", 0.0),
                        liquidityUsd = o.optDouble("liquidityUsd", 0.0),
                        reason = o.optString("reason"),
                    )
                )
            }
        }
        val sparkArr = j.optJSONArray("sparkline7d") ?: JSONArray()
        val spark = buildList {
            for (i in 0 until sparkArr.length()) {
                add(sparkArr.optDouble(i, 0.0))
            }
        }
        return EcosystemData(
            wallet = j.optString("wallet"),
            isShowcase = j.optBoolean("isShowcase", false),
            totalUsd = j.optDouble("totalUsd", 0.0),
            totalLiquidityUsd = j.optDouble("totalLiquidityUsd", 0.0),
            weightedChange24h = j.optDouble("weightedChange24h", 0.0),
            solPriceUsd = j.optDouble("solPriceUsd", 0.0),
            buyPressurePct = j.optInt("buyPressurePct", 52),
            waterLevel = j.optDouble("waterLevel", 0.52).toFloat(),
            waterClarity = j.optDouble("waterClarity", 0.85).toFloat(),
            ecosystemState = j.optString("ecosystemState", "Serene Balance"),
            seekerGenesisHolder = j.optBoolean("seekerGenesisHolder", false),
            skrBalance = j.optDouble("skrBalance", 0.0),
            verifiedCount = j.optInt("verifiedCount", flora.size),
            plantedCount = j.optInt("plantedCount", 0),
            spamCount = j.optInt("spamCount", weeds.size),
            flora = flora,
            weeds = weeds,
            sparkline7d = spark,
            updatedAt = j.optString("updatedAt", ""),
        )
    }

    suspend fun getChrono(coinId: String): ChronoHistory {
        val j = fetchJson("/api/chrono/$coinId")
        val ptsArr = j.optJSONArray("points") ?: JSONArray()
        val points = buildList {
            for (i in 0 until ptsArr.length()) {
                val o = ptsArr.getJSONObject(i)
                add(
                    ChronoPoint(
                        timestamp = o.optLong("timestamp", 0L),
                        yearLabel = o.optString("yearLabel"),
                        dateLabel = o.optString("dateLabel"),
                        priceUsd = o.optDouble("priceUsd", 0.0),
                        normalized = o.optDouble("normalized", 0.5).toFloat(),
                        deltaPct = o.optDouble("deltaPct", 0.0),
                        mood = o.optString("mood", "Quiet Roots"),
                    )
                )
            }
        }
        return ChronoHistory(
            coinId = j.optString("coinId", coinId),
            startYear = j.optString("startYear", "2020"),
            endYear = j.optString("endYear", "2026"),
            minPriceUsd = j.optDouble("minPriceUsd", 0.0),
            maxPriceUsd = j.optDouble("maxPriceUsd", 0.0),
            currentPriceUsd = j.optDouble("currentPriceUsd", 0.0),
            points = points,
        )
    }

    private fun parseDiscoverArray(arr: JSONArray?): List<DiscoverItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DiscoverItem(
                        mint = o.optString("mint"),
                        symbol = o.optString("symbol"),
                        name = o.optString("name"),
                        priceUsd = o.optDouble("priceUsd", 0.0),
                        change24h = o.optDouble("change24h", 0.0),
                        liquidityUsd = o.optDouble("liquidityUsd", 0.0),
                        category = o.optString("category", "Solana"),
                    )
                )
            }
        }
    }

    suspend fun getDiscover(): DiscoverFeed {
        val j = fetchJson("/api/discover")
        return DiscoverFeed(
            featured = parseDiscoverArray(j.optJSONArray("featured")),
            trending = parseDiscoverArray(j.optJSONArray("trending")),
        )
    }

    suspend fun searchTokens(query: String): List<DiscoverItem> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val j = fetchJson("/api/search?q=${URLEncoder.encode(q, "UTF-8")}")
        return parseDiscoverArray(j.optJSONArray("results"))
    }

    suspend fun getSpecimenDetail(mint: String): SpecimenDetail {
        val j = fetchJson("/api/specimen/$mint")
        val sparkArr = j.optJSONArray("sparkline7d") ?: JSONArray()
        val spark = buildList {
            for (i in 0 until sparkArr.length()) add(sparkArr.optDouble(i, 0.0))
        }
        return SpecimenDetail(
            mint = j.optString("mint", mint),
            symbol = j.optString("symbol", "TOKEN"),
            name = j.optString("name", "Solana Token"),
            priceUsd = j.optDouble("priceUsd", 0.0),
            change24h = j.optDouble("change24h", 0.0),
            liquidityUsd = j.optDouble("liquidityUsd", 0.0),
            volume24hUsd = j.optDouble("volume24hUsd", 0.0),
            fdvUsd = j.optDouble("fdvUsd", 0.0),
            gtScore = j.optInt("gtScore", 0),
            top10HolderPct = j.optDouble("top10HolderPct", 0.0),
            holderCount = j.optInt("holderCount", 0),
            isHoneypot = j.optBoolean("isHoneypot", false),
            mintRevoked = if (j.isNull("mintRevoked")) null else j.optBoolean("mintRevoked"),
            freezeRevoked = if (j.isNull("freezeRevoked")) null else j.optBoolean("freezeRevoked"),
            isRegulatedRwa = j.optBoolean("isRegulatedRwa", false),
            buyPressurePct = j.optInt("buyPressurePct", 50),
            quote100UsdOut = j.optDouble("quote100UsdOut", 0.0),
            quotePriceImpactPct = j.optDouble("quotePriceImpactPct", 0.0),
            quoteRoute = j.optString("quoteRoute", ""),
            sparkline7d = spark,
            plainVerdict = j.optString("plainVerdict", "Active"),
        )
    }

    suspend fun buildDevnetMemoTx(feePayer: String, memo: String): MemoTxPayload {
        val body = JSONObject().apply {
            put("feePayer", feePayer)
            put("memo", memo)
        }
        val j = postJson("/api/tx/memo", body)
        return MemoTxPayload(
            txBase64 = j.optString("txBase64"),
            blockhash = j.optString("blockhash"),
            cluster = j.optString("cluster", "devnet"),
        )
    }
}

object SolariumPrefs {
    private const val PREFS = "solarium_store"
    private const val KEY_SEALS = "seals_json"
    private const val KEY_PRUNED = "pruned_mints"
    private const val KEY_PLANTED = "planted_mints_v2"
    private const val KEY_RULES = "guardian_rules_v2"
    private const val KEY_WIDGET_STATE = "widget_state"
    private const val KEY_WIDGET_USD = "widget_usd"
    private const val KEY_WIDGET_SOL = "widget_sol"
    private const val KEY_WIDGET_DELTA = "widget_delta"
    private const val KEY_WIDGET_WEEDS = "widget_weeds"

    // Default curated seedlings when a user opens "My Garden" on an empty wallet
    val DEFAULT_PLANTED_MINTS = setOf(
        "So11111111111111111111111111111111111111112", // SOL
        "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN", // JUP
        "Xsc9qvGR1efVDFGLrVsmkzv3qi45LTBjeUKSPmx9qEh", // NVDAx
    )

    fun saveWidgetSnapshot(
        context: Context,
        state: String,
        totalUsd: Double,
        solPriceUsd: Double,
        change24h: Double,
        weedsRemaining: Int,
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_WIDGET_STATE, state)
            .putString(KEY_WIDGET_USD, formatCompactUsd(totalUsd))
            .putString(KEY_WIDGET_SOL, String.format("SOL $%.2f", solPriceUsd))
            .putString(KEY_WIDGET_DELTA, String.format("%+.2f%%", change24h))
            .putInt(KEY_WIDGET_WEEDS, weedsRemaining)
            .apply()
    }

    fun readWidgetSnapshot(context: Context): Map<String, String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return mapOf(
            "state" to (p.getString(KEY_WIDGET_STATE, "Serene Balance") ?: "Serene Balance"),
            "usd" to (p.getString(KEY_WIDGET_USD, "$1.50M") ?: "$1.50M"),
            "sol" to (p.getString(KEY_WIDGET_SOL, "SOL Live") ?: "SOL Live"),
            "delta" to (p.getString(KEY_WIDGET_DELTA, "+0.00%") ?: "+0.00%"),
            "weeds" to p.getInt(KEY_WIDGET_WEEDS, 0).toString(),
        )
    }

    fun loadPrunedMints(context: Context): Set<String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getStringSet(KEY_PRUNED, emptySet())?.toSet() ?: emptySet()
    }

    fun savePrunedMints(context: Context, mints: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_PRUNED, mints)
            .apply()
    }

    fun loadPlantedMints(context: Context): Set<String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getStringSet(KEY_PLANTED, null)?.toSet() ?: DEFAULT_PLANTED_MINTS
    }

    fun savePlantedMints(context: Context, mints: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_PLANTED, mints)
            .apply()
    }

    fun loadGuardianRules(context: Context): List<GuardianRule> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RULES, null)
        if (raw == null) {
            return listOf(
                GuardianRule("So11111111111111111111111111111111111111112", "SOL", 65.0, 5_000_000.0),
                GuardianRule("Xsc9qvGR1efVDFGLrVsmkzv3qi45LTBjeUKSPmx9qEh", "NVDAx", 150.0, 1_000_000.0),
            )
        }
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    GuardianRule(
                        mint = o.optString("mint"),
                        symbol = o.optString("symbol"),
                        targetAboveUsd = o.optDouble("targetAboveUsd", 0.0),
                        minLiquidityUsd = o.optDouble("minLiquidityUsd", 50_000.0),
                    )
                )
            }
        }
    }

    fun saveGuardianRules(context: Context, rules: List<GuardianRule>) {
        val arr = JSONArray()
        for (r in rules.take(10)) {
            arr.put(
                JSONObject().apply {
                    put("mint", r.mint)
                    put("symbol", r.symbol)
                    put("targetAboveUsd", r.targetAboveUsd)
                    put("minLiquidityUsd", r.minLiquidityUsd)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_RULES, arr.toString())
            .apply()
    }

    fun loadSeals(context: Context): List<SealRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SEALS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SealRecord(
                        timestampIso = o.optString("timestampIso"),
                        wallet = o.optString("wallet"),
                        ecosystemState = o.optString("ecosystemState"),
                        totalUsd = o.optDouble("totalUsd", 0.0),
                        solPriceUsd = o.optDouble("solPriceUsd", 0.0),
                        prunedCount = o.optInt("prunedCount", 0),
                        signatureBase58 = o.optString("signatureBase58"),
                        kind = o.optString("kind", "MWA Memo Tx"),
                    )
                )
            }
        }
    }

    fun addSeal(context: Context, record: SealRecord): List<SealRecord> {
        val updated = (listOf(record) + loadSeals(context)).take(12)
        val arr = JSONArray()
        for (r in updated) {
            arr.put(
                JSONObject().apply {
                    put("timestampIso", r.timestampIso)
                    put("wallet", r.wallet)
                    put("ecosystemState", r.ecosystemState)
                    put("totalUsd", r.totalUsd)
                    put("solPriceUsd", r.solPriceUsd)
                    put("prunedCount", r.prunedCount)
                    put("signatureBase58", r.signatureBase58)
                    put("kind", r.kind)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SEALS, arr.toString())
            .apply()
        return updated
    }
}

fun formatCompactUsd(value: Double): String {
    return when {
        value >= 1_000_000_000.0 -> String.format("$%.2fB", value / 1_000_000_000.0)
        value >= 1_000_000.0 -> String.format("$%.2fM", value / 1_000_000.0)
        value >= 1_000.0 -> String.format("$%.1fK", value / 1_000.0)
        value >= 1.0 -> String.format("$%.2f", value)
        value > 0.0 -> String.format("$%.4f", value)
        else -> "$0.00"
    }
}
