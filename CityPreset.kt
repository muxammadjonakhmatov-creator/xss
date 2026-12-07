package uz.namoz.zikr.data

data class CityPreset(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double
)

object UzbekistanCities {
    val all = listOf(
        CityPreset("toshkent", "Toshkent", 41.2995, 69.2401),
        CityPreset("samarqand", "Samarqand", 39.6542, 66.9597),
        CityPreset("buxoro", "Buxoro", 39.7747, 64.4286),
        CityPreset("andijon", "Andijon", 40.7821, 72.3442),
        CityPreset("fargona", "Farg‘ona", 40.3842, 71.7843),
        CityPreset("namangan", "Namangan", 41.0011, 71.6683),
        CityPreset("qarshi", "Qarshi (Qashqadaryo)", 38.8606, 65.7891),
        CityPreset("termiz", "Termiz (Surxondaryo)", 37.2242, 67.2783),
        CityPreset("jizzax", "Jizzax", 40.1158, 67.8422),
        CityPreset("guliston", "Guliston (Sirdaryo)", 40.4897, 68.7842),
        CityPreset("navoiy", "Navoiy", 40.0844, 65.3792),
        CityPreset("urganch", "Urganch (Xorazm)", 41.5500, 60.6333),
        CityPreset("nukus", "Nukus (Qoraqalpog‘iston)", 42.4600, 59.6100),
        CityPreset("nurafshon", "Toshkent viloyati (Nurafshon)", 41.0333, 69.3417)
    )

    fun findById(id: String): CityPreset =
        all.firstOrNull { it.id == id } ?: all.first()
}
