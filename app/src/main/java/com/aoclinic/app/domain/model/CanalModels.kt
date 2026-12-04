package com.aoclinic.app.domain.model

data class Canal(
    val name: String,
    val workingLengthTenths: Int? = null,
    val referencePoint: String? = null,
    val apicalSize: Int? = null,
    val taper: Int? = null,
    val obturated: Boolean = false,
    val note: String? = null
)
data class RootCanals(
    val rootName: String,
    val canals: List<Canal> = emptyList()
) {
    fun addCanal(name: String): RootCanals = copy(canals = canals + Canal(name = name))
}
data class TreatmentCanals(
    val treatmentId: String,
    val patientId: String,
    val roots: List<RootCanals> = emptyList(),
    val updatedAt: Long? = null,
    val updatedBy: String? = null
)
object CanalDefaults {
    private fun root(name: String, vararg canals: String) =
        RootCanals(name, canals.map { Canal(name = it) })
    fun rootsFor(fdi: Int): List<RootCanals> {
        val quadrant = fdi / 10
        val position = fdi % 10
        val upper = quadrant == 1 || quadrant == 2
        val lower = quadrant == 3 || quadrant == 4
        if (!upper && !lower) return emptyList()
        return when (position) {
            1, 2, 3 -> listOf(root("Root", "Main"))
            4 -> if (upper) listOf(root("Buccal", "B"), root("Palatal", "P")) else listOf(root("Root", "Main"))
            5 -> listOf(root("Root", "Main"))
            6, 7, 8 -> if (upper) {
                listOf(root("Mesiobuccal", "MB"), root("Distobuccal", "DB"), root("Palatal", "P"))
            } else {
                listOf(root("Mesial", "M-B", "M-L"), root("Distal", "D"))
            }
            else -> emptyList()
        }
    }
}
