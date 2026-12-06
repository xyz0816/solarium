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

data class SealRecord(
    val timestampIso: String,
    val wallet: String,
    val ecosystemState: String,
    val totalUsd: Double,
    val solPriceUsd: Double,
    val prunedCount: Int,
    val signatureBase58: String,
)
