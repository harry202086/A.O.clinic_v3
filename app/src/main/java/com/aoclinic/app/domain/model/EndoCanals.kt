package com.aoclinic.app.domain.model

import kotlin.math.roundToInt

object EndoCanals {
    val families = setOf("endo_rct", "endo_retreat", "endo_apexification", "endo_apexogenesis", "endo_revasc", "endo_emergency")

    fun applies(familyId: String): Boolean = familyId in families

    fun toothOf(t: Treatment): Int? = t.teeth.firstOrNull()

    fun build(saved: TreatmentCanals?, tooth: Int?): List<RootCanals> {
        if (saved != null && saved.roots.isNotEmpty()) return saved.roots
        return tooth?.let { CanalDefaults.rootsFor(it) } ?: emptyList()
    }

    fun setLength(roots: List<RootCanals>, rootName: String, canalName: String, tenths: Int?): List<RootCanals> =
        edit(roots, rootName, canalName) { it.copy(workingLengthTenths = tenths) }

    fun setApicalSize(roots: List<RootCanals>, rootName: String, canalName: String, size: Int?): List<RootCanals> =
        edit(roots, rootName, canalName) { it.copy(apicalSize = size) }

    fun setTaper(roots: List<RootCanals>, rootName: String, canalName: String, taper: Int?): List<RootCanals> =
        edit(roots, rootName, canalName) { it.copy(taper = taper) }

    fun setReferencePoint(roots: List<RootCanals>, rootName: String, canalName: String, value: String?): List<RootCanals> =
        edit(roots, rootName, canalName) { it.copy(referencePoint = value?.trim()?.takeIf { v -> v.isNotEmpty() }) }

    fun addCanal(roots: List<RootCanals>, rootName: String, canalName: String = ""): List<RootCanals> =
        roots.map { r ->
            if (r.rootName != rootName) r
            else {
                val name = if (canalName.isNotBlank()) canalName else "Extra " + (r.canals.size + 1)
                r.addCanal(name)
            }
        }

    fun masterConeLabel(apicalSize: Int?, taper: Int?): String {
        if (apicalSize == null || taper == null) return ""
        val taperStr = if (taper < 10) "0$taper" else taper.toString()
        return "$apicalSize / $taperStr"
    }

    fun toggleObturated(roots: List<RootCanals>, rootName: String, canalName: String): List<RootCanals> =
        edit(roots, rootName, canalName) { it.copy(obturated = !it.obturated) }

    private fun edit(roots: List<RootCanals>, rootName: String, canalName: String, f: (Canal) -> Canal): List<RootCanals> =
        roots.map { r ->
            if (r.rootName != rootName) r
            else r.copy(canals = r.canals.map { c -> if (c.name == canalName) f(c) else c })
        }

    fun lengthLabel(tenths: Int?): String = if (tenths == null) "" else (tenths / 10).toString() + "." + (tenths % 10)

    fun parseLength(text: String?): Int? {
        val v = text?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: return null
        if (v <= 0 || v > 60) return null
        return (v * 10).roundToInt()
    }

    fun parseWhole(text: String?, min: Int, max: Int): Int? {
        val v = text?.trim()?.toIntOrNull() ?: return null
        if (v < min || v > max) return null
        return v
    }
}
