package com.agcst.nexus.data.repository

/**
 * Deterministic safety answers. These are used when the network is down, the AI key is absent,
 * or the remote call fails, so the assistant is never a dead end.
 */
object LocalGuidance {

    fun answer(question: String): String {
        val q = question.lowercase()
        return when {
            q.contains("bleed") || q.contains("blood") -> """
                Quick guidance for severe bleeding:
                1. Press firmly on the wound with a clean cloth for at least 10 minutes.
                2. Do not lift the cloth to check. Add another layer if it soaks through.
                3. Raise the limb if you can and keep the person warm.
                4. Call 108 or 112 now if bleeding is heavy, spurting or will not stop.

                Do not remove an object that is stuck in the wound.
            """.trimIndent()

            q.contains("cpr") || q.contains("unconscious") || q.contains("not breathing") ||
                q.contains("breathing") -> """
                If someone is unresponsive:
                1. Check the scene is safe, then tap and shout.
                2. Call 112 on speaker. Check normal breathing for 10 seconds.
                3. If they are not breathing normally, push hard and fast in the centre of the chest, 100–120 times a minute, about 5 cm deep.
                4. Keep going until help arrives or the person recovers. Use an AED if available.

                This is compression-only CPR. Do not delay calling for help.
            """.trimIndent()

            q.contains("chok") -> """
                For choking:
                1. If they can cough, encourage coughing.
                2. If they cannot breathe, speak or cough, give 5 firm back blows between the shoulder blades.
                3. If still blocked, give 5 abdominal thrusts. Never do this to infants or pregnant people.
                4. Call 112 and repeat until help arrives.
                5. For an infant: 5 back slaps, then 5 chest thrusts.
            """.trimIndent()

            q.contains("burn") -> """
                For a burn:
                1. Stop the burning and remove clothing that is not stuck.
                2. Cool with running cool water for 20 minutes. No ice, butter or toothpaste.
                3. Cover loosely with a clean non-stick dressing.
                4. Call 108 for large, deep, facial, electrical or chemical burns.
                Do not burst blisters.
            """.trimIndent()

            q.contains("fire") || q.contains("smoke") -> """
                If there is a fire:
                1. Raise the alarm and get everyone out. Never go back inside.
                2. Stay low under smoke and close doors behind you.
                3. If clothes catch fire: stop, drop and roll.
                4. If trapped, seal door gaps, call 112 and signal from a window.
                Call 101 for the fire service. Do not re-enter until it is declared safe.
            """.trimIndent()

            q.contains("earthquake") || q.contains("quake") || q.contains("tremor") -> """
                During an earthquake:
                1. Drop to hands and knees.
                2. Cover your head and neck under sturdy furniture.
                3. Hold on until the shaking stops. Stay away from windows.
                4. If outdoors, move to open ground away from buildings and power lines.
                5. Afterwards, expect aftershocks. Use stairs, not lifts.
                Follow official alerts before evacuating.
            """.trimIndent()

            q.contains("flood") || q.contains("water rising") -> """
                Flood safety:
                1. Move to higher ground early. Do not wait if water is rising fast.
                2. Never walk, swim or drive through moving water.
                3. Avoid floodwater — it can carry sewage and live electricity.
                4. Switch off electricity only if the panel is safe to reach.
                Afterwards, boil or treat drinking water and avoid downed lines.
            """.trimIndent()

            q.contains("cyclone") || q.contains("storm") || q.contains("wind") -> """
                During a cyclone or severe storm:
                1. Stay indoors and away from windows.
                2. Keep listening to official updates.
                3. If the eye passes, stay inside — winds return from the opposite direction.
                4. Switch off gas and electricity if instructed.
                After the all-clear, avoid damaged buildings and live wires.
            """.trimIndent()

            q.contains("landslide") || q.contains("mudslide") -> """
                Landslide guidance:
                1. Move sideways out of the debris path, not downhill.
                2. If escape is impossible, curl into a ball and protect your head.
                3. Stay away from valleys and stream channels.
                Do not enter the area afterwards; secondary slides are common.
            """.trimIndent()

            q.contains("heat") || q.contains("sunstroke") -> """
                For suspected heatstroke:
                1. Move to shade or air conditioning and remove excess clothing.
                2. Cool rapidly with water, wet cloths and fanning.
                3. Put ice packs at the neck, armpits and groin if available.
                4. Give small sips of water only if fully alert.
                Call 112 for confusion, fainting or temperature above 40°C.
            """.trimIndent()

            q.contains("kit") || q.contains("prepare") || q.contains("supplies") -> """
                A 72-hour kit should include:
                • Water: 3 litres per person per day
                • Ready-to-eat food and a manual can opener
                • Torch, batteries, power bank and hand-crank radio
                • First-aid kit and prescriptions
                • Copies of documents in a waterproof bag
                • Cash, whistle, warm layer, hygiene items and masks
                Review it every six months.
            """.trimIndent()

            q.contains("shelter") || q.contains("safe place") -> """
                Finding shelter:
                1. Move away from the hazard first — high ground for floods, open ground for earthquakes.
                2. Prefer official relief camps, community halls and government schools.
                3. Tell someone where you are going and share your location if you can.
                4. Open the Shelters tab to search your maps app for the nearest option.
                Call 112 if you are trapped or in immediate danger.
            """.trimIndent()

            q.contains("contact") || q.contains("call") || q.contains("helpline") -> """
                Key emergency numbers in India:
                • 112 — national emergency
                • 108 — ambulance
                • 101 — fire
                • 100 — police
                • 1078 — disaster helpline
                • 1098 — child helpline
                Save your personal emergency contact in Profile so it is one tap away.
            """.trimIndent()

            else -> """
                I can help with first aid and disaster safety. Describe the situation briefly, for example:
                • "Someone is bleeding heavily"
                • "What do I do during an earthquake?"
                • "How do I build a 72-hour kit?"

                If anyone is in immediate danger, call 112 now. For medical emergencies, call 108.
            """.trimIndent()
        }
    }
}
