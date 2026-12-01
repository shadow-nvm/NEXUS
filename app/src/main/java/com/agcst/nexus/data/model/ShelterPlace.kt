package com.agcst.nexus.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class ShelterCategory(@StringRes val labelRes: Int) {
    PUBLIC(R.string.shelter_public),
    MEDICAL(R.string.shelter_medical),
    SUPPLY(R.string.shelter_supply),
    SAFE_SPACE(R.string.shelter_safe_space),
}

data class ShelterPlace(
    val id: String,
    val title: String,
    val category: ShelterCategory,
    val description: String,
    val query: String,
    @DrawableRes val iconRes: Int,
)

object ShelterCatalog {
    val places: List<ShelterPlace> = listOf(
        ShelterPlace(
            id = "community_hall",
            title = "Community hall",
            category = ShelterCategory.PUBLIC,
            description = "Often opened first as a temporary shelter. Ask for the relief coordinator.",
            query = "community hall",
            iconRes = R.drawable.ic_shelter,
        ),
        ShelterPlace(
            id = "government_school",
            title = "Government school",
            category = ShelterCategory.PUBLIC,
            description = "Large campuses are commonly used as relief camps during floods and cyclones.",
            query = "government school relief camp",
            iconRes = R.drawable.ic_guide,
        ),
        ShelterPlace(
            id = "relief_camp",
            title = "Relief camp",
            category = ShelterCategory.PUBLIC,
            description = "Official camp with food, water and medical support. Follow local announcements.",
            query = "relief camp",
            iconRes = R.drawable.ic_kit,
        ),
        ShelterPlace(
            id = "hospital",
            title = "Hospital emergency department",
            category = ShelterCategory.MEDICAL,
            description = "For injuries, breathing problems, chest pain or severe bleeding.",
            query = "hospital emergency",
            iconRes = R.drawable.ic_heart,
        ),
        ShelterPlace(
            id = "pharmacy",
            title = "Pharmacy open now",
            category = ShelterCategory.MEDICAL,
            description = "Prescriptions and basic medicines. Call ahead if roads are blocked.",
            query = "pharmacy open now",
            iconRes = R.drawable.ic_kit,
        ),
        ShelterPlace(
            id = "police",
            title = "Police station",
            category = ShelterCategory.SAFE_SPACE,
            description = "Report missing people, violence or unsafe conditions.",
            query = "police station",
            iconRes = R.drawable.ic_shield,
        ),
        ShelterPlace(
            id = "fire_station",
            title = "Fire station",
            category = ShelterCategory.SAFE_SPACE,
            description = "Fire, rescue and hazardous-material support.",
            query = "fire station",
            iconRes = R.drawable.ic_fire,
        ),
        ShelterPlace(
            id = "water_point",
            title = "Water distribution point",
            category = ShelterCategory.SUPPLY,
            description = "Drinking water tankers and aid distribution often gather at main squares.",
            query = "water distribution point",
            iconRes = R.drawable.ic_water,
        ),
        ShelterPlace(
            id = "high_ground",
            title = "Higher ground",
            category = ShelterCategory.SAFE_SPACE,
            description = "For flood or tsunami risk, move to high ground with clear access routes.",
            query = "high ground viewpoint",
            iconRes = R.drawable.ic_map,
        ),
    )
}
