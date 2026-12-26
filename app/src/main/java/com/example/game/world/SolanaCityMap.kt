package com.example.game.world

import androidx.compose.ui.graphics.Color
import com.example.game.model.BeachUmbrella
import com.example.game.model.Boat
import com.example.game.model.Building
import com.example.game.model.CityRect
import com.example.game.model.ContractDef
import com.example.game.model.ContractKind
import com.example.game.model.NpcEntity
import com.example.game.model.NpcRole
import com.example.game.model.PalmTree
import com.example.game.model.PickupItem
import com.example.game.model.RepairBay
import com.example.game.model.RoadStrip
import com.example.game.model.SpeedTrap
import com.example.game.model.StreetLamp
import com.example.game.model.StuntRamp
import com.example.game.model.TrafficLightNode
import com.example.game.model.Waypoint
import com.example.ui.theme.DecoButter
import com.example.ui.theme.DecoCoral
import com.example.ui.theme.DecoCream
import com.example.ui.theme.DecoLavender
import com.example.ui.theme.DecoMint
import com.example.ui.theme.DecoPeach
import com.example.ui.theme.DecoSlate
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetPeach
import kotlin.math.PI
import kotlin.math.abs

object SolanaCityMap {
    const val WORLD_SIZE = 3200f
    const val PLAYABLE_MIN_X = 60f
    const val PLAYABLE_MAX_X = 2590f
    const val PLAYABLE_MIN_Y = 60f
    const val PLAYABLE_MAX_Y = 3110f

    const val OCEAN_X = 2660f
    const val SAND_X = 2370f
    const val BOARDWALK_X = 2305f

    // Exact lane centers for clean traffic navigation
    val verticalRoadCenters = listOf(340f, 960f, 1580f, 2200f)
    val horizontalRoadCenters = listOf(340f, 960f, 1580f, 2200f, 2820f)

    // South-west marina harbor cove
    val marinaWaterRect = CityRect(0f, 2360f, 845f, 840f)
    val parkRect = CityRect(1044f, 1044f, 448f, 442f)
    val fountainX = parkRect.cx
    val fountainY = parkRect.cy
    val fountainRadius = 64f

    val piers = listOf(
        CityRect(140f, 2340f, 58f, 380f),
        CityRect(340f, 2340f, 58f, 430f),
        CityRect(540f, 2340f, 58f, 360f),
        CityRect(720f, 2340f, 64f, 460f)
    )

    val roads: List<RoadStrip> = buildList {
        // Vertical roads
        add(RoadStrip(CityRect(272f, 268f, 136f, 2000f), vertical = true, lanes = 2))
        add(RoadStrip(CityRect(892f, 268f, 136f, 2688f), vertical = true, lanes = 2))
        add(RoadStrip(CityRect(1508f, 268f, 144f, 2688f), vertical = true, lanes = 2))
        add(RoadStrip(CityRect(2122f, 200f, 156f, 2860f), vertical = true, lanes = 2, isBoulevard = true))
        // Horizontal roads
        add(RoadStrip(CityRect(200f, 272f, 2140f, 136f), vertical = false, lanes = 2))
        add(RoadStrip(CityRect(200f, 892f, 2140f, 136f), vertical = false, lanes = 2))
        add(RoadStrip(CityRect(120f, 1502f, 2240f, 156f), vertical = false, lanes = 2, isBoulevard = true))
        add(RoadStrip(CityRect(200f, 2132f, 2140f, 136f), vertical = false, lanes = 2))
        add(RoadStrip(CityRect(880f, 2752f, 1460f, 136f), vertical = false, lanes = 2))
    }

