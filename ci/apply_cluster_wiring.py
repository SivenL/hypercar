#!/usr/bin/env python3
"""把表盘模块接进 hypercar 既有界面，并修正 Kotlin 成员扩展函数的调用语法。

幂等：已接过则跳过；锚点找不到或命中多次直接失败，避免静默改错。
"""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parent.parent
PKG = "app/src/main/java/io/github/hypercar"
SETTINGS = ROOT / PKG / "settings/SettingsStore.kt"
HOME = ROOT / PKG / "carui/CarHomeScreen.kt"
UI = ROOT / PKG / "ui/screens/SettingsScreen.kt"
CATALOG = ROOT / PKG / "cluster/ThemeCatalog.kt"
SCREEN = ROOT / PKG / "cluster/ClusterScreen.kt"
CLUSTER_DIR = ROOT / PKG / "cluster"


def read(p: Path) -> str:
    return p.read_text(encoding="utf-8")


def write(p: Path, text: str) -> None:
    p.write_text(text, encoding="utf-8")


def patch(path: Path, old: str, new: str, marker: str) -> None:
    text = read(path)
    if marker in text:
        print(f"[skip] {path.name}: {marker}")
        return
    if old not in text:
        sys.exit(f"[fail] {path.name}: 找不到待替换片段 {old[:60]!r}")
    write(path, text.replace(old, new))
    print(f"[ok] {path.name}: {marker}")


def insert_after(path: Path, anchor: str, insert: str, marker: str) -> None:
    text = read(path)
    if marker in text:
        print(f"[skip] {path.name}: 已接线")
        return
    n = text.count(anchor)
    if n != 1:
        sys.exit(f"[fail] {path.name}: 锚点命中 {n} 次，需 1 次")
    write(path, text.replace(anchor, anchor + insert, 1))
    print(f"[ok] {path.name}: 已插入")


def ensure_import(path: Path, line: str, after: str) -> None:
    text = read(path)
    if line in text:
        return
    if text.count(after) != 1:
        sys.exit(f"[fail] {path.name}: import 锚点异常")
    write(path, text.replace(after, after + line + "\n", 1))
    print(f"[ok] {path.name}: 已加 import {line.strip()}")


# 0a) 成员扩展函数不能用 ClusterText.text(...) 调用，统一改成顶层扩展 clusterText
for kt in sorted(CLUSTER_DIR.glob("*.kt")):
    src = read(kt)
    if "ClusterText.text(" in src:
        write(kt, src.replace("ClusterText.text(", "clusterText("))
        print(f"[ok] {kt.name}: ClusterText.text → clusterText")

# 0b) 同理：Archetypes.draw(...) → with(Archetypes) { draw(...) }
patch(
    CATALOG,
    "        Archetypes.draw(spec.archetype, frame, m, spec.style, spec.artwork)",
    "        with(Archetypes) { draw(spec.archetype, frame, m, spec.style, spec.artwork) }",
    "with(Archetypes)",
)

# 0c) theme.render(...) → renderWith(theme, ...)
patch(SCREEN, "theme.render(", "renderWith(theme, ", "renderWith(theme")

# 1) 设置键
insert_after(
    SETTINGS,
    '    var carSource: String\n        get() = p().getString("car_source", "car_ui") ?: "car_ui"\n'
    '        set(v) = p().edit().putString("car_source", v).apply()',
    '\n\n'
    '    /** 仪表盘模式：开启后自绘虚拟屏改画电动车表盘（而不是车机首页）。 */\n'
    '    var clusterEnabled: Boolean\n'
    '        get() = p().getBoolean("cluster_enabled", false)\n'
    '        set(v) = p().edit().putBoolean("cluster_enabled", v).apply()\n\n'
    '    /** 当前表盘主题 id，取值见 io.github.hypercar.cluster.ClusterThemes.all。 */\n'
    '    var clusterThemeId: String\n'
    '        get() = p().getString("cluster_theme_id", "apex") ?: "apex"\n'
    '        set(v) = p().edit().putString("cluster_theme_id", v).apply()',
    "clusterThemeId",
)

# 2) 自绘页面分流 + import
insert_after(
    HOME,
    "fun CarHomeScreen() {",
    '\n'
    '    // 表盘模式：整屏交给自绘表盘（仅「画面来源 = 自绘界面」时生效）\n'
    '    if (SettingsStore.clusterEnabled && SettingsStore.carSource == "car_ui") {\n'
    '        ClusterScreen(theme = ClusterThemes.byId(SettingsStore.clusterThemeId))\n'
    '        return\n'
    '    }',
    "ClusterThemes.byId",
)
ensure_import(HOME, "import io.github.hypercar.cluster.ClusterScreen", "import io.github.hypercar.R\n")
ensure_import(HOME, "import io.github.hypercar.cluster.ClusterThemes", "import io.github.hypercar.cluster.ClusterScreen\n")
ensure_import(HOME, "import io.github.hypercar.settings.SettingsStore", "import io.github.hypercar.cluster.ClusterThemes\n")

# 3) 设置页：开关 + 31 张缩略图
CLUSTER_SECTION = '''/** 仪表盘模式：开关 + 31 套表盘主题横向选择（缩略图是真实绘制出的单帧）。 */
@Composable
private fun ClusterSection(connected: Boolean) {
    var enabled by remember { mutableStateOf(SettingsStore.clusterEnabled) }
    var themeId by remember { mutableStateOf(SettingsStore.clusterThemeId) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = "仪表盘")
        GlassPanel(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("投屏表盘", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "把雅迪仪表当成自定义表盘（需画面来源 = Hypercar 界面）",
                        color = TextSecondary, style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = enabled,
                    enabled = !connected,
                    onCheckedChange = {
                        enabled = it
                        SettingsStore.clusterEnabled = it
                        SettingsRevision.bump()
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(io.github.hypercar.cluster.ClusterThemes.all, key = { it.id }) { theme ->
                    val selected = theme.id == themeId
                    Column(
                        Modifier.width(150.dp).clickable(enabled = !connected) {
                            themeId = theme.id
                            SettingsStore.clusterThemeId = theme.id
                            SettingsRevision.bump()
                        },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        io.github.hypercar.cluster.ClusterPreview(
                            theme = theme,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(androidx.compose.ui.graphics.Color.Black)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ElectricCyan else TextSecondary.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                        )
                        Text(
                            theme.name,
                            color = if (selected) ElectricCyan else TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CarSourceSection('''

_ui = read(UI)
if "private fun ClusterSection" not in _ui:
    _anchor = "@Composable\nfun CarSourceSection("
    if _ui.count(_anchor) != 1:
        sys.exit("[fail] SettingsScreen.kt: CarSourceSection 锚点异常")
    write(UI, _ui.replace(_anchor, CLUSTER_SECTION, 1))
    print("[ok] SettingsScreen.kt: 已插入 ClusterSection")
else:
    print("[skip] SettingsScreen.kt: ClusterSection 已存在")

insert_after(
    UI,
    "                if (current == \"car_ui\") {\n                    SelfCallAudioSwitch(!connected)",
    "\n                    Spacer(Modifier.height(8.dp))\n                    ClusterSection(!connected)",
    "ClusterSection(!connected)",
)

ensure_import(UI, "import androidx.compose.foundation.lazy.LazyRow", "import androidx.compose.foundation.verticalScroll\n")
ensure_import(UI, "import androidx.compose.foundation.lazy.items", "import androidx.compose.foundation.lazy.LazyRow\n")

print("接线完成")
