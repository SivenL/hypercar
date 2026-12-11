package io.github.hypercar.cluster

import androidx.compose.ui.graphics.Color

/**
 * 31 套内置主题（对齐 NinebotDash 的官方 16 + 社区 15）。
 *
 * 其中 ApexTitan / MotoSport / WarpTunnel 三套是手写画笔（本包内独立文件），
 * 其余 28 套走「原型 + 样式配置」，见 [ThemeCatalog]。
 *
 * 说明：角色类主题（freedom / asuka / hajimiao / bigfish / claudenoble / sixstars）
 * 的观感来自立绘素材，这里先给几何舞台 + 三挡游标，素材到位后把 [ClusterThemeSpec.artwork]
 * 指向 assets 图片即可替换，不需要改绘制逻辑。
 */
object BuiltInThemes {

    private val white = Color(0xFFF5F7FA)
    private val dimGray = Color(0xFF8B95A1)

    val specs: List<ClusterThemeSpec> = listOf(

        // ── 官方 16 套 ────────────────────────────────────────────────
        ClusterThemeSpec(
            id = "freedom", name = "自由高达 · X10A",
            summary = "蓝粉光翼 + 机甲遮罩 + 档位变色；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF050912), bgAlt = Color(0xFF0C1830),
                primary = white, secondary = Color(0xFF7FD4FF), accent = Color(0xFFFF6FB5), dim = dimGray,
            ),
            artwork = "freedom",
        ),
        ClusterThemeSpec(
            id = "gearshift", name = "脉冲档域",
            summary = "切档瞬间巨字档位 + 液态光幕换色",
            archetype = Archetype.ARC_RACE,
            style = ThemeStyle(
                bg = Color(0xFF07070C), bgAlt = Color(0xFF141026),
                primary = white, secondary = Color(0xFFB79CFF), accent = Color(0xFF6E5BFF), dim = dimGray,
                maxSpeed = 120f,
            ),
        ),
        ClusterThemeSpec(
            id = "puremap", name = "全屏地图",
            summary = "浅色街景铺满整屏，读数收在左上",
            archetype = Archetype.FULL_MAP,
            style = ThemeStyle(
                bg = Color(0xFFEDEFF2), bgAlt = Color(0xFFF7F8FA),
                primary = Color(0xFF12161C), secondary = Color(0xFF2A6BFF), accent = Color(0xFF1B5FD9),
                dim = Color(0xFF6B7480), light = true,
            ),
        ),
        ClusterThemeSpec(
            id = "aurorachord", name = "极光弦澜",
            summary = "丝绸流光帷幕 + 天际光翼 + 单峰潮汐功率脊",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF04100F), bgAlt = Color(0xFF0B2320),
                primary = Color(0xFFEFFFFB), secondary = Color(0xFF35E6C0), accent = Color(0xFF8FFFD8),
                dim = Color(0xFF6F8F88),
            ),
        ),
        ClusterThemeSpec(
            id = "navhud", name = "战机导航",
            summary = "平视座舱，未导航时显示巡航罗盘",
            archetype = Archetype.BAR_HUD,
            style = ThemeStyle(
                bg = Color(0xFF03070A), bgAlt = Color(0xFF0A1620),
                primary = Color(0xFFE8FBFF), secondary = Color(0xFF37E1FF), accent = Color(0xFF37E1FF),
                dim = Color(0xFF5F7A85),
            ),
        ),
        ClusterThemeSpec(
            id = "cockpit", name = "超跑座舱",
            summary = "指针主表 + 副圆功率表 + 金属质感",
            archetype = Archetype.TWIN_DIAL,
            style = ThemeStyle(
                bg = Color(0xFF0A0A0C), bgAlt = Color(0xFF1B1D22),
                primary = Color(0xFFFAFAFA), secondary = Color(0xFFD8DDE3), accent = Color(0xFFFF4D3D),
                dim = Color(0xFF8A9199),
            ),
        ),
        ClusterThemeSpec(
            id = "kinetik", name = "动能竞速",
            summary = "红白居中功率圆环 + 回收槽",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF0B0B0D), bgAlt = Color(0xFF1A1013),
                primary = white, secondary = Color(0xFFFF7A6B), accent = Color(0xFFE8352A),
                dim = Color(0xFF8E8E93),
            ),
        ),
        ClusterThemeSpec(
            id = "blade", name = "锋线竞速",
            summary = "橙黑折线功率条 + 斜体大字",
            archetype = Archetype.ARC_RACE,
            style = ThemeStyle(
                bg = Color(0xFF08080A), bgAlt = Color(0xFF1C1206),
                primary = white, secondary = Color(0xFFFFB020), accent = Color(0xFFFF8A00),
                dim = Color(0xFF95989E), italic = true,
            ),
        ),
        ClusterThemeSpec(
            id = "hyper", name = "超维引擎",
            summary = "分段速度环 + 随里程旋转的装饰外环",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF05080E), bgAlt = Color(0xFF0D1B2A),
                primary = Color(0xFFEAF6FF), secondary = Color(0xFF57C8FF), accent = Color(0xFF2F8BFF),
                dim = Color(0xFF6D7F90),
            ),
        ),
        ClusterThemeSpec(
            id = "cyber", name = "运动霓虹",
            summary = "青紫霓虹速度环，夜骑高对比",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF06040E), bgAlt = Color(0xFF120A26),
                primary = Color(0xFFF2F0FF), secondary = Color(0xFF8A6BFF), accent = Color(0xFF37E1FF),
                dim = Color(0xFF7C739A),
            ),
        ),
        ClusterThemeSpec(
            id = "track", name = "赛道遥测",
            summary = "顶部全宽分段负荷灯带 + 双向计量条",
            archetype = Archetype.BAR_HUD,
            style = ThemeStyle(
                bg = Color(0xFF070708), bgAlt = Color(0xFF15161A),
                primary = white, secondary = Color(0xFF35D07F), accent = Color(0xFFFF3B30),
                dim = Color(0xFF8C9099),
            ),
        ),
        ClusterThemeSpec(
            id = "daylight", name = "极简高亮",
            summary = "白底黑字，正午强光可读",
            archetype = Archetype.MINIMAL,
            style = ThemeStyle(
                bg = Color(0xFFFFFFFF), bgAlt = Color(0xFFF2F3F5),
                primary = Color(0xFF0A0A0A), secondary = Color(0xFF333333), accent = Color(0xFF0A0A0A),
                dim = Color(0xFF6E7480), light = true,
            ),
        ),
        ClusterThemeSpec(
            id = "firefly", name = "流萤 · 萨姆",
            summary = "动态角色主题，需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF07090B), bgAlt = Color(0xFF141A16),
                primary = Color(0xFFF3FFF6), secondary = Color(0xFF7FFFC0), accent = Color(0xFFB6FF4D),
                dim = Color(0xFF74857A),
            ),
            artwork = "firefly",
        ),

        // ── 社区 15 套 ────────────────────────────────────────────────
        ClusterThemeSpec(
            id = "moon", name = "月球",
            summary = "月面承载大车速，光环随负荷冷蓝/暖橙/回收绿联动",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF05070B), bgAlt = Color(0xFF101826),
                primary = Color(0xFFF0F4F8), secondary = Color(0xFF7FB4FF), accent = Color(0xFFBFD6F5),
                dim = Color(0xFF77839A),
            ),
        ),
        ClusterThemeSpec(
            id = "lightdots", name = "光点",
            summary = "纯黑点阵 + 金色光点环，0.32s 一拍脉冲",
            archetype = Archetype.DOT_MATRIX,
            style = ThemeStyle(
                bg = Color(0xFF000000), bgAlt = Color(0xFF0A0A0A),
                primary = Color(0xFFFFD24A), secondary = Color(0xFFFFE79A), accent = Color(0xFFFFC107),
                dim = Color(0xFF6B5B2A),
            ),
        ),
        ClusterThemeSpec(
            id = "pocketarcade", name = "掌上街机",
            summary = "橙色点阵车速 + 像素骑手位",
            archetype = Archetype.DOT_MATRIX,
            style = ThemeStyle(
                bg = Color(0xFF0A0704), bgAlt = Color(0xFF1A1008),
                primary = Color(0xFFFF9E2B), secondary = Color(0xFFFFC46B), accent = Color(0xFFFF7A00),
                dim = Color(0xFF8A5A22),
            ),
        ),
        ClusterThemeSpec(
            id = "coinop", name = "投币乐园",
            summary = "紫色棋盘 + 红橙像素街机",
            archetype = Archetype.DOT_MATRIX,
            style = ThemeStyle(
                bg = Color(0xFF120A20), bgAlt = Color(0xFF1E1030),
                primary = Color(0xFFFF6B4A), secondary = Color(0xFFFFD24A), accent = Color(0xFFB388FF),
                dim = Color(0xFF7B6A99),
            ),
        ),
        ClusterThemeSpec(
            id = "windline", name = "风切线",
            summary = "弯线赛道环绕大字时速 + 双向负载条",
            archetype = Archetype.ARC_RACE,
            style = ThemeStyle(
                bg = Color(0xFF0B0C10), bgAlt = Color(0xFF121A22),
                primary = Color(0xFFF2F6FA), secondary = Color(0xFF5FD3FF), accent = Color(0xFF25A7E0),
                dim = Color(0xFF7C8794),
            ),
        ),
        ClusterThemeSpec(
            id = "orbitalpost", name = "星轨邮局",
            summary = "深蓝夜空 + 月牙刻度环绕中央时速",
            archetype = Archetype.RING,
            style = ThemeStyle(
                bg = Color(0xFF050A18), bgAlt = Color(0xFF0D1730),
                primary = Color(0xFFEFF3FF), secondary = Color(0xFFFFD98A), accent = Color(0xFF7EA6FF),
                dim = Color(0xFF6F7C9A),
            ),
        ),
        ClusterThemeSpec(
            id = "chromaflux", name = "流光速域",
            summary = "透视光轨 + 26 根渐变斜刻度逐格点亮",
            archetype = Archetype.TUNNEL,
            style = ThemeStyle(
                bg = Color(0xFF04060C), bgAlt = Color(0xFF0B1526),
                primary = Color(0xFFF2F8FF), secondary = Color(0xFFFF5FA2), accent = Color(0xFF37E1FF),
                dim = Color(0xFF6E7C92),
            ),
        ),
        ClusterThemeSpec(
            id = "studio4580012345", name = "Ferrari Giallo",
            summary = "金色表盘每格 100W、每 1000W 进虚拟挡",
            archetype = Archetype.BIG_DIAL,
            style = ThemeStyle(
                bg = Color(0xFF0A0906), bgAlt = Color(0xFF1C1708),
                primary = Color(0xFFFFF6DF), secondary = Color(0xFFFFD24A), accent = Color(0xFFFFC400),
                dim = Color(0xFF9A8C5E), maxSpeed = 120f,
            ),
        ),
        ClusterThemeSpec(
            id = "asuka", name = "明日香 · 贰号机",
            summary = "角色呼吸/眨眼/流焰，左翼显示车速与功率；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF0A0507), bgAlt = Color(0xFF1E0A10),
                primary = Color(0xFFFFF3F5), secondary = Color(0xFFFF7A5C), accent = Color(0xFFFF3B30),
                dim = Color(0xFF907076),
            ),
            artwork = "asuka",
        ),
        ClusterThemeSpec(
            id = "hajimiao", name = "哈吉喵",
            summary = "猫娘三挡滑动变阻器动态座舱；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF0B0710), bgAlt = Color(0xFF1A1028),
                primary = Color(0xFFFBF2FF), secondary = Color(0xFFC9A6FF), accent = Color(0xFFFF8FD1),
                dim = Color(0xFF8A7B9E),
            ),
            artwork = "hajimiao",
        ),
        ClusterThemeSpec(
            id = "bigfish", name = "蓝色大肥鱼",
            summary = "深海鲸鱼娘三挡动态座舱；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF03080F), bgAlt = Color(0xFF0A1C2E),
                primary = Color(0xFFEFF9FF), secondary = Color(0xFF6FC8FF), accent = Color(0xFF2E9BE0),
                dim = Color(0xFF6F8497),
            ),
            artwork = "bigfish",
        ),
        ClusterThemeSpec(
            id = "claudenoble", name = "傲娇大小姐",
            summary = "暖橘贵族大小姐三挡动态座舱；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF120A06), bgAlt = Color(0xFF26150C),
                primary = Color(0xFFFFF4EA), secondary = Color(0xFFFFB877), accent = Color(0xFFFF8A3D),
                dim = Color(0xFF967A66),
            ),
            artwork = "claudenoble",
        ),
        ClusterThemeSpec(
            id = "papaya720", name = "McLaren 720S",
            summary = "银环开放式表盘 + 木瓜橙虚拟挡位 + 双翼遥测",
            archetype = Archetype.BIG_DIAL,
            style = ThemeStyle(
                bg = Color(0xFF0B0B0C), bgAlt = Color(0xFF1A1A1C),
                primary = Color(0xFFF7F7F8), secondary = Color(0xFFC9CDD3), accent = Color(0xFFFF7A1A),
                dim = Color(0xFF8C9199),
            ),
        ),
        ClusterThemeSpec(
            id = "outproud", name = "OUT & PROUD",
            summary = "六色光谱几何竞速 + 斜切大车速 + 共享胎压底栏",
            archetype = Archetype.BAR_HUD,
            style = ThemeStyle(
                bg = Color(0xFF08080A), bgAlt = Color(0xFF16161A),
                primary = Color(0xFFFFFFFF), secondary = Color(0xFFFF4D9A), accent = Color(0xFF37E1FF),
                dim = Color(0xFF8A8F98), italic = true,
            ),
        ),
        ClusterThemeSpec(
            id = "sixstars", name = "六星通缉 SIX STARS",
            summary = "迈阿密落日 + 复古漫画座舱 + 六星氮气；需立绘素材",
            archetype = Archetype.CHARACTER_STAGE,
            style = ThemeStyle(
                bg = Color(0xFF0B0616), bgAlt = Color(0xFF231040),
                primary = Color(0xFFFFF2E8), secondary = Color(0xFFFF9E5E), accent = Color(0xFFB388FF),
                dim = Color(0xFF8B7BA6),
            ),
            artwork = "sixstars",
        ),
    )
}
