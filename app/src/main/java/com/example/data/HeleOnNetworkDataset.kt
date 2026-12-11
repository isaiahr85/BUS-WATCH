package com.example.data

object HeleOnNetworkDataset {

    // Official Hele-On Hubs, Park-and-Rides, and Major Stops across Hawaiʻi Island
    // Correlated with County of Hawaiʻi Mass Transit Agency (heleonbus.hawaiicounty.gov)
    val stops: List<BusStop> = listOf(
        // EAST HAWAIʻI
        BusStop("HLO-001", "STOP-1001", "Moʻoheau Bus Terminal", "Moʻoheau Hub", CorridorSector.EAST, 19.7241, -155.0868, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-2", "R-10", "R-11", "R-40", "R-60", "R-80", "R-101"), corridorRoad = "329 Kamehameha Ave, Hilo", safetyNote = "Main sheltered Hilo transfer terminal; watch Bayfront crossings."),
        BusStop("HLO-002", "STOP-1002", "Prince Kūhiō Plaza (Macy's)", "Prince Kūhiō", CorridorSector.EAST, 19.6989, -155.0649, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10", "R-11", "R-40", "R-101"), corridorRoad = "Ohuohu St / Hwy 11, Hilo", safetyNote = "Covered plaza hub with Park & Ride access."),
        BusStop("HLO-003", "STOP-1015", "UH Hilo / Puainako St", "UH Hilo", CorridorSector.EAST, 19.7018, -155.0794, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-2", "R-10", "R-11", "R-101"), corridorRoad = "W. Kāwili St, Hilo", safetyNote = "Heavy student boarding wave 07:30–09:00 & 14:30–16:30."),
        BusStop("HLO-004", "STOP-1028", "Keaukaha / Banyan Drive", "Keaukaha", CorridorSector.EAST, 19.7385, -155.0398, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-101"), corridorRoad = "Kalanianaʻole Ave, Hilo", safetyNote = "Coastal trade rain showers; use marked crosswalks."),
        BusStop("HLO-005", "STOP-1020", "Hilo International Airport (ITO)", "Hilo Airport", CorridorSector.EAST, 19.7203, -155.0485, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-101"), corridorRoad = "2450 Kekuanaoa St, Hilo", safetyNote = "Terminal baggage claim curbside stop; 5 carry-on limit."),
        BusStop("PUN-010", "STOP-2001", "Keaʻau Shopping Ctr (Old Volcano Rd)", "Keaʻau Hub", CorridorSector.EAST, 19.6224, -155.0405, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10", "R-11", "R-40"), corridorRoad = "Old Volcano Rd @ Milo St", safetyNote = "Major Puna transfer gateway; avoid Hwy 130 shoulder waiting."),
        BusStop("PUN-011", "STOP-2012", "Orchidland Dr @ Hwy 130", "Orchidland", CorridorSector.EAST, 19.5608, -155.0086, isHub = false, isParkAndRide = false, hasShelter = false, isAdaAccessible = false, hasBikeRack = true, transferRouteIds = listOf("R-40"), corridorRoad = "Hwy 130 @ Orchidland Dr", safetyNote = "Active HDOT roundabout construction; wear hi-vis at dusk."),
        BusStop("PUN-012", "STOP-2018", "Ainaloa Blvd / Hwy 130", "Ainaloa", CorridorSector.EAST, 19.5261, -154.9912, isHub = false, isParkAndRide = false, hasShelter = false, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-40"), corridorRoad = "Hwy 130 @ Ainaloa Blvd", safetyNote = "Wait behind guardrail well clear of highway traffic."),
        BusStop("PUN-013", "STOP-2025", "Puna Kai Shopping Center", "Pāhoa Hub", CorridorSector.EAST, 19.4959, -154.9462, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-40"), corridorRoad = "15-2714 Pāhoa Village Rd", safetyNote = "Lower Puna regional hub; sheltered walkways & restrooms nearby."),
        BusStop("PUN-014", "STOP-2031", "Mountain View Village (Post Office)", "Mountain View", CorridorSector.EAST, 19.5553, -155.1095, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10", "R-11"), corridorRoad = "Hwy 11, Mountain View", safetyNote = "Frequent upland rain and low visibility fog."),
        BusStop("VOL-020", "STOP-2040", "Volcano Village (Cooper Center)", "Volcano Vlg", CorridorSector.EAST, 19.4308, -155.2361, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10", "R-11"), corridorRoad = "Wright Rd / Hwy 11", safetyNote = "Cool upland rain & SO₂ vog shifts; bring warm rain layer."),
        BusStop("VOL-021", "STOP-2042", "Hawaiʻi Volcanoes National Park", "HVNP Visitor", CorridorSector.EAST, 19.4297, -155.2564, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10", "R-11"), corridorRoad = "Crater Rim Dr, HVNP", safetyNote = "Park entry fees apply; check Kīlauea summit air advisories."),

        // SOUTH HAWAIʻI / KAʻŪ
        BusStop("KAU-030", "STOP-3005", "Pāhala Community Center", "Pāhala", CorridorSector.SOUTH, 19.2028, -155.4783, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10"), corridorRoad = "Maile St / Hwy 11, Pāhala", safetyNote = "Monitor Hwy 11 Kāwā Flats flood conditions in Kona Lows."),
        BusStop("KAU-031", "STOP-3012", "Nāʻālehu Civic Center / Bake Shop", "Nāʻālehu", CorridorSector.SOUTH, 19.0631, -155.5861, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10"), corridorRoad = "Hwy 11, Nāʻālehu", safetyNote = "Kaʻū transfer anchor; intermittent southwest vog corridor."),
        BusStop("KAU-032", "STOP-3020", "Ocean View Town Center (HOVE)", "Ocean View", CorridorSector.SOUTH, 19.1066, -155.7689, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-10"), corridorRoad = "Hwy 11 @ Paradise Pkwy", safetyNote = "Limited cell coverage nearby; confirm return schedule early."),

        // WEST HAWAIʻI
        BusStop("KON-040", "STOP-4001", "Loloku St Park & Ride Hub", "Loloku Hub", CorridorSector.WEST, 19.6566, -156.0005, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-2", "R-60", "R-75", "R-76", "R-201", "R-204"), corridorRoad = "Loloku St near Maʻa Way, Kona", safetyNote = "Primary West Hawaiʻi Park & Ride & regional transfer hub."),
        BusStop("KON-041", "STOP-4008", "Kailua Pier / Aliʻi Drive", "Kailua Pier", CorridorSector.WEST, 19.6400, -155.9969, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-2", "R-201", "R-204"), corridorRoad = "Aliʻi Dr @ Palani Rd", safetyNote = "High UV & cruise tender pedestrian volume on Wednesdays."),
        BusStop("KON-042", "STOP-4018", "Keauhou Shopping Center", "Keauhou Hub", CorridorSector.WEST, 19.5649, -155.9613, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-201", "R-204"), corridorRoad = "78-6831 Aliʻi Dr (Regal Theater)", safetyNote = "Shaded Kona south transfer hub with free commuter parking."),
        BusStop("KON-043", "STOP-4026", "Captain Cook / Kona Hospital", "Captain Cook", CorridorSector.WEST, 19.4958, -155.9154, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-204"), corridorRoad = "Māmalahoa Hwy 11, Captain Cook", safetyNote = "Narrow coffee-belt shoulders; stand back from curb."),
        BusStop("KON-044", "STOP-4035", "Ellison Onizuka Kona Intl Airport", "KOA Airport", CorridorSector.WEST, 19.7388, -156.0456, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-2", "R-60", "R-75", "R-76", "R-80"), corridorRoad = "Keahole Airport Rd, Kona", safetyNote = "Zone 1 curbside stop; 5 small carry-on bag limit applies."),
        BusStop("KOH-050", "STOP-4048", "Hilton Waikoloa Village Hub", "Hilton Waikoloa", CorridorSector.WEST, 19.9255, -155.8866, isHub = true, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-2", "R-60", "R-75", "R-80"), corridorRoad = "69-425 Waikoloa Beach Dr", safetyNote = "Resort workforce & visitor transfer point; high midday UV."),
        BusStop("KOH-051", "STOP-4052", "Queens' Marketplace Waikoloa", "Queens' Mkt", CorridorSector.WEST, 19.9145, -155.8808, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-2", "R-60", "R-75", "R-80"), corridorRoad = "Waikoloa Beach Dr", safetyNote = "Shaded promenade stop with water refill nearby."),
        BusStop("KOH-052", "STOP-4059", "Waikoloa Village Plaza", "Waikoloa Vlg", CorridorSector.WEST, 19.9369, -155.7928, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-2", "R-60", "R-75"), corridorRoad = "Waikoloa Rd @ Paniolo Ave", safetyNote = "Sustained 25–35 mph trade winds; secure hats & loose gear."),
        BusStop("KOH-053", "STOP-4064", "Kawaihae Harbor / Shopping Ctr", "Kawaihae", CorridorSector.NORTH, 20.0369, -155.8294, isHub = false, isParkAndRide = false, hasShelter = false, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-75"), corridorRoad = "Akoni Pule Hwy 270", safetyNote = "Watch heavy port freight trucks entering Hwy 270."),

        // NORTH HAWAIʻI
        BusStop("WAI-060", "STOP-5001", "Parker Ranch Center (Waimea)", "Waimea Hub", CorridorSector.NORTH, 20.0234, -155.6728, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-60", "R-75", "R-76"), corridorRoad = "67-1185 Māmalahoa Hwy 19", safetyNote = "North Hawaiʻi transfer nexus; cool brisk winds & Waiaka work."),
        BusStop("HAM-061", "STOP-5012", "Honokaʻa Town (Māmane St)", "Honokaʻa", CorridorSector.NORTH, 20.0778, -155.4648, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-1", "R-60", "R-76"), corridorRoad = "Māmane St / Hwy 19", safetyNote = "Hāmākua commuter hub; check eastbound rain squalls."),
        BusStop("NKH-070", "STOP-5022", "Hāwī Town Center", "Hāwī", CorridorSector.NORTH, 20.2367, -155.8303, isHub = false, isParkAndRide = false, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-75"), corridorRoad = "Akoni Pule Hwy 270, Hāwī", safetyNote = "North Kohala terminal stop; scenic brisk trade gusts."),
        BusStop("NKH-071", "STOP-5025", "Kapaʻau Civic Center", "Kapaʻau", CorridorSector.NORTH, 20.2325, -155.8031, isHub = true, isParkAndRide = true, hasShelter = true, isAdaAccessible = true, hasBikeRack = true, transferRouteIds = listOf("R-75"), corridorRoad = "54-3826 Akoni Pule Hwy", safetyNote = "Near King Kamehameha Statue & civic library shelter.")
    )

    val stopsById: Map<String, BusStop> = stops.associateBy { it.id }

    // All 12 core Hawaiʻi Island routes correlated against official Hele-On Bus corridors
    // (heleonbus.hawaiicounty.gov/getting-around/bus-schedules & myheleonbus.org)
    val routes: List<HeleOnRoute> = listOf(
        HeleOnRoute(
            routeId = "R-2",
            shortCode = "2",
            name = "Blue Line — Hilo / Kona via Saddle Rd",
            sector = CorridorSector.WEST,
            colorHex = "#FF6B35",
            directionLabel = "Westbound (Hilo → DKI Hwy → Waikoloa → KOA → Kona)",
            stopIds = listOf("HLO-001", "HLO-003", "KOH-052", "KOH-050", "KON-044", "KON-040", "KON-041"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.7018, -155.0794),
                LatLon(19.7050, -155.2800), LatLon(19.7520, -155.5100),
                LatLon(19.8350, -155.6650), LatLon(19.9369, -155.7928),
                LatLon(19.9255, -155.8866), LatLon(19.7388, -156.0456),
                LatLon(19.6566, -156.0005), LatLon(19.6400, -155.9969)
            ),
            speedLimitMph = 55.0,
            baseDurationMin = 150,
            scheduledDeparturesHst = listOf("05:15", "07:30", "10:15", "13:30", "16:15"),
            frequencyNote = "Cross-island Blue Line via Daniel K. Inouye Hwy, Waikoloa & KOA",
            busFleetType = "40ft Blue Line Motorcoach",
            historicalAvgDelayMin = 4.2,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-1",
            shortCode = "1",
            name = "Route 1 — Hilo / Kona via Hāmākua",
            sector = CorridorSector.NORTH,
            colorHex = "#48CAE4",
            directionLabel = "Northbound Ring (Hilo → Honokaʻa → Waimea → Kona)",
            stopIds = listOf("HLO-001", "HAM-061", "WAI-060", "KON-044", "KON-040", "KON-041"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.8700, -155.1150),
                LatLon(19.9900, -155.2450), LatLon(20.0778, -155.4648),
                LatLon(20.0234, -155.6728), LatLon(19.9370, -155.8150),
                LatLon(19.7388, -156.0456), LatLon(19.6566, -156.0005),
                LatLon(19.6400, -155.9969)
            ),
            speedLimitMph = 48.0,
            baseDurationMin = 175,
            scheduledDeparturesHst = listOf("05:45", "09:00", "13:00", "16:45"),
            frequencyNote = "Hāmākua Coast Hwy 19 & Waimea inter-city corridor",
            busFleetType = "40ft Gillig Low-Floor Transit",
            historicalAvgDelayMin = 6.5,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-40",
            shortCode = "40",
            name = "Route 40 — Hilo / Keaʻau / Pāhoa",
            sector = CorridorSector.EAST,
            colorHex = "#52B788",
            directionLabel = "Southbound (Moʻoheau → PKP → Keaʻau → Pāhoa)",
            stopIds = listOf("HLO-001", "HLO-002", "PUN-010", "PUN-011", "PUN-012", "PUN-013"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.6989, -155.0649),
                LatLon(19.6224, -155.0405), LatLon(19.5608, -155.0086),
                LatLon(19.5261, -154.9912), LatLon(19.4959, -154.9462)
            ),
            speedLimitMph = 42.0,
            baseDurationMin = 58,
            scheduledDeparturesHst = listOf("06:00", "07:00", "08:30", "10:00", "12:00", "14:00", "16:00", "17:30"),
            frequencyNote = "Puna Hwy 130 trunk with Flex option to Shipman Park",
            busFleetType = "35ft Gillig Low-Floor (Blue/Green)",
            historicalAvgDelayMin = 9.4,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-10",
            shortCode = "10",
            name = "Route 10 — Hilo / Volcano / Kaʻū / Ocean View",
            sector = CorridorSector.SOUTH,
            colorHex = "#A855F7",
            directionLabel = "Southbound (Hilo → Volcano → Pāhala → Ocean View)",
            stopIds = listOf("HLO-001", "HLO-002", "PUN-010", "PUN-014", "VOL-020", "KAU-030", "KAU-031", "KAU-032"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.6989, -155.0649),
                LatLon(19.6224, -155.0405), LatLon(19.5553, -155.1095),
                LatLon(19.4308, -155.2361), LatLon(19.2028, -155.4783),
                LatLon(19.0631, -155.5861), LatLon(19.1066, -155.7689)
            ),
            speedLimitMph = 46.0,
            baseDurationMin = 155,
            scheduledDeparturesHst = listOf("05:30", "08:45", "12:30", "16:00"),
            frequencyNote = "Hwy 11 South Hawaiʻi / Kaʻū lifeline corridor",
            busFleetType = "40ft Highway Coach",
            historicalAvgDelayMin = 5.8,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-11",
            shortCode = "11",
            name = "Red Line — Hilo / Volcanoes National Park",
            sector = CorridorSector.EAST,
            colorHex = "#40916C",
            directionLabel = "Mauka (Hilo → UH Hilo → Volcano → HVNP)",
            stopIds = listOf("HLO-001", "HLO-003", "HLO-002", "PUN-010", "PUN-014", "VOL-020", "VOL-021"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.7018, -155.0794),
                LatLon(19.6989, -155.0649), LatLon(19.6224, -155.0405),
                LatLon(19.5553, -155.1095), LatLon(19.4308, -155.2361),
                LatLon(19.4297, -155.2564)
            ),
            speedLimitMph = 45.0,
            baseDurationMin = 72,
            scheduledDeparturesHst = listOf("06:45", "09:15", "11:45", "14:30", "17:00"),
            frequencyNote = "Red Line direct to Volcano Village & HVNP Visitor Center",
            busFleetType = "35ft Red Line Transit Bus",
            historicalAvgDelayMin = 3.6,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-60",
            shortCode = "60",
            name = "Route 60 — Hilo / Honokaʻa / Waimea / Kona",
            sector = CorridorSector.WEST,
            colorHex = "#FF7F50",
            directionLabel = "Westbound (Hilo → Honokaʻa → Waimea → Waikoloa → Kona)",
            stopIds = listOf("HLO-001", "HAM-061", "WAI-060", "KOH-052", "KOH-050", "KOH-051", "KON-044", "KON-040"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.8900, -155.1300),
                LatLon(20.0778, -155.4648), LatLon(20.0234, -155.6728),
                LatLon(19.9369, -155.7928), LatLon(19.9255, -155.8866),
                LatLon(19.9145, -155.8808), LatLon(19.7388, -156.0456),
                LatLon(19.6566, -156.0005)
            ),
            speedLimitMph = 50.0,
            baseDurationMin = 185,
            scheduledDeparturesHst = listOf("05:50", "08:15", "11:30", "14:45"),
            frequencyNote = "Hāmākua Flex + Waimea, Waikoloa Village & KOA connector",
            busFleetType = "40ft Gillig Low-Floor Transit",
            historicalAvgDelayMin = 5.1,
            serviceDays = "Mon–Sat",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-75",
            shortCode = "75",
            name = "Route 75 — North Kohala / Waimea / Kona",
            sector = CorridorSector.NORTH,
            colorHex = "#0077B6",
            directionLabel = "Southbound (Kapaʻau → Hāwī → Waimea → Resorts → Kona)",
            stopIds = listOf("NKH-071", "NKH-070", "KOH-053", "WAI-060", "KOH-052", "KOH-050", "KON-044", "KON-040"),
            polyline = listOf(
                LatLon(20.2325, -155.8031), LatLon(20.2367, -155.8303),
                LatLon(20.0369, -155.8294), LatLon(20.0234, -155.6728),
                LatLon(19.9369, -155.7928), LatLon(19.9255, -155.8866),
                LatLon(19.7388, -156.0456), LatLon(19.6566, -156.0005)
            ),
            speedLimitMph = 45.0,
            baseDurationMin = 140,
            scheduledDeparturesHst = listOf("05:30", "08:00", "11:00", "14:30", "17:15"),
            frequencyNote = "North Kohala Hwy 270 (Flex Hāwī–Kawaihae) to Kona",
            busFleetType = "35ft Gillig Transit",
            historicalAvgDelayMin = 4.9,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-76",
            shortCode = "76",
            name = "Green Line — Honokaʻa / Waimea / Kona",
            sector = CorridorSector.NORTH,
            colorHex = "#90E0EF",
            directionLabel = "Westbound (Honokaʻa → Waimea → KOA → Kona)",
            stopIds = listOf("HAM-061", "WAI-060", "KON-044", "KON-040"),
            polyline = listOf(
                LatLon(20.0778, -155.4648), LatLon(20.0234, -155.6728),
                LatLon(19.8650, -155.8550), LatLon(19.7388, -156.0456),
                LatLon(19.6566, -156.0005)
            ),
            speedLimitMph = 50.0,
            baseDurationMin = 105,
            scheduledDeparturesHst = listOf("06:15", "10:30", "15:15"),
            frequencyNote = "Green Line express via Hwy 190 & Māmalahoa",
            busFleetType = "40ft Green Line Motorcoach",
            historicalAvgDelayMin = 3.2,
            serviceDays = "Mon–Sat",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-80",
            shortCode = "80",
            name = "Route 80 — Hilo to South Kohala Resorts",
            sector = CorridorSector.WEST,
            colorHex = "#F4A261",
            directionLabel = "Westbound (Hilo → Saddle Rd → Waikoloa Resorts)",
            stopIds = listOf("HLO-001", "KOH-051", "KOH-050"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.7150, -155.3400),
                LatLon(19.7950, -155.6400), LatLon(19.9145, -155.8808),
                LatLon(19.9255, -155.8866)
            ),
            speedLimitMph = 55.0,
            baseDurationMin = 105,
            scheduledDeparturesHst = listOf("05:00", "06:00", "13:30", "15:30"),
            frequencyNote = "South Kohala resort workforce express via DKI Hwy",
            busFleetType = "45ft MCI Resort Commuter Coach",
            historicalAvgDelayMin = 2.8,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-201",
            shortCode = "201",
            name = "Route 201 — Aliʻi Drive Circulator",
            sector = CorridorSector.WEST,
            colorHex = "#E76F51",
            directionLabel = "Southbound Loop (Loloku → Kailua Pier → Keauhou)",
            stopIds = listOf("KON-040", "KON-041", "KON-042"),
            polyline = listOf(
                LatLon(19.6566, -156.0005), LatLon(19.6400, -155.9969),
                LatLon(19.6050, -155.9780), LatLon(19.5649, -155.9613)
            ),
            speedLimitMph = 26.0,
            baseDurationMin = 32,
            scheduledDeparturesHst = listOf("07:00", "08:00", "09:00", "10:00", "11:00", "12:00", "14:00", "16:00", "18:00"),
            frequencyNote = "Hourly Aliʻi Drive waterfront circulator (Loloku–Keauhou)",
            busFleetType = "28ft Low-Floor Aliʻi Shuttle",
            historicalAvgDelayMin = 4.6,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-204",
            shortCode = "204",
            name = "Route 204 — South Kona / Captain Cook",
            sector = CorridorSector.WEST,
            colorHex = "#FFBE0B",
            directionLabel = "Southbound (Loloku → Keauhou → Captain Cook)",
            stopIds = listOf("KON-040", "KON-041", "KON-042", "KON-043"),
            polyline = listOf(
                LatLon(19.6566, -156.0005), LatLon(19.6400, -155.9969),
                LatLon(19.5649, -155.9613), LatLon(19.4958, -155.9154)
            ),
            speedLimitMph = 34.0,
            baseDurationMin = 46,
            scheduledDeparturesHst = listOf("06:30", "09:30", "12:30", "15:30", "18:00"),
            frequencyNote = "South Kona medical & coffee-belt circulator",
            busFleetType = "30ft Cutaway Transit Bus",
            historicalAvgDelayMin = 3.9,
            serviceDays = "Mon–Sat",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        ),
        HeleOnRoute(
            routeId = "R-101",
            shortCode = "101",
            name = "Route 101 — Keaukaha & Hilo Airport",
            sector = CorridorSector.EAST,
            colorHex = "#95D5B2",
            directionLabel = "Clockwise (Moʻoheau → Keaukaha → ITO Airport → PKP)",
            stopIds = listOf("HLO-001", "HLO-004", "HLO-005", "HLO-002", "HLO-003"),
            polyline = listOf(
                LatLon(19.7241, -155.0868), LatLon(19.7385, -155.0398),
                LatLon(19.7203, -155.0485), LatLon(19.6989, -155.0649),
                LatLon(19.7018, -155.0794), LatLon(19.7241, -155.0868)
            ),
            speedLimitMph = 28.0,
            baseDurationMin = 42,
            scheduledDeparturesHst = listOf("06:30", "07:30", "08:30", "10:00", "11:30", "13:30", "15:00", "16:30"),
            frequencyNote = "Intra-Hilo loop serving Banyan Dr, Hilo Intl Airport & PKP",
            busFleetType = "30ft Hilo Circulator",
            historicalAvgDelayMin = 2.5,
            serviceDays = "Daily (Mon–Sun)",
            officialScheduleUrl = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
            officialTrackerUrl = OfficialHeleOnLinks.LIVE_TRACKER_URL
        )
    )

    val routesById: Map<String, HeleOnRoute> = routes.associateBy { it.routeId }

    val hdotTrafficZones: List<HdotTrafficZone> = listOf(
        HdotTrafficZone(
            id = "HDOT-130-ORCH",
            name = "Hwy 130 Orchidland & Makuʻu Roundabouts",
            highway = "Hwy 130",
            lat = 19.5608,
            lon = -155.0086,
            delayMin = 14,
            severity = "HIGH",
            description = "Active lane shifts & peak contraflow bottleneck impacting Puna buses.",
            affectedRouteIds = listOf("R-40")
        ),
        HdotTrafficZone(
            id = "HDOT-19-WAIAKA",
            name = "Hwy 19 Waiaka Bridge & Waimea Approach",
            highway = "Hwy 19",
            lat = 20.0250,
            lon = -155.7020,
            delayMin = 7,
            severity = "MODERATE",
            description = "Roundabout alignment & wind-funnel slowdowns west of Waimea.",
            affectedRouteIds = listOf("R-1", "R-60", "R-75", "R-76")
        ),
        HdotTrafficZone(
            id = "HDOT-19-BAYFRONT",
            name = "Hilo Bayfront / Wailuku Bridge Corridor",
            highway = "Hwy 19",
            lat = 19.7295,
            lon = -155.0885,
            delayMin = 5,
            severity = "MODERATE",
            description = "Bridge preservation lane merge & heavy rainy-day crosswalk delays.",
            affectedRouteIds = listOf("R-1", "R-2", "R-60", "R-80", "R-101")
        ),
        HdotTrafficZone(
            id = "HDOT-11-KAWA",
            name = "Hwy 11 Kāwā Flats / Kaʻū Floodway",
            highway = "Hwy 11",
            lat = 19.1180,
            lon = -155.5240,
            delayMin = 6,
            severity = "WATCH",
            description = "Low-lying coastal roadway prone to ponding during Kona Low rain bands.",
            affectedRouteIds = listOf("R-10")
        ),
        HdotTrafficZone(
            id = "HDOT-19-PALANI",
            name = "Palani Rd / Queen Kaʻahumanu Hwy 19 Jct",
            highway = "Hwy 19 / Aliʻi Dr",
            lat = 19.6445,
            lon = -155.9920,
            delayMin = 8,
            severity = "MODERATE",
            description = "Cruise pier & afternoon commuter queue slowing Kona circulators.",
            affectedRouteIds = listOf("R-2", "R-201", "R-204")
        )
    )
}
