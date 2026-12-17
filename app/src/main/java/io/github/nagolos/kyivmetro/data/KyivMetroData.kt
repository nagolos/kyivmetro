package io.github.nagolos.kyivmetro.data

import androidx.annotation.StringRes
import io.github.nagolos.kyivmetro.R
import io.github.nagolos.kyivmetro.model.BranchPoint
import io.github.nagolos.kyivmetro.model.LabelPlacement
import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.model.MetroBranch
import io.github.nagolos.kyivmetro.model.MetroLine
import io.github.nagolos.kyivmetro.model.MetroMapData
import io.github.nagolos.kyivmetro.model.MetroStation
import io.github.nagolos.kyivmetro.model.MetroTransfer

/**
 * Kyiv metro geometry, schematic bends, and transfer links matching the
 * Agenty Zmin Kyiv Rapid Transit Map (1000x1000 normalized coordinates),
 * keeping the existing 52 Kyiv metro stations.
 */
object KyivMetroData {

    private sealed interface RawBranchNode {
        val x: Float
        val y: Float

        data class Station(
            val id: String,
            @param:StringRes val nameRes: Int,
            override val x: Float,
            override val y: Float,
            val labelPlacement: LabelPlacement
        ) : RawBranchNode

        data class Bend(
            override val x: Float,
            override val y: Float
        ) : RawBranchNode
    }

    private fun buildBranchAndStations(
        line: MetroLine,
        nodes: List<RawBranchNode>
    ): Pair<MetroBranch, List<MetroStation>> {
        val points = nodes.map { node ->
            BranchPoint(
                position = MapCoordinate(node.x, node.y),
                stationId = (node as? RawBranchNode.Station)?.id
            )
        }
        val stations = nodes.filterIsInstance<RawBranchNode.Station>().map { node ->
            MetroStation(
                id = node.id,
                nameRes = node.nameRes,
                line = line,
                position = MapCoordinate(node.x, node.y),
                labelPlacement = node.labelPlacement
            )
        }
        return MetroBranch(line = line, points = points) to stations
    }