    val buildings: List<Building> = buildList {
        // Row 0 (y: 440..860) — North Art Deco Heights
        addBlockPair(444f, 444f, 412f, 412f, DecoCoral, DecoMint, hasPool = true, neon = true)
        addBlockPair(1064f, 444f, 408f, 412f, DecoButter, DecoLavender, hasHelipad = true, neon = true)
        addBlockTriple(1688f, 444f, 398f, 412f, DecoCream, DecoCoral, DecoMint)

        // Row 1 (y: 1064..1466) — Midtown / Park / Oceanfront Strip
        addBlockPair(444f, 1064f, 412f, 402f, DecoLavender, DecoPeach, hasPool = false, neon = true)
        // Center block [1044..1508] is Palm Park!
        addBlockTriple(1688f, 1064f, 398f, 402f, DecoCoral, DecoButter, DecoMint)

        // Row 2 (y: 1694..2096) — Sunset District & Strip
        addBlockPair(444f, 1694f, 412f, 402f, DecoSlate, DecoCream, hasHelipad = true, neon = true)
        addBlockPair(1064f, 1694f, 408f, 402f, DecoMint, DecoCoral, hasPool = true, neon = true)
        addBlockTriple(1688f, 1694f, 398f, 402f, DecoPeach, DecoCream, DecoCoral)

        // Row 3 (y: 2304..2716) — Harbor Yards & South Beach Condos
        // West of x=845 is Marina Cove!
        addBlockPair(1064f, 2304f, 408f, 412f, DecoCream, DecoButter, hasPool = true, neon = false)
        addBlockPair(1688f, 2304f, 398f, 412f, DecoMint, DecoLavender, hasPool = true, neon = true)

        // West perimeter skyline blocks
        add(Building(CityRect(82f, 460f, 152f, 380f), DecoPeach, Color(0xFF8D5B4C), SunsetAmber, 0.85f, hasNeonTrim = true, skylightRows = 2, skylightCols = 1))
        add(Building(CityRect(82f, 1080f, 152f, 360f), DecoMint, Color(0xFF3E7876), ElectricTurquoise, 0.72f, hasNeonTrim = true, skylightRows = 2, skylightCols = 1))
        add(Building(CityRect(82f, 1720f, 152f, 340f), DecoCoral, Color(0xFF8A4B56), NeonCoral, 0.9f, hasPool = true, hasNeonTrim = true))

        // North border beach hotels
        add(Building(CityRect(460f, 88f, 360f, 146f), DecoCream, Color(0xFF9C9184), NeonCoral, 0.75f, hasPool = true, skylightCols = 3))
        add(Building(CityRect(1080f, 88f, 360f, 146f), DecoLavender, Color(0xFF6B5B7B), ElectricTurquoise, 0.95f, hasNeonTrim = true, skylightCols = 3))
        add(Building(CityRect(1700f, 88f, 360f, 146f), DecoButter, Color(0xFF9C8444), SunsetAmber, 0.68f, hasPool = true, hasNeonTrim = true))

        // South bay villas
        add(Building(CityRect(1080f, 2930f, 360f, 140f), DecoCoral, Color(0xFF8C4E59), IvoryLight, 0.6f, hasPool = true))
        add(Building(CityRect(1700f, 2930f, 360f, 140f), DecoMint, Color(0xFF3F7D7A), ElectricTurquoise, 0.7f, hasPool = true, hasNeonTrim = true))
    }

    private fun MutableList<Building>.addBlockPair(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        c1: Color,
        c2: Color,
        hasPool: Boolean = false,
        hasHelipad: Boolean = false,
        neon: Boolean = false
    ) {
        val gap = 36f
        val leftW = (w - gap) * 0.52f
        val rightW = w - gap - leftW
        add(
            Building(
                rect = CityRect(x, y, leftW, h),
                roofColor = c1,
                wallColor = darken(c1),
                accentColor = if (neon) NeonCoral else IvoryLight,
                heightFactor = 0.85f,
                hasPool = hasPool,
                hasNeonTrim = neon,
                skylightRows = 2,
                skylightCols = 1
            )
        )
        add(
            Building(
                rect = CityRect(x + leftW + gap, y + 18f, rightW, h - 36f),
                roofColor = c2,
                wallColor = darken(c2),
                accentColor = if (neon) ElectricTurquoise else SunsetAmber,
                heightFactor = 0.68f,
                hasHelipad = hasHelipad,
                hasNeonTrim = neon,
                skylightRows = 1,
                skylightCols = 1
            )
        )
    }

