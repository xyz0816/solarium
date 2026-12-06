package com.solarium.data

data class PulseSpecimen(
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24h: Double,
    val role: String,
)

data class PulseData(
    val solPriceUsd: Double = 0.0,
    val solChange24h: Double = 0.0,
    val buyPressurePct: Int = 52,
    val recentTradeCount: Int = 0,
    val totalLiquidityUsd: Double = 0.0,
    val marketTemp: String = "Calm",
    val hapticPattern: String = "steady_tide",
    val hapticBpm: Int = 64,
    val specimens: List<PulseSpecimen> = emptyList(),
    val updatedAt: String = "",
)

data class FloraSpecimen(
    val mint: String,
    val symbol: String,
    val name: String,
    val amount: Double,
    val priceUsd: Double,
    val usdValue: Double,
    val change24h: Double,
    val liquidityUsd: Double,
    val category: String,
    val botanicalRole: String,
    val reason: String,
    val weight: Float,
    val planted: Boolean = false,
)

data class SpamWeed(
    val mint: String,
    val symbol: String,
    val name: String,
    val amount: Double,
    val claimedUsd: Double,
    val liquidityUsd: Double,
    val reason: String,
)

data class EcosystemData(
    val wallet: String = "",
    val isShowcase: Boolean = true,
    val totalUsd: Double = 0.0,
    val totalLiquidityUsd: Double = 0.0,
    val weightedChange24h: Double = 0.0,
    val solPriceUsd: Double = 0.0,
    val buyPressurePct: Int = 52,
    val waterLevel: Float = 0.52f,
    val waterClarity: Float = 0.85f,
    val ecosystemState: String = "Serene Balance",
    val seekerGenesisHolder: Boolean = false,
    val skrBalance: Double = 0.0,
    val verifiedCount: Int = 0,
    val plantedCount: Int = 0,
    val spamCount: Int = 0,
    val flora: List<FloraSpecimen> = emptyList(),
    val weeds: List<SpamWeed> = emptyList(),
    val sparkline7d: List<Double> = emptyList(),
    val updatedAt: String = "",
)

data class ChronoPoint(
    val timestamp: Long,
    val yearLabel: String,
    val dateLabel: String,
    val priceUsd: Double,
    val normalized: Float,
    val deltaPct: Double,
    val mood: String,
)

data class ChronoHistory(
    val coinId: String = "solana",
    val startYear: String = "2020",
    val endYear: String = "2026",
    val minPriceUsd: Double = 0.0,
    val maxPriceUsd: Double = 0.0,
    val currentPriceUsd: Double = 0.0,
    val points: List<ChronoPoint> = emptyList(),
)

data class DiscoverItem(
    val mint: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24h: Double,
    val liquidityUsd: Double,
    val category: String,
)

data class DiscoverFeed(
    val featured: List<DiscoverItem> = emptyList(),
    val trending: List<DiscoverItem> = emptyList(),
)

data class SpecimenDetail(
    val mint: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24h: Double,
    val liquidityUsd: Double,
    val volume24hUsd: Double,
    val fdvUsd: Double,
    val gtScore: Int,
    val top10HolderPct: Double,
    val holderCount: Int,
    val isHoneypot: Boolean,
    val mintRevoked: Boolean?,
    val freezeRevoked: Boolean?,
    val isRegulatedRwa: Boolean,
    val buyPressurePct: Int,
    val quote100UsdOut: Double,
    val quotePriceImpactPct: Double,
    val quoteRoute: String,
    val sparkline7d: List<Double>,
    val plainVerdict: String,
)

data class GuardianRule(
    val mint: String,
    val symbol: String,
    val targetAboveUsd: Double,
    val minLiquidityUsd: Double,
)

data class MemoTxPayload(
    val txBase64: String,
    val blockhash: String,
    val cluster: String,
)

data class SealRecord(
    val timestampIso: String,
    val wallet: String,
    val ecosystemState: String,
    val totalUsd: Double,
    val solPriceUsd: Double,
    val prunedCount: Int,
    val signatureBase58: String,
    val kind: String = "MWA Memo Tx",
)
