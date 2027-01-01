package com.jcc.ai.data
/** 版本化资料库接口：棋子/羁绊/装备/强化符文/阵容，每条数据带来源与版本。 */
data class Champion(val id: String, val name: String, val cost: Int, val traits: List<String>, val source: String, val patch: String)
data class Trait(val id: String, val name: String, val thresholds: List<Int>, val source: String, val patch: String)
data class Item(val id: String, val name: String, val recipe: List<String>, val source: String, val patch: String)
data class Lineup(val id: String, val name: String, val champions: List<String>, val patch: String, val source: String)
interface GameDatabase {
    fun champions(patch: String): List<Champion>
    fun traits(patch: String): List<Trait>
    fun items(patch: String): List<Item>
    fun lineups(patch: String): List<Lineup>
}