    private fun MutableList<Building>.addBlockTriple(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        c1: Color,
        c2: Color,
        c3: Color
    ) {
        val gap = 32f
        val halfH = (h - gap) * 0.5f
        val splitW = (w - gap) * 0.5f
        add(
            Building(
                rect = CityRect(x, y, w, halfH - 8f),
                roofColor = c1,
                wallColor = darken(c1),
                accentColor = NeonCoral,
                heightFactor = 0.92f,
                hasPool = true,
                hasNeonTrim = true,
                skylightRows = 1,
                skylightCols = 2
            )
        )
        add(
            Building(
                rect = CityRect(x, y + halfH + gap - 8f, splitW, halfH + 8f),
                roofColor = c2,
                wallColor = darken(c2),
                accentColor = ElectricTurquoise,
                heightFactor = 0.72f,
                hasNeonTrim = true
            )
        )
        add(
            Building(
                rect = CityRect(x + splitW + gap, y + halfH + gap - 8f, splitW, halfH + 8f),
                roofColor = c3,
                wallColor = darken(c3),
                accentColor = SunsetAmber,
                heightFactor = 0.65f,
                hasPool = false,
                hasNeonTrim = true
            )
        )
    }

    private fun darken(c: Color): Color = Color(
        red = (c.red * 0.58f).coerceIn(0f, 1f),
        green = (c.green * 0.58f).coerceIn(0f, 1f),
        blue = (c.blue * 0.62f).coerceIn(0f, 1f),
        alpha = 1f
    )

    val palms: List<PalmTree> = buildList {
        // Oceanfront boulevard palm line
        for (i in 0..17) {
            val py = 180f + i * 165f
            add(PalmTree(2315f + (if (i % 2 == 0) 6f else -4f), py, 34f + (i % 3) * 5f, i * 0.8f))
            if (i % 2 == 0) {
                add(PalmTree(2095f, py + 45f, 30f + (i % 2) * 5f, i * 1.1f))
            }
        }
        // Beach palm clusters
        listOf(
            Pair(2420f, 520f), Pair(2470f, 940f), Pair(2430f, 1380f),
            Pair(2460f, 1840f), Pair(2415f, 2320f), Pair(2455f, 2740f)
        ).forEachIndexed { i, (px, py) ->
            add(PalmTree(px, py, 38f, i * 1.5f))
        }
        // Central Palm Park
        listOf(
            Pair(1100f, 1100f), Pair(1430f, 1100f),
            Pair(1100f, 1430f), Pair(1430f, 1430f),
            Pair(1268f, 1110f), Pair(1268f, 1418f)
        ).forEachIndexed { i, (px, py) ->
            add(PalmTree(px, py, 36f, i * 0.9f))
        }
        // Marina waterfront palms
        listOf(
            Pair(110f, 2320f), Pair(265f, 2315f), Pair(465f, 2318f),
            Pair(655f, 2315f), Pair(840f, 2320f)
        ).forEachIndexed { i, (px, py) ->
            add(PalmTree(px, py, 32f, i * 1.3f))
        }
    }

    val umbrellas: List<BeachUmbrella> = buildList {
        val colors = listOf(NeonCoral, ElectricTurquoise, SunsetAmber, IvoryLight, PalmEmerald)
        for (i in 0..11) {
            val y = 340f + i * 215f
            add(BeachUmbrella(2525f + (i % 2) * 28f, y, colors[i % colors.size], 24f))
            add(BeachUmbrella(2580f - (i % 3) * 14f, y + 72f, colors[(i + 2) % colors.size], 22f))
        }
    }

