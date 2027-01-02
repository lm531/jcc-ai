package com.jcc.ai.decision

/** S17 英雄 → 羁绊 / 费用（来自 s17_units.json）。 */
object HeroTraits {
    val cost: Map<String, Int> = mapOf("贝蕾亚" to 1, "亚托克斯" to 1, "凯特琳" to 1, "丽桑卓" to 1, "科加斯" to 1, "维迦" to 1, "波比" to 1, "内瑟斯" to 1, "提莫" to 1, "伊泽瑞尔" to 1, "雷克塞" to 1, "崔斯特" to 1, "泰隆" to 1, "蕾欧娜" to 1, "卑尔维斯" to 2, "阿卡丽" to 2, "古拉加斯" to 2, "格温" to 2, "贾克斯" to 2, "莫德凯撒" to 2, "潘森" to 2, "小木灵" to 2, "派克" to 2, "金克丝" to 2, "米利欧" to 2, "纳尔" to 2, "佐伊" to 2, "阿萝拉" to 3, "俄洛伊" to 3, "茂凯" to 3, "卡莎" to 3, "厄加特" to 3, "菲兹" to 3, "莎弥拉" to 3, "奥恩" to 3, "璐璐" to 3, "维克托" to 3, "黛安娜" to 3, "拉亚斯特" to 3, "厄运小姐" to 3, "霞" to 4, "娜美" to 4, "卡尔玛" to 4, "库奇" to 4, "拉莫斯" to 4, "乐芙兰" to 4, "索尔" to 4, "加里奥" to 4, "千珏" to 4, "易大师" to 4, "瑞雯" to 4, "塔姆" to 4, "努努" to 4, "莫甘娜" to 5, "菲奥娜" to 5, "烬" to 5, "娑娜" to 5, "慎" to 5, "布里茨" to 5, "薇古丝" to 5, "格雷福斯" to 5, "劫" to 5, "巴德" to 5)
    val traits: Map<String, List<String>> = mapOf(
        "贝蕾亚" to listOf("幻灵战队", "海魔人", "游侠"),
        "亚托克斯" to listOf("新星特工队", "堡垒卫士"),
        "凯特琳" to listOf("新星特工队", "织命人"),
        "丽桑卓" to listOf("暗星", "牧羊人", "魔术师"),
        "科加斯" to listOf("暗星", "斗士"),
        "维迦" to listOf("木灵族", "魔术师"),
        "波比" to listOf("木灵族", "堡垒卫士"),
        "内瑟斯" to listOf("太空律动", "重装战士"),
        "提莫" to listOf("太空律动", "牧羊人"),
        "伊泽瑞尔" to listOf("未来战士", "狙神"),
        "雷克塞" to listOf("海魔人", "斗士"),
        "崔斯特" to listOf("观星者", "织命人"),
        "泰隆" to listOf("观星者", "游侠"),
        "蕾欧娜" to listOf("法官", "重装战士"),
        "卑尔维斯" to listOf("海魔人", "挑战者", "狂战士"),
        "阿卡丽" to listOf("新星特攻队", "狂战士"),
        "古拉加斯" to listOf("灵能特工", "斗士"),
        "格温" to listOf("太空律动", "游侠"),
        "贾克斯" to listOf("观星者", "堡垒卫士"),
        "莫德凯撒" to listOf("暗星", "神谕", "重装战士"),
        "潘森" to listOf("未来战士", "斗士", "魔法师"),
        "小木灵" to listOf("木灵族", "牧羊人", "旅人"),
        "派克" to listOf("灵能特工", "旅人"),
        "金克丝" to listOf("幻灵战队", "挑战者"),
        "米利欧" to listOf("未来战士", "织命人"),
        "纳尔" to listOf("木灵族", "狙神"),
        "佐伊" to listOf("法官", "神谕"),
        "阿萝拉" to listOf("幻灵战队", "旅人"),
        "俄洛伊" to listOf("幻灵战队", "牧羊人", "重装战士"),
        "茂凯" to listOf("新星特攻队", "斗士"),
        "卡莎" to listOf("暗星", "游侠"),
        "厄加特" to listOf("霸天机甲", "斗士", "狂战士"),
        "菲兹" to listOf("木灵族", "游侠"),
        "莎弥拉" to listOf("太空律动", "狙神"),
        "奥恩" to listOf("霸天机甲", "神谕"),
        "璐璐" to listOf("灵能特工", "牧羊人"),
        "维克托" to listOf("末日使者", "魔法师"),
        "黛安娜" to listOf("观星者", "魔法师"),
        "拉亚斯特" to listOf("救世主"),
        "厄运小姐" to listOf("武装战姬"),
        "霞" to listOf("观星者", "狙神"),
        "娜美" to listOf("太空律动", "魔术师"),
        "卡尔玛" to listOf("暗星", "旅人"),
        "库奇" to listOf("木灵族"),
        "拉莫斯" to listOf("木灵族", "堡垒卫士"),
        "乐芙兰" to listOf("法官", "牧羊人"),
        "索尔" to listOf("霸天机甲", "神谕"),
        "加里奥" to listOf("霸天机甲", "旅人"),
        "千珏" to listOf("新星特攻队", "狙神"),
        "易大师" to listOf("灵能特工", "狂战士"),
        "瑞雯" to listOf("未来战士", "游侠"),
        "塔姆" to listOf("命运祭司", "斗士"),
        "努努" to listOf("观星者", "重装战士"),
        "莫甘娜" to listOf("黑暗魔女"),
        "菲奥娜" to listOf("星神", "幻灵战队", "狂战士"),
        "烬" to listOf("暗星", "灭星尊", "狙神"),
        "娑娜" to listOf("最高指挥官", "灵能特工", "牧羊人"),
        "慎" to listOf("暮光铁壁", "堡垒卫士"),
        "布里茨" to listOf("汪星机器人", "太空律动", "重装战士"),
        "薇古丝" to listOf("末日使者"),
        "格雷福斯" to listOf("军工一号"),
        "劫" to listOf("天煞"),
        "巴德" to listOf("木灵族", "神谕"),
    )

    private val traitAlias = mapOf("新星特工队" to "新星特攻队")
    fun normTrait(n: String): String = traitAlias[n] ?: n

    fun shared(a: String, b: String): Int {
        val ta = traits[a] ?: return 0; val tb = traits[b] ?: return 0
        val nb = tb.map { normTrait(it) }.toSet()
        return ta.count { normTrait(it) in nb }
    }
}