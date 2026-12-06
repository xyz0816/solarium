package com.solarium.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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

    suspend fun getEcosystem(walletOrShowcase: String): EcosystemData {
        val safe = walletOrShowcase.ifBlank { "showcase" }
        val j = fetchJson("/api/ecosystem/$safe")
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
}

object SolariumPrefs {
    private const val PREFS = "solarium_store"
    private const val KEY_SEALS = "seals_json"
    private const val KEY_PRUNED = "pruned_mints"
    private const val KEY_WIDGET_STATE = "widget_state"
    private const val KEY_WIDGET_USD = "widget_usd"
    private const val KEY_WIDGET_SOL = "widget_sol"
    private const val KEY_WIDGET_DELTA = "widget_delta"
    private const val KEY_WIDGET_WEEDS = "widget_weeds"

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
            "usd" to (p.getString(KEY_WIDGET_USD, "$1.49M") ?: "$1.49M"),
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
