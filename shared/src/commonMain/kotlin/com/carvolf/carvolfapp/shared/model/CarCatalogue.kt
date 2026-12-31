package com.carvolf.carvolfapp.shared.model

data class CarMake(val name: String, val models: List<String>, val shortName: String = name)

/** Common cars in India, for the Make and Model lists. The API's Vehicle Master replaces it later. */
object CarCatalogue {
    val makes = listOf(
        CarMake("Maruti Suzuki", listOf("Alto K10", "Baleno Alpha", "Baleno Zeta", "Brezza VXi", "Brezza ZXi", "Celerio VXi", "Dzire VXi", "Dzire ZXi", "Eeco", "Ertiga VXi", "Ertiga ZXi", "Fronx Delta", "Grand Vitara", "S-Presso", "Swift LXi", "Swift VXi", "Swift ZXi", "Wagon R LXi", "Wagon R VXi"), "Maruti"),
        CarMake("Hyundai", listOf("Aura", "Creta E", "Creta SX", "Exter", "Grand i10 Nios", "i20 Asta", "i20 Sportz", "Venue S", "Venue SX", "Verna")),
        CarMake("Tata", listOf("Altroz", "Curvv", "Harrier", "Nexon", "Nexon EV", "Punch", "Punch EV", "Safari", "Tiago", "Tiago EV", "Tigor")),
        CarMake("Mahindra", listOf("Bolero", "Bolero Neo", "Scorpio Classic", "Scorpio-N", "Thar", "Thar Roxx", "XUV 3XO", "XUV400 EV", "XUV700")),
        CarMake("Honda", listOf("Amaze", "City", "City e:HEV", "Elevate", "Jazz", "WR-V")),
        CarMake("Toyota", listOf("Fortuner", "Glanza", "Innova Crysta", "Innova Hycross", "Rumion", "Urban Cruiser Hyryder", "Urban Cruiser Taisor")),
        CarMake("Kia", listOf("Carens", "Seltos", "Sonet", "Syros")),
        CarMake("Renault", listOf("Duster", "Kiger", "Kwid", "Triber")),
        CarMake("Volkswagen", listOf("Polo", "Taigun", "Vento", "Virtus")),
        CarMake("Skoda", listOf("Kushaq", "Kylaq", "Octavia", "Rapid", "Slavia")),
        CarMake("MG", listOf("Astor", "Comet EV", "Hector", "Windsor EV", "ZS EV")),
        CarMake("Nissan", listOf("Magnite", "Micra", "Sunny")),
        CarMake("Ford", listOf("Aspire", "EcoSport", "Endeavour", "Figo")),
    )

    fun models(make: String): List<String> = makes.firstOrNull { it.name == make }?.models.orEmpty()
    fun shortName(make: String): String = makes.firstOrNull { it.name == make }?.shortName ?: make

    /** "Maruti Swift VXi" for "Maruti Suzuki Swift VXi": the everyday name of a car named by its make and model. */
    fun everydayName(name: String): String =
        makes.firstOrNull { name.startsWith("${it.name} ") }?.let { it.shortName + name.removePrefix(it.name) } ?: name
}