    val boats: List<Boat> = listOf(
        Boat(245f, 2500f, (PI / 2).toFloat(), 96f, 38f, IvoryLight, 0.2f),
        Boat(445f, 2560f, (PI / 2).toFloat(), 112f, 44f, NeonCoral, 1.4f),
        Boat(645f, 2490f, (PI / 2).toFloat(), 90f, 36f, ElectricTurquoise, 2.7f),
        Boat(2820f, 760f, 0.1f, 118f, 42f, IvoryLight, 0.6f),
        Boat(2920f, 1540f, -0.15f, 134f, 48f, SunsetAmber, 2.1f),
        Boat(2840f, 2320f, 0.08f, 108f, 40f, NeonCoral, 3.8f)
    )

    val stuntRamps: List<StuntRamp> = listOf(
        StuntRamp(0, 2235f, 1320f, 64f, 92f, (-PI / 2).toFloat()),
        StuntRamp(1, 2165f, 1920f, 64f, 92f, (PI / 2).toFloat()),
        StuntRamp(2, 1280f, 1545f, 64f, 92f, 0f),
        StuntRamp(3, 660f, 1615f, 64f, 92f, PI.toFloat()),
        StuntRamp(4, 1580f, 650f, 64f, 92f, (-PI / 2).toFloat()),
        StuntRamp(5, 1920f, 2820f, 64f, 92f, 0f)
    )

    val repairBays: List<RepairBay> = listOf(
        RepairBay(0, 650f, 2200f, 68f, "PAINT & FIX"),
        RepairBay(1, 1890f, 960f, 68f, "PAINT & FIX"),
        RepairBay(2, 1580f, 2510f, 68f, "PAINT & FIX"),
        RepairBay(3, 960f, 650f, 68f, "PAINT & FIX")
    )

    val safehouse = Waypoint(2335f, 1650f)

    val streetLamps: List<StreetLamp> = buildList {
        // Along Oceanfront Blvd
        for (i in 0..11) {
            val y = 300f + i * 240f
            add(StreetLamp(2106f, y, warm = true))
            add(StreetLamp(2294f, y + 60f, warm = (i % 2 == 0)))
        }
        // Along Sunset Highway
        for (i in 0..8) {
            val x = 240f + i * 245f
            add(StreetLamp(x, 1484f, warm = true))
            add(StreetLamp(x + 80f, 1676f, warm = false))
        }
        // Around Central Park
        listOf(
            Pair(1068f, 1068f), Pair(1468f, 1068f),
            Pair(1068f, 1462f), Pair(1468f, 1462f)
        ).forEach { (x, y) -> add(StreetLamp(x, y, warm = true)) }
    }

    val trafficLights: List<TrafficLightNode> = buildList {
        var idx = 0
        for (vx in verticalRoadCenters) {
            for (hy in horizontalRoadCenters) {
                if (hy == 2820f && vx < 880f) continue
                add(TrafficLightNode(vx, hy, phaseOffset = (idx++ * 2.1f)))
            }
        }
    }

    val speedTraps: List<SpeedTrap> = listOf(
        SpeedTrap(0, 2200f, 1060f, "OCEANFRONT NORTH", 65),
        SpeedTrap(1, 2200f, 2060f, "SOUTH BEACH STRIP", 65),
        SpeedTrap(2, 1260f, 1580f, "SUNSET STRAIGHT", 72),
        SpeedTrap(3, 640f, 1580f, "WEST HIGHWAY", 70),
        SpeedTrap(4, 1580f, 700f, "MIDTOWN CANYON", 68),
        SpeedTrap(5, 1580f, 2820f, "HARBOR EXPRESS", 65)
    )

