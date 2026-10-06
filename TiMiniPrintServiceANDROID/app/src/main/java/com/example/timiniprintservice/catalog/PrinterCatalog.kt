package com.example.timiniprintservice.catalog

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStreamReader

data class DetectionRule(
    val name: String,
    val exactNames: List<String>,
    val prefixes: List<String>,
    val macSuffixes: List<String>
)

data class PrinterModel(
    val modelKey: String,
    val profileKey: String,
    val displayName: String,
    val protocolOverride: String?,
    val detections: List<DetectionRule>
)

data class PrinterProfile(
    val profileKey: String,
    val devDpi: Int = 203,
    val useSpp: Boolean = false,
    val protocolFamily: String = "v5g",
    val encoding: String = "bw1",
    val chunkSize: Int = 180,
    val delayMs: Int = 10,
    val postPrintFeedCount: Int = 2,
    val printheadWidthPx: Int = 384,
    val defaultEnergy: Int = 9500
)

data class DetectedPrinter(
    val name: String,
    val address: String,
    val model: PrinterModel,
    val profile: PrinterProfile,
    val isBle: Boolean
)

class PrinterCatalog private constructor(
    private val profiles: Map<String, PrinterProfile>,
    private val models: List<PrinterModel>
) {

    fun getProfile(profileKey: String): PrinterProfile {
        return profiles[profileKey] ?: DEFAULT_PROFILE
    }

    fun getModel(modelKey: String): PrinterModel? {
        return models.find { it.modelKey.equals(modelKey, ignoreCase = true) }
    }

    fun getAllModels(): List<PrinterModel> = models

    fun isCompatiblePrinter(name: String?, address: String?): Boolean {
        return detectStrict(name, address) != null
    }

    fun detectStrict(name: String?, address: String?): DetectedPrinter? {
        val cleanName = name?.trim() ?: return null
        if (cleanName.isBlank()) return null
        val cleanAddress = address?.trim() ?: ""
        val foldedName = cleanName.replace("\\s+".toRegex(), "").uppercase()
        val normalizedMac = cleanAddress.replace("[^0-9A-Fa-f]".toRegex(), "").uppercase()

        // 1. Try exact name match from catalog
        for (model in models) {
            for (detection in model.detections) {
                for (exact in detection.exactNames) {
                    val foldedExact = exact.replace("\\s+".toRegex(), "").uppercase()
                    if (foldedName == foldedExact) {
                        if (detection.macSuffixes.isNotEmpty()) {
                            if (detection.macSuffixes.any { normalizedMac.endsWith(it.uppercase()) }) {
                                return resolveDetected(cleanName, cleanAddress, model, detection.name)
                            }
                        } else {
                            return resolveDetected(cleanName, cleanAddress, model, detection.name)
                        }
                    }
                }
            }
        }

        // 2. Try prefix match from catalog
        val candidateMatches = mutableListOf<Pair<PrinterModel, DetectionRule>>()
        for (model in models) {
            for (detection in model.detections) {
                for (prefix in detection.prefixes) {
                    val foldedPrefix = prefix.replace("\\s+".toRegex(), "").uppercase()
                    if (foldedName.startsWith(foldedPrefix)) {
                        if (detection.macSuffixes.isEmpty() || detection.macSuffixes.any { normalizedMac.endsWith(it.uppercase()) }) {
                            candidateMatches.add(model to detection)
                        }
                    }
                }
            }
        }

        if (candidateMatches.isNotEmpty()) {
            val best = candidateMatches.maxByOrNull { (_, det) ->
                det.prefixes.maxOfOrNull { it.length } ?: 0
            }!!
            return resolveDetected(cleanName, cleanAddress, best.first, best.second.name)
        }

        // 3. Known thermal printer brand name keywords
        val matchedModel: PrinterModel? = when {
            foldedName.contains("CAT") || foldedName.contains("C9") || foldedName.contains("C13") || foldedName.contains("C15") ||
            foldedName.contains("C17") || foldedName.contains("C19") || foldedName.contains("C20") || foldedName.contains("X5") ||
            foldedName.contains("X6") || foldedName.contains("X7") || foldedName.contains("X8") || foldedName.contains("MX0") || foldedName.contains("MX1") -> {
                PrinterModel("v5g_cat", "v5g_small_203", cleanName, "v5g", emptyList())
            }
            foldedName.contains("FUN") || foldedName.contains("WALK") || foldedName.contains("IPRINT") || foldedName.contains("LX-D") -> {
                PrinterModel("funny_lx", "funny_lx_384", cleanName, "funny_lx", emptyList())
            }
            foldedName.contains("PHOMEMO") || foldedName.contains("T02") || foldedName.contains("M02") || foldedName.contains("M110") || foldedName.contains("M220") -> {
                PrinterModel("phomemo", "phomemo_t02", cleanName, "phomemo_esc", emptyList())
            }
            foldedName.contains("NIIMBOT") || foldedName.contains("D11") || foldedName.contains("D110") || foldedName.contains("B21") -> {
                PrinterModel("niimbot", "niimbot_d11", cleanName, "niimbot", emptyList())
            }
            foldedName.contains("LUCK") || foldedName.contains("JINGLE") || foldedName.contains("PPA2") || foldedName.contains("PERIPAGE") -> {
                PrinterModel("luck_a2", "luck_a2", cleanName, "luck_normal", emptyList())
            }
            foldedName.contains("TINY") || foldedName.contains("15P3") || foldedName.contains("WQ02") -> {
                PrinterModel("tiny_generic", "15p3", cleanName, "tiny", emptyList())
            }
            foldedName.contains("PRINTER") || foldedName.contains("THERMAL") || foldedName.contains("RECEIPT") || foldedName.contains("MTP-") || foldedName.contains("POS-") -> {
                PrinterModel("generic_thermal", "generic_escpos", cleanName, "esc_pos", emptyList())
            }
            else -> null
        }

        if (matchedModel != null) {
            val profile = profiles[matchedModel.profileKey] ?: DEFAULT_PROFILE.copy(
                protocolFamily = matchedModel.protocolOverride ?: DEFAULT_PROFILE.protocolFamily
            )
            return DetectedPrinter(
                name = cleanName,
                address = cleanAddress,
                model = matchedModel,
                profile = profile,
                isBle = !profile.useSpp
            )
        }

        return null
    }

    fun detect(name: String?, address: String?): DetectedPrinter {
        val strict = detectStrict(name, address)
        if (strict != null) return strict

        val cleanName = name?.trim() ?: "Unknown Printer"
        val cleanAddress = address?.trim() ?: ""
        val fallbackModel = PrinterModel("generic_escpos", "generic_escpos", cleanName, "esc_pos", emptyList())
        val profile = profiles[fallbackModel.profileKey] ?: DEFAULT_PROFILE
        return DetectedPrinter(
            name = cleanName,
            address = cleanAddress,
            model = fallbackModel,
            profile = profile,
            isBle = !profile.useSpp
        )
    }

    private fun resolveDetected(
        deviceName: String,
        address: String,
        model: PrinterModel,
        detectedDisplayName: String
    ): DetectedPrinter {
        val profile = profiles[model.profileKey] ?: DEFAULT_PROFILE
        val effectiveFamily = model.protocolOverride ?: profile.protocolFamily
        val resolvedProfile = if (effectiveFamily != profile.protocolFamily) {
            profile.copy(protocolFamily = effectiveFamily)
        } else {
            profile
        }

        val resolvedModel = model.copy(displayName = detectedDisplayName)
        return DetectedPrinter(
            name = deviceName,
            address = address,
            model = resolvedModel,
            profile = resolvedProfile,
            isBle = !resolvedProfile.useSpp
        )
    }

    companion object {
        val DEFAULT_PROFILE = PrinterProfile(
            profileKey = "default",
            devDpi = 203,
            useSpp = false,
            protocolFamily = "v5g",
            encoding = "bw1",
            chunkSize = 180,
            delayMs = 15,
            postPrintFeedCount = 2,
            printheadWidthPx = 384
        )

        @Volatile
        private var instance: PrinterCatalog? = null

        fun getInstance(context: Context): PrinterCatalog {
            return instance ?: synchronized(this) {
                instance ?: loadFromAssets(context.applicationContext).also { instance = it }
            }
        }

        private fun loadFromAssets(context: Context): PrinterCatalog {
            val profilesMap = mutableMapOf<String, PrinterProfile>()
            val modelsList = mutableListOf<PrinterModel>()

            try {
                // 1. Load Profiles
                context.assets.open("printer_profiles.json").use { stream ->
                    val text = InputStreamReader(stream).readText()
                    val jsonArray = JSONArray(text)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val key = obj.getString("profile_key")
                        val dpi = obj.optInt("dev_dpi", 203)
                        val useSpp = obj.optBoolean("use_spp", false)
                        val postFeed = obj.optInt("post_print_feed_count", 2)

                        var protocolFamily = "v5g"
                        if (obj.has("protocol_default")) {
                            val protoObj = obj.getJSONObject("protocol_default")
                            protocolFamily = protoObj.optString("type", "v5g")
                        }

                        var encoding = "bw1"
                        if (obj.has("default_image_pipeline")) {
                            val pipeObj = obj.getJSONObject("default_image_pipeline")
                            encoding = pipeObj.optString("encoding", "bw1")
                        }

                        var chunkSize = 180
                        var delayMs = 15
                        if (obj.has("stream")) {
                            val streamObj = obj.getJSONObject("stream")
                            chunkSize = streamObj.optInt("chunk_size", 180)
                            delayMs = streamObj.optInt("delay_ms", 15)
                        }

                        // Determine printhead width: A4 models have 800-960 dots, 80mm has 576 dots, 58mm has 384 dots
                        val widthPx = when {
                            key.contains("a4") || key.contains("a80") -> 800
                            key.contains("80") || key.contains("m220") -> 576
                            else -> 384
                        }

                        var defaultEnergy = 9500
                        if (obj.has("print_defaults")) {
                            val defaultsObj = obj.getJSONObject("print_defaults")
                            if (defaultsObj.has("energy")) {
                                val energyObj = defaultsObj.getJSONObject("energy")
                                val imageObj = energyObj.optJSONObject("image") ?: energyObj.optJSONObject("text")
                                if (imageObj != null) {
                                    defaultEnergy = imageObj.optInt("high", imageObj.optInt("middle", 9500))
                                }
                            }
                        }

                        profilesMap[key] = PrinterProfile(
                            profileKey = key,
                            devDpi = dpi,
                            useSpp = useSpp,
                            protocolFamily = protocolFamily,
                            encoding = encoding,
                            chunkSize = chunkSize,
                            delayMs = delayMs,
                            postPrintFeedCount = postFeed,
                            printheadWidthPx = widthPx,
                            defaultEnergy = defaultEnergy
                        )
                    }
                }

                // 2. Load Models
                context.assets.open("printer_models.json").use { stream ->
                    val text = InputStreamReader(stream).readText()
                    val jsonArray = JSONArray(text)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val modelKey = obj.getString("model_key")
                        val profileKey = obj.getString("profile_key")
                        var protoOverride: String? = null
                        if (obj.has("protocol_override")) {
                            val type = obj.getJSONObject("protocol_override").optString("type", "")
                            if (type.isNotEmpty()) protoOverride = type
                        }

                        val detectionsArray = obj.optJSONArray("detections")
                        val rules = mutableListOf<DetectionRule>()
                        var primaryName = modelKey

                        if (detectionsArray != null) {
                            for (j in 0 until detectionsArray.length()) {
                                val detObj = detectionsArray.getJSONObject(j)
                                val name = detObj.getString("name")
                                if (j == 0) primaryName = name
                                val innerDet = detObj.optJSONObject("detection")
                                val exactNames = mutableListOf<String>()
                                val prefixes = mutableListOf<String>()
                                val macSuffixes = mutableListOf<String>()

                                if (innerDet != null) {
                                    val exactArr = innerDet.optJSONArray("exact_names")
                                    if (exactArr != null) {
                                        for (k in 0 until exactArr.length()) exactNames.add(exactArr.getString(k))
                                    }
                                    val prefixArr = innerDet.optJSONArray("prefixes")
                                    if (prefixArr != null) {
                                        for (k in 0 until prefixArr.length()) prefixes.add(prefixArr.getString(k))
                                    }
                                    val macArr = innerDet.optJSONArray("mac_suffixes")
                                    if (macArr != null) {
                                        for (k in 0 until macArr.length()) macSuffixes.add(macArr.getString(k))
                                    }
                                }

                                rules.add(DetectionRule(name, exactNames, prefixes, macSuffixes))
                            }
                        }

                        modelsList.add(
                            PrinterModel(
                                modelKey = modelKey,
                                profileKey = profileKey,
                                displayName = primaryName,
                                protocolOverride = protoOverride,
                                detections = rules
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            return PrinterCatalog(profilesMap, modelsList)
        }
    }
}