    private val redNodes = listOf(
        RawBranchNode.Station("akademmistechko", R.string.station_akademmistechko, 81f, 201f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("zhytomyrska", R.string.station_zhytomyrska, 113f, 233f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("sviatoshyn", R.string.station_sviatoshyn, 145f, 265f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("nyvky", R.string.station_nyvky, 176f, 296f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("beresteiska", R.string.station_beresteiska, 216f, 336f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Station("shuliavska", R.string.station_shuliavska, 251f, 371f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Station("politekhnichnyi_instytut", R.string.station_politekhnichnyi_instytut, 287f, 407f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Bend(301f, 421f),
        RawBranchNode.Station("vokzalna", R.string.station_vokzalna, 355f, 421f, LabelPlacement.BOTTOM),
        RawBranchNode.Station("universytet", R.string.station_universytet, 426f, 421f, LabelPlacement.TOP),
        RawBranchNode.Station("teatralna", R.string.station_teatralna, 492f, 421f, LabelPlacement.BOTTOM),
        RawBranchNode.Station("khreshchatyk", R.string.station_khreshchatyk, 584f, 421f, LabelPlacement.BOTTOM_RIGHT),
        RawBranchNode.Bend(646f, 421f),
        RawBranchNode.Station("arsenalna", R.string.station_arsenalna, 682f, 457f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Station("dnipro", R.string.station_dnipro, 713f, 488f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Bend(732f, 507f),
        RawBranchNode.Station("hydropark", R.string.station_hydropark, 764f, 507f, LabelPlacement.BOTTOM),
        RawBranchNode.Bend(809f, 507f),
        RawBranchNode.Station("livoberezhna", R.string.station_livoberezhna, 823f, 493f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("darnytsia", R.string.station_darnytsia, 855f, 461f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("chernihivska", R.string.station_chernihivska, 884f, 432f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("lisova", R.string.station_lisova, 913f, 403f, LabelPlacement.TOP_LEFT)
    )

    private val blueNodes = listOf(
        RawBranchNode.Station("heroiv_dnipra", R.string.station_heroiv_dnipra, 567f, 72f, LabelPlacement.RIGHT),
        RawBranchNode.Station("minska", R.string.station_minska, 567f, 118f, LabelPlacement.RIGHT),
        RawBranchNode.Station("obolon", R.string.station_obolon, 567f, 164f, LabelPlacement.RIGHT),
        RawBranchNode.Station("pochaina", R.string.station_pochaina, 567f, 209f, LabelPlacement.RIGHT),
        RawBranchNode.Station("tarasa_shevchenka", R.string.station_tarasa_shevchenka, 567f, 251f, LabelPlacement.RIGHT),
        RawBranchNode.Station("kontraktova_ploshcha", R.string.station_kontraktova_ploshcha, 567f, 297f, LabelPlacement.RIGHT),
        RawBranchNode.Station("poshtova_ploshcha", R.string.station_poshtova_ploshcha, 567f, 343f, LabelPlacement.RIGHT),
        RawBranchNode.Station("maidan_nezalezhnosti", R.string.station_maidan_nezalezhnosti, 567f, 402f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Bend(567f, 460f),
        RawBranchNode.Station("ploshcha_ukrainskykh_heroiv", R.string.station_ploshcha_ukrainskykh_heroiv, 505f, 522f, LabelPlacement.LEFT),
        RawBranchNode.Bend(476f, 551f),
        RawBranchNode.Station("olimpiiska", R.string.station_olimpiiska, 476f, 574f, LabelPlacement.LEFT),
        RawBranchNode.Station("palats_ukraina", R.string.station_palats_ukraina, 476f, 614f, LabelPlacement.LEFT),
        RawBranchNode.Station("lybidska", R.string.station_lybidska, 476f, 655f, LabelPlacement.LEFT),
        RawBranchNode.Bend(476f, 680f),
        RawBranchNode.Station("demiivska", R.string.station_demiivska, 438f, 718f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("holosiivska", R.string.station_holosiivska, 407f, 749f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("vasylkivska", R.string.station_vasylkivska, 378f, 778f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("vystavkovyi_tsentr", R.string.station_vystavkovyi_tsentr, 347f, 809f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Bend(327f, 829f),
        RawBranchNode.Station("ipodrom", R.string.station_ipodrom, 291f, 829f, LabelPlacement.TOP),
        RawBranchNode.Station("teremky", R.string.station_teremky, 219f, 829f, LabelPlacement.BOTTOM)
    )

    private val greenNodes = listOf(
        RawBranchNode.Station("syrets", R.string.station_syrets, 342f, 253f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("dorohozhychi", R.string.station_dorohozhychi, 389f, 300f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Station("lukyanivska", R.string.station_lukyanivska, 426f, 337f, LabelPlacement.TOP_RIGHT),
        RawBranchNode.Bend(475f, 386f),
        RawBranchNode.Station("zoloti_vorota", R.string.station_zoloti_vorota, 475f, 402f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Bend(475f, 463f),
        RawBranchNode.Station("palats_sportu", R.string.station_palats_sportu, 534f, 522f, LabelPlacement.RIGHT),
        RawBranchNode.Bend(566f, 554f),
        RawBranchNode.Station("klovska", R.string.station_klovska, 566f, 574f, LabelPlacement.RIGHT),
        RawBranchNode.Station("pecherska", R.string.station_pecherska, 566f, 615f, LabelPlacement.RIGHT),
        RawBranchNode.Station("zvirynetska", R.string.station_zvirynetska, 566f, 655f, LabelPlacement.RIGHT),
        RawBranchNode.Bend(566f, 683f),
        RawBranchNode.Station("vydubychi", R.string.station_vydubychi, 590f, 707f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Station("slavutych", R.string.station_slavutych, 658f, 775f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Station("osokorky", R.string.station_osokorky, 692f, 809f, LabelPlacement.BOTTOM_LEFT),
        RawBranchNode.Bend(712f, 829f),
        RawBranchNode.Station("pozniaky", R.string.station_pozniaky, 737f, 829f, LabelPlacement.BOTTOM),
        RawBranchNode.Station("kharkivska", R.string.station_kharkivska, 801f, 829f, LabelPlacement.TOP),
        RawBranchNode.Bend(831f, 829f),
        RawBranchNode.Station("vyrlytsia", R.string.station_vyrlytsia, 849f, 811f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("boryspilska", R.string.station_boryspilska, 879f, 781f, LabelPlacement.TOP_LEFT),
        RawBranchNode.Station("chervonyi_khutir", R.string.station_chervonyi_khutir, 910f, 750f, LabelPlacement.TOP_LEFT)
    )

    val mapData: MetroMapData by lazy {
        val (redBranch, redStations) = buildBranchAndStations(MetroLine.RED, redNodes)
        val (blueBranch, blueStations) = buildBranchAndStations(MetroLine.BLUE, blueNodes)
        val (greenBranch, greenStations) = buildBranchAndStations(MetroLine.GREEN, greenNodes)

        MetroMapData(
            branches = listOf(redBranch, blueBranch, greenBranch),
            stations = redStations + greenStations + blueStations,
            transfers = listOf(
                MetroTransfer(
                    fromStationId = "zoloti_vorota",
                    toStationId = "teatralna",
                    from = MapCoordinate(475f, 402f),
                    to = MapCoordinate(492f, 421f)
                ),
                MetroTransfer(
                    fromStationId = "maidan_nezalezhnosti",
                    toStationId = "khreshchatyk",
                    from = MapCoordinate(567f, 402f),
                    to = MapCoordinate(584f, 421f)
                ),
                MetroTransfer(
                    fromStationId = "palats_sportu",
                    toStationId = "ploshcha_ukrainskykh_heroiv",
                    from = MapCoordinate(534f, 522f),
                    to = MapCoordinate(505f, 522f)
                )
            )
        )
    }
}