    fun createInitialNpcs(): MutableList<NpcEntity> {
        val skins = listOf(Color(0xFFF1C6A8), Color(0xFFD69F7E), Color(0xFFB67D56), Color(0xFF7D4E38))
        val hairs = listOf(Color(0xFF1E1715), Color(0xFF4B2E1E), Color(0xFF8B5E34), Color(0xFFE0B454))
        val touristShirts = listOf(NeonCoral, ElectricTurquoise, SunsetAmber, IvoryLight, PalmEmerald, DecoLavender)
        val execShirts = listOf(Color(0xFF283044), Color(0xFF3E4C63), IvoryLight, DecoSlate)
        val beachShirts = listOf(SunsetPeach, NeonCoral, ElectricTurquoise, DecoButter)

        val list = mutableListOf<NpcEntity>()
        var id = 1
        // Sidewalk pedestrians along main boulevards
        for (i in 0 until 20) {
            val onOcean = i < 10
            val baseX = if (onOcean) 2328f else (if (i % 2 == 0) 1490f else 1672f)
            val baseY = 380f + (i % 10) * 235f
            val role = when {
                onOcean && i % 2 == 0 -> NpcRole.TOURIST
                onOcean -> NpcRole.JOGGER
                else -> NpcRole.EXECUTIVE
            }
            val shirt = when (role) {
                NpcRole.EXECUTIVE -> execShirts[i % execShirts.size]
                else -> touristShirts[i % touristShirts.size]
            }
            val ty = (baseY + if (i % 2 == 0) 240f else -240f).coerceIn(320f, 2700f)
            list.add(
                NpcEntity(
                    id = id++,
                    role = role,
                    x = baseX,
                    y = baseY,
                    angle = if (ty > baseY) 1.57f else -1.57f,
                    speed = if (role == NpcRole.JOGGER) 92f else 54f,
                    homeX = baseX,
                    homeY = baseY,
                    targetX = baseX,
                    targetY = ty,
                    walkPhase = i * 0.9f,
                    shirtColor = shirt,
                    hairColor = hairs[i % hairs.size],
                    skinColor = skins[i % skins.size]
                )
            )
        }
        // Beachgoers lounging & strolling on sand
        for (i in 0 until 8) {
            val bx = 2445f + (i % 3) * 52f
            val by = 460f + i * 265f
            list.add(
                NpcEntity(
                    id = id++,
                    role = NpcRole.BEACHGOER,
                    x = bx,
                    y = by,
                    angle = 0f,
                    speed = 38f,
                    homeX = bx,
                    homeY = by,
                    targetX = bx + 40f,
                    targetY = by + 90f,
                    walkPhase = i * 1.4f,
                    shirtColor = beachShirts[i % beachShirts.size],
                    hairColor = hairs[(i + 1) % hairs.size],
                    skinColor = skins[(i + 2) % skins.size]
                )
            )
        }
        // Park strollers
        for (i in 0 until 5) {
            val px = parkRect.cx + (i - 2) * 56f
            val py = parkRect.cy + if (i % 2 == 0) -110f else 110f
            list.add(
                NpcEntity(
                    id = id++,
                    role = NpcRole.TOURIST,
                    x = px,
                    y = py,
                    angle = 0f,
                    speed = 46f,
                    homeX = px,
                    homeY = py,
                    targetX = parkRect.cx,
                    targetY = py,
                    walkPhase = i * 0.7f,
                    shirtColor = touristShirts[i % touristShirts.size],
                    hairColor = hairs[i % hairs.size],
                    skinColor = skins[i % skins.size]
                )
            )
        }
        // Patrol foot officers near downtown & marina
        listOf(
            Pair(2102f, 1500f),
            Pair(1490f, 1500f),
            Pair(880f, 2120f),
            Pair(1674f, 960f)
        ).forEachIndexed { idx, (ox, oy) ->
            list.add(
                NpcEntity(
                    id = id++,
                    role = NpcRole.OFFICER,
                    x = ox,
                    y = oy,
                    angle = 1.57f,
                    speed = 76f,
                    homeX = ox,
                    homeY = oy,
                    targetX = ox,
                    targetY = oy + 120f,
                    walkPhase = idx * 0.5f,
                    shirtColor = Color(0xFF1D3557),
                    hairColor = hairs[idx % hairs.size],
                    skinColor = skins[idx % skins.size]
                )
            )
        }
        return list
    }

    val spawnPoints = listOf(
        Waypoint(2200f, 1580f), // Oceanfront & Sunset intersection
        Waypoint(1580f, 1580f), // Downtown Central
        Waypoint(960f, 2200f),  // Marina entry
        Waypoint(1580f, 340f)   // North Causeway
    )

