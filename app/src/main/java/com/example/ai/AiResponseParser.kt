package com.example.ai

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class AiResponseParser {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun parseGeneratedRoutine(json: String): Result<GeneratedRoutineResponse> = runCatching {
        val adapter = moshi.adapter(GeneratedRoutineResponse::class.java)
        adapter.fromJson(json) ?: error("Empty GeneratedRoutineResponse JSON")
    }

    fun parseAdjustedRoutine(json: String): Result<AdjustedRoutineResponse> = runCatching {
        val adapter = moshi.adapter(AdjustedRoutineResponse::class.java)
        adapter.fromJson(json) ?: error("Empty AdjustedRoutineResponse JSON")
    }

    fun parseMinimumRoutine(json: String): Result<MinimumRoutineResponse> = runCatching {
        val adapter = moshi.adapter(MinimumRoutineResponse::class.java)
        adapter.fromJson(json) ?: error("Empty MinimumRoutineResponse JSON")
    }

    fun parseSimulatedRoutine(json: String): Result<SimulatedRoutineResponse> = runCatching {
        val adapter = moshi.adapter(SimulatedRoutineResponse::class.java)
        adapter.fromJson(json) ?: error("Empty SimulatedRoutineResponse JSON")
    }

    fun parseSmartSwap(json: String): Result<SmartSwapResponse> = runCatching {
        val adapter = moshi.adapter(SmartSwapResponse::class.java)
        adapter.fromJson(json) ?: error("Empty SmartSwapResponse JSON")
    }

    fun parseRoutineDnaAdvice(json: String): Result<RoutineDnaAdviceResponse> = runCatching {
        val adapter = moshi.adapter(RoutineDnaAdviceResponse::class.java)
        adapter.fromJson(json) ?: error("Empty RoutineDnaAdviceResponse JSON")
    }

    fun parsePriorityRescue(json: String): Result<PriorityRescueResponse> = runCatching {
        val adapter = moshi.adapter(PriorityRescueResponse::class.java)
        adapter.fromJson(json) ?: error("Empty PriorityRescueResponse JSON")
    }

    fun parseWhatToDo(json: String): Result<WhatToDoResponse> = runCatching {
        val adapter = moshi.adapter(WhatToDoResponse::class.java)
        adapter.fromJson(json) ?: error("Empty WhatToDoResponse JSON")
    }

    fun parseBreakActivity(json: String): Result<BreakActivitySuggestionResponse> = runCatching {
        val adapter = moshi.adapter(BreakActivitySuggestionResponse::class.java)
        adapter.fromJson(json) ?: error("Empty BreakActivitySuggestionResponse JSON")
    }

    fun parseSketchPrompt(json: String): Result<SketchPromptResponse> = runCatching {
        val adapter = moshi.adapter(SketchPromptResponse::class.java)
        adapter.fromJson(json) ?: error("Empty SketchPromptResponse JSON")
    }

    fun parseDiscoverItem(json: String): Result<DiscoverItemResponse> = runCatching {
        val adapter = moshi.adapter(DiscoverItemResponse::class.java)
        adapter.fromJson(json) ?: error("Empty DiscoverItemResponse JSON")
    }

    fun parseDareItem(json: String): Result<DareItemResponse> = runCatching {
        val adapter = moshi.adapter(DareItemResponse::class.java)
        adapter.fromJson(json) ?: error("Empty DareItemResponse JSON")
    }

    fun <T> toJson(value: T, clazz: Class<T>): String {
        return moshi.adapter(clazz).toJson(value)
    }
}
