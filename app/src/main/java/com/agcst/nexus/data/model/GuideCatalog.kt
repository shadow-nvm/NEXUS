package com.agcst.nexus.data.model

import com.agcst.nexus.R

/**
 * Offline-first content. Every guide is bundled with the APK so it remains available with no
 * connectivity. Content follows common Red Cross / NDMA guidance and is deliberately cautious.
 */
object GuideCatalog {

    private val n112 = EmergencyNumber(R.string.national_emergency, "112")
    private val n108 = EmergencyNumber(R.string.ambulance, "108")
    private val n101 = EmergencyNumber(R.string.fire_service, "101")
    private val n100 = EmergencyNumber(R.string.police, "100")
    private val n1078 = EmergencyNumber(R.string.disaster_helpline, "1078")

    val topics: List<GuideTopic> = listOf(
        GuideTopic(
            id = "severe_bleeding",
            title = "Severe bleeding",
            category = GuideCategory.FIRST_AID,
            summary = "Stop the bleed, protect the wound and get help fast.",
            iconRes = R.drawable.ic_heart,
            before = listOf(
                "Keep nitrile gloves and sterile dressings in your kit.",
                "Know where the nearest hospital is.",
            ),
            during = listOf(
                "Apply firm, direct pressure with a clean cloth for at least 10 minutes.",
                "Do not lift the cloth to check. Add another layer if it soaks through.",
                "Raise the injured limb if no fracture is suspected.",
                "Call 108 or 112 for heavy, spurting or uncontrolled bleeding.",
            ),
            after = listOf(
                "Keep the wound covered and the person warm.",
                "Watch for pale skin, confusion or rapid breathing and call for help.",
                "Clean minor wounds with clean water and ask a clinician about tetanus.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "cpr",
            title = "CPR and an unresponsive person",
            category = GuideCategory.FIRST_AID,
            summary = "Compression-only CPR until professional help arrives.",
            iconRes = R.drawable.ic_heart,
            before = listOf(
                "Learn compression-only CPR before you need it.",
                "Check that the scene is safe before approaching.",
            ),
            during = listOf(
                "Tap and shout. If there is no response, call 112 on speaker.",
                "Check normal breathing for 10 seconds. If not breathing normally, start compressions.",
                "Push hard and fast in the centre of the chest, 100–120 per minute, about 5 cm deep.",
                "Continue until help arrives or the person recovers. Use an AED if one is available.",
            ),
            after = listOf(
                "Keep the person still and warm.",
                "Tell responders what happened and for how long CPR was performed.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "burns",
            title = "Burns",
            category = GuideCategory.FIRST_AID,
            summary = "Cool the burn with water — never ice, butter or toothpaste.",
            iconRes = R.drawable.ic_fire,
            before = listOf(
                "Keep a burns dressing in the first-aid kit.",
                "Store hot liquids away from table edges and children.",
            ),
            during = listOf(
                "Stop the burning: remove the heat source and clothing that is not stuck.",
                "Cool with running cool water for 20 minutes.",
                "Cover loosely with a clean, non-stick dressing.",
                "Call 108 for large, deep, facial, electrical or chemical burns.",
            ),
            after = listOf(
                "Do not burst blisters.",
                "Watch for infection, increasing pain or fever and seek medical care.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "choking",
            title = "Choking",
            category = GuideCategory.FIRST_AID,
            summary = "Back blows first, then abdominal thrusts if the airway stays blocked.",
            iconRes = R.drawable.ic_alert_circle,
            before = listOf(
                "Cut food small for young children and supervise mealtimes.",
                "Learn the difference between coughing and a blocked airway.",
            ),
            during = listOf(
                "If the person can cough, encourage coughing and stay with them.",
                "If they cannot breathe, speak or cough, give 5 firm back blows between the shoulder blades.",
                "If not cleared, give 5 abdominal thrusts. Never use them on infants or pregnant people.",
                "Call 112 and continue alternating until help arrives.",
                "For an infant, use 5 back slaps and 5 chest thrusts.",
            ),
            after = listOf(
                "Anyone who received abdominal thrusts should be checked by a clinician.",
                "Watch for ongoing cough, difficulty swallowing or breathing.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "fracture",
            title = "Fractures and sprains",
            category = GuideCategory.FIRST_AID,
            summary = "Immobilise, support and get the injury assessed.",
            iconRes = R.drawable.ic_shield,
            before = listOf(
                "Carry a compact splint or use a rolled magazine and cloth.",
                "Keep an instant cold pack in the kit.",
            ),
            during = listOf(
                "Keep the limb still. Do not try to straighten a deformity.",
                "Support with a padded splint above and below the injury.",
                "Apply a cold pack for 15 minutes, wrapped in cloth.",
                "Call 108 for open, deformed, numb or severely painful injuries.",
            ),
            after = listOf(
                "Rest and elevate if comfortable.",
                "Seek an X-ray and medical advice.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "heatstroke",
            title = "Heatstroke",
            category = GuideCategory.FIRST_AID,
            summary = "Cool immediately — heatstroke is a medical emergency.",
            iconRes = R.drawable.ic_alert_circle,
            before = listOf(
                "Avoid outdoor work during the hottest hours.",
                "Drink water regularly, even before you feel thirsty.",
            ),
            during = listOf(
                "Move to shade or air conditioning and remove excess clothing.",
                "Cool rapidly with cool water, wet cloths and fanning. Place ice packs at the neck, armpits and groin.",
                "Give small sips of water only if the person is fully alert. Never force fluids.",
                "Call 112 for confusion, fainting, hot dry skin or temperature above 40°C.",
            ),
            after = listOf(
                "Keep resting and monitor for recurrence.",
                "Seek medical review after any suspected heatstroke.",
            ),
            numbers = listOf(n112, n108),
        ),
        GuideTopic(
            id = "earthquake",
            title = "Earthquake",
            category = GuideCategory.DISASTER,
            summary = "Drop, cover and hold on — then evacuate carefully.",
            iconRes = R.drawable.ic_alert_circle,
            before = listOf(
                "Secure tall furniture, shelves and water heaters to the wall.",
                "Practise drop, cover and hold on with everyone at home.",
                "Keep shoes, a torch and ID beside your bed.",
            ),
            during = listOf(
                "Drop to hands and knees, cover your head and neck under sturdy furniture, and hold on.",
                "Stay away from windows, mirrors and exterior walls. Do not run outside while the ground shakes.",
                "If in bed, stay there and cover your head with a pillow.",
                "If outdoors, move to open ground away from buildings and power lines.",
            ),
            after = listOf(
                "Expect aftershocks. Check for injuries and gas leaks.",
                "Use stairs, never lifts. Follow official alerts and evacuate if instructed.",
            ),
            numbers = listOf(n112, n108, n1078),
        ),
        GuideTopic(
            id = "flood",
            title = "Flood",
            category = GuideCategory.DISASTER,
            summary = "Move to higher ground early. Never enter moving water.",
            iconRes = R.drawable.ic_water,
            before = listOf(
                "Know your evacuation route and nearest higher ground.",
                "Move documents and valuables above expected flood level.",
                "Never store fuel or chemicals where water can reach them.",
            ),
            during = listOf(
                "Move to higher ground early. Do not wait if water is rising fast.",
                "Never walk, swim or drive through moving water.",
                "Avoid contact with floodwater — it can carry sewage and live electricity.",
                "Switch off electricity only if the panel is safe to reach.",
            ),
            after = listOf(
                "Boil or treat drinking water until officials declare it safe.",
                "Photograph damage, clean and disinfect, and watch for mould.",
                "Stay away from downed power lines and weakened roads.",
            ),
            numbers = listOf(n112, n108, n1078),
        ),
        GuideTopic(
            id = "fire",
            title = "Fire at home",
            category = GuideCategory.DISASTER,
            summary = "Get out, stay out and call the fire service.",
            iconRes = R.drawable.ic_fire,
            before = listOf(
                "Test smoke alarms monthly and keep a fire extinguisher near the kitchen.",
                "Agree two ways out of every room and a meeting point outside.",
            ),
            during = listOf(
                "Raise the alarm and get everyone out. Never go back inside.",
                "Stay low under smoke and close doors behind you.",
                "If clothes catch fire: stop, drop and roll.",
                "If trapped, seal door gaps with cloth, call 112 and signal from a window.",
            ),
            after = listOf(
                "Call 101. Do not re-enter until firefighters declare it safe.",
                "Watch for smoke inhalation and seek medical help.",
            ),
            numbers = listOf(n112, n101, n108),
        ),
        GuideTopic(
            id = "cyclone",
            title = "Cyclone or severe storm",
            category = GuideCategory.DISASTER,
            summary = "Shelter from wind and wait for the official all-clear.",
            iconRes = R.drawable.ic_alerts,
            before = listOf(
                "Trim loose branches and secure roofs, windows and outdoor items.",
                "Charge phones and store water and food for 72 hours.",
                "Identify your nearest cyclone shelter.",
            ),
            during = listOf(
                "Stay indoors and away from windows. Keep listening to official updates.",
                "If the eye passes, do not go outside — winds return from the opposite direction.",
                "Switch off gas and electricity if instructed to do so.",
            ),
            after = listOf(
                "Avoid damaged buildings and live wires.",
                "Boil water and report broken power lines.",
            ),
            numbers = listOf(n112, n1078, n101),
        ),
        GuideTopic(
            id = "landslide",
            title = "Landslide",
            category = GuideCategory.DISASTER,
            summary = "Move sideways out of the debris path, not downhill.",
            iconRes = R.drawable.ic_shelter,
            before = listOf(
                "After heavy rain, watch for new cracks, tilted trees or unusual rumbling.",
                "Know safe routes to higher, stable ground.",
            ),
            during = listOf(
                "Move away from the debris path — go sideways, not downhill.",
                "If escape is impossible, curl into a tight ball and protect your head.",
                "Stay away from valleys and stream channels.",
            ),
            after = listOf(
                "Stay out of the area; secondary slides are common.",
                "Report trapped people to rescue teams. Do not dig on unstable ground.",
            ),
            numbers = listOf(n112, n1078, n108),
        ),
        GuideTopic(
            id = "kit",
            title = "Build a 72-hour kit",
            category = GuideCategory.PREPAREDNESS,
            summary = "Three days of supplies for every person and pet.",
            iconRes = R.drawable.ic_kit,
            before = listOf(
                "Aim for 72 hours of supplies for every person and pet.",
                "Review and refresh the kit every six months.",
            ),
            during = listOf(
                "Water: 3 litres per person per day.",
                "Food that needs no cooking, plus a manual can opener.",
                "Torch, batteries, power bank and a hand-crank radio.",
                "First-aid kit, prescriptions and copies of documents in a waterproof bag.",
                "Cash, whistle, warm layer, hygiene items, masks and a local paper map.",
            ),
            after = listOf(
                "Replace used items and check expiry dates.",
                "Keep the kit where everyone can reach it.",
            ),
            numbers = listOf(n112, n1078),
        ),
        GuideTopic(
            id = "plan",
            title = "Make a family emergency plan",
            category = GuideCategory.PREPAREDNESS,
            summary = "Agree meeting points, contacts and routes before you need them.",
            iconRes = R.drawable.ic_phone,
            before = listOf(
                "Agree a meeting point and an out-of-area contact.",
                "Save emergency numbers and make sure children know 112.",
                "Plan routes from home, school and work.",
            ),
            during = listOf(
                "Follow the plan, stay together and send a short status message to your out-of-area contact.",
                "Keep calls short to leave the network free for responders.",
            ),
            after = listOf(
                "Check on neighbours and vulnerable people.",
                "Update the plan with what worked and what did not.",
            ),
            numbers = listOf(n112),
        ),
        GuideTopic(
            id = "power_outage",
            title = "Power outage",
            category = GuideCategory.PREPAREDNESS,
            summary = "Light safely, protect food and avoid carbon monoxide.",
            iconRes = R.drawable.ic_flashlight,
            before = listOf(
                "Keep torches, batteries, power banks and a battery radio ready.",
                "Keep the fridge and freezer closed to preserve food.",
            ),
            during = listOf(
                "Use torches, not candles.",
                "Unplug sensitive electronics and leave one light switched on.",
                "Never run a generator indoors, in a garage or near windows.",
            ),
            after = listOf(
                "Discard food that stayed above 4°C for more than two hours.",
                "Check on vulnerable neighbours.",
            ),
            numbers = listOf(n112, n101),
        ),
    )

    fun topic(id: String?): GuideTopic? = topics.firstOrNull { it.id == id }

    val total: Int
        get() = topics.size
}