    fun createInitialPickups(): MutableList<PickupItem> {
        val spots = listOf(
            // Cash stashes around city, park, piers, beach
            Triple(1268f, 1268f, 250),
            Triple(2335f, 800f, 200),
            Triple(2335f, 1460f, 200),
            Triple(2335f, 2060f, 200),
            Triple(2460f, 1180f, 300),
            Triple(2470f, 2020f, 300),
            Triple(369f, 2660f, 400),
            Triple(752f, 2710f, 450),
            Triple(1270f, 660f, 250),
            Triple(1880f, 1880f, 250),
            Triple(640f, 1260f, 250),
            Triple(1900f, 2500f, 300),
            Triple(1270f, 2500f, 250),
            Triple(640f, 640f, 300),
            // Turbo cells on boulevards
            Triple(2200f, 1080f, 0),
            Triple(2200f, 2460f, 0),
            Triple(1270f, 1580f, 0),
            Triple(700f, 1580f, 0),
            Triple(1580f, 1900f, 0),
            Triple(1580f, 960f, 0)
        )
        return spots.mapIndexed { idx, (x, y, amt) ->
            PickupItem(id = idx, x = x, y = y, amount = amt, isTurbo = amt == 0)
        }.toMutableList()
    }

    val contracts: List<ContractDef> = listOf(
        ContractDef(
            id = "courier_dash",
            title = "OCEANFRONT COURIER",
            district = "Oceanfront Strip",
            description = "Sweep 4 neon drop points down the coastal boulevard before sunset hits.",
            kind = ContractKind.COURIER,
            reward = 1200,
            timeLimitSec = 65f,
            heatOnStart = 0,
            difficulty = 1,
            checkpoints = listOf(
                Waypoint(2200f, 1180f),
                Waypoint(2200f, 520f),
                Waypoint(1580f, 340f),
                Waypoint(2200f, 2200f)
            ),
            accent = ElectricTurquoise
        ),
        ContractDef(
            id = "vault_getaway",
            title = "DECO DATA RUN",
            district = "Downtown",
            description = "Grab the emerald drive from Central Plaza and ditch the Patrol tail at the Marina.",
            kind = ContractKind.GETAWAY,
            reward = 2100,
            timeLimitSec = 85f,
            heatOnStart = 2,
            difficulty = 2,
            checkpoints = listOf(
                Waypoint(1268f, 1268f),
                Waypoint(960f, 1580f),
                Waypoint(340f, 2200f),
                Waypoint(752f, 2600f)
            ),
            accent = NeonCoral
        ),
        ContractDef(
            id = "stunt_run",
            title = "SUNSET AIR SHOW",
            district = "Sunset Highway",
            description = "Hit 3 coastal launch ramps at speed and thrill the boulevard crowd.",
            kind = ContractKind.STUNT_RUN,
            reward = 1750,
            timeLimitSec = 70f,
            heatOnStart = 1,
            difficulty = 2,
            checkpoints = listOf(
                Waypoint(2235f, 1320f),
                Waypoint(1280f, 1545f),
                Waypoint(1920f, 2820f)
            ),
            accent = SunsetAmber
        ),
        ContractDef(
            id = "harbor_sweep",
            title = "MARINA RENDEZVOUS",
            district = "Harbor Cove",
            description = "Pick up your partner by the South Piers and sprint across the city under heavy Heat.",
            kind = ContractKind.HARBOR_RUN,
            reward = 2800,
            timeLimitSec = 95f,
            heatOnStart = 3,
            difficulty = 3,
            checkpoints = listOf(
                Waypoint(369f, 2580f),
                Waypoint(960f, 2200f),
                Waypoint(1580f, 960f),
                Waypoint(2200f, 340f),
                Waypoint(2200f, 2820f)
            ),
            accent = PalmEmerald
        ),
        ContractDef(
            id = "heat_survival",
            title = "MIDNIGHT EVASION",
            district = "Citywide",
            description = "Outrun a 3-star Patrol cordon using EMP pulses, alleys, and drift corners for 45 seconds.",
            kind = ContractKind.HEAT_SURVIVAL,
            reward = 3200,
            timeLimitSec = 45f,
            heatOnStart = 3,
            difficulty = 3,
            checkpoints = listOf(
                Waypoint(1580f, 1580f)
            ),
            accent = SunsetPeach
        )
    )

    fun isWater(x: Float, y: Float): Boolean {
        if (x >= OCEAN_X) return true
        if (marinaWaterRect.contains(x, y)) {
            // Allow walking/driving on wooden piers
            for (pier in piers) {
                if (pier.contains(x, y)) return false
            }
            return true
        }
        return false
    }

    fun isOnRoad(x: Float, y: Float): Boolean {
        for (r in roads) {
            if (r.rect.contains(x, y)) return true
        }
        return false
    }

    fun districtName(x: Float, y: Float): String = when {
        x >= SAND_X -> "SOLANA BEACH"
        x >= 2020f -> "OCEANFRONT"
        x <= 900f && y >= 2100f -> "MARINA COVE"
        parkRect.contains(x, y, 80f) -> "PALM PARK"
        y <= 780f -> "DECO HEIGHTS"
        y >= 2450f -> "HARBOR POINT"
        x <= 880f -> "SUNSET WEST"
        else -> "DOWNTOWN"
    }

    /** Push a circle outside all building AABBs, fountain, and water boundaries. */
    fun resolveCollision(
        x: Float,
        y: Float,
        radius: Float,
        out: FloatArray
    ): Boolean {
        var cx = x.coerceIn(PLAYABLE_MIN_X + radius, PLAYABLE_MAX_X - radius)
        var cy = y.coerceIn(PLAYABLE_MIN_Y + radius, PLAYABLE_MAX_Y - radius)
        var hit = (cx != x || cy != y)

        // Marina cove water (keep out unless on a pier)
        if (marinaWaterRect.contains(cx, cy, radius)) {
            val onPier = piers.any { it.contains(cx, cy, -radius * 0.2f) }
            if (!onPier) {
                val distRight = abs(marinaWaterRect.right + radius - cx)
                val distTop = abs(cy - (marinaWaterRect.top - radius))
                if (cx < marinaWaterRect.right + radius && cy > marinaWaterRect.top - radius) {
                    if (distTop < distRight) {
                        cy = marinaWaterRect.top - radius
                    } else {
                        cx = marinaWaterRect.right + radius
                    }
                    hit = true
                }
            }
        }

        // Fountain circle in Palm Park
        val fdx = cx - fountainX
        val fdy = cy - fountainY
        val fMin = fountainRadius + radius
        val fDistSq = fdx * fdx + fdy * fdy
        if (fDistSq < fMin * fMin && fDistSq > 0.0001f) {
            val d = kotlin.math.sqrt(fDistSq)
            val push = fMin - d
            cx += (fdx / d) * push
            cy += (fdy / d) * push
            hit = true
        }

        // Building rectangles
        for (b in buildings) {
            val r = b.rect
            val nearX = cx.coerceIn(r.left, r.right)
            val nearY = cy.coerceIn(r.top, r.bottom)
            val dx = cx - nearX
            val dy = cy - nearY
            val distSq = dx * dx + dy * dy
            if (distSq < radius * radius) {
                hit = true
                if (distSq > 0.0001f) {
                    val d = kotlin.math.sqrt(distSq)
                    val push = radius - d
                    cx += (dx / d) * push
                    cy += (dy / d) * push
                } else {
                    // Inside rect — push to closest edge
                    val dl = abs(cx - r.left)
                    val dr = abs(r.right - cx)
                    val dt = abs(cy - r.top)
                    val db = abs(r.bottom - cy)
                    val m = minOf(dl, dr, dt, db)
                    when (m) {
                        dl -> cx = r.left - radius
                        dr -> cx = r.right + radius
                        dt -> cy = r.top - radius
                        else -> cy = r.bottom + radius
                    }
                }
            }
        }

        out[0] = cx
        out[1] = cy
        return hit
    }
}
