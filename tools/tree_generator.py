#!/usr/bin/env python3
"""Builds every state of the Bloomit tree: design SVG files and the Kotlin geometry and palettes of the app.

Run from the project root: python3 tools/tree_generator.py (needs: pip install svgelements)
"""
from __future__ import annotations

import math
import os
from dataclasses import dataclass
from typing import Optional

from svgelements import Matrix, Path

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SVG_OUT = os.path.join(ROOT, "design", "trees")
KT_OUT = os.path.join(ROOT, "app", "src", "main", "java", "com", "bloomit", "android", "ui", "tree")

VIEW_W, VIEW_H = 200, 216

# --------------------------------------------------------------------------------------------
# Shapes
# --------------------------------------------------------------------------------------------


@dataclass
class Circle:
    cx: float
    cy: float
    r: float
    top: str        # color role at the top of the gradient
    bottom: str     # color role at the bottom of the gradient


@dataclass
class Shape:
    d: str
    role: str


def fmt(v: float) -> str:
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def clean_d(d: str) -> str:
    """Writes absolute path data with 2 decimals."""
    p = Path(d)
    out = []
    for seg in p.segments():
        name = type(seg).__name__
        if name == "Move":
            out.append(f"M{fmt(seg.end.x)} {fmt(seg.end.y)}")
        elif name == "Line":
            out.append(f"L{fmt(seg.end.x)} {fmt(seg.end.y)}")
        elif name == "CubicBezier":
            out.append(
                f"C{fmt(seg.control1.x)} {fmt(seg.control1.y)} {fmt(seg.control2.x)} {fmt(seg.control2.y)} "
                f"{fmt(seg.end.x)} {fmt(seg.end.y)}"
            )
        elif name == "QuadraticBezier":
            out.append(f"Q{fmt(seg.control.x)} {fmt(seg.control.y)} {fmt(seg.end.x)} {fmt(seg.end.y)}")
        elif name == "Close":
            out.append("Z")
        elif name == "Arc":
            for c in seg.as_cubic_curves():
                out.append(
                    f"C{fmt(c.control1.x)} {fmt(c.control1.y)} {fmt(c.control2.x)} {fmt(c.control2.y)} "
                    f"{fmt(c.end.x)} {fmt(c.end.y)}"
                )
    return "".join(out)


def tf_shape(s, m: Matrix):
    if isinstance(s, Circle):
        x, y = m.point_in_matrix_space((s.cx, s.cy))
        scale = math.sqrt(abs(m.a * m.d - m.b * m.c))
        return Circle(x, y, s.r * scale, s.top, s.bottom)
    p = Path(s.d) * m
    p.reify()
    return Shape(clean_d(p.d()), s.role)


def tf(shapes, m: Matrix):
    return [tf_shape(s, m) for s in shapes]


def scale_about(s: float, x: float, y: float, sy: Optional[float] = None) -> Matrix:
    return Matrix(f"translate({x},{y}) scale({s},{sy if sy is not None else s}) translate({-x},{-y})")


def rotate_about(deg: float, x: float, y: float) -> Matrix:
    return Matrix(f"rotate({deg},{x},{y})")


def translate(dx: float, dy: float) -> Matrix:
    return Matrix(f"translate({dx},{dy})")


# --------------------------------------------------------------------------------------------
# Tree of the mockup (Arbre_Solo.svg) cut into groups
# --------------------------------------------------------------------------------------------

C_LEFT_LOW = Circle(43.3, 125.68, 43.3, "CANOPY_DARK", "CANOPY_DARK_END")
C_RIGHT = Circle(157.36, 95.05, 43.3, "CANOPY_DARK", "CANOPY_DARK_END")
C_LEFT_HIGH = Circle(47.52, 78.15, 39.08, "CANOPY_MID", "CANOPY_MID_END")
C_TOP = Circle(101.39, 52.28, 52.28, "CANOPY_LIGHT", "CANOPY_LIGHT_END")

TRUNK = Shape(
    "M55.4453 127.26L47.5245 133.597L93.9929 180.593L92.801 212.379H114.957L111.947 153.663L161.583 102.442"
    "L155.247 96.1051L111.947 138.349L110.362 88.7124H98.7454L93.9929 164.752L55.4453 127.26Z",
    "TRUNK",
)

GRASS_RIGHT = [
    Shape("M165.5 193C152.9 186.529 147.607 192.025 138.5 203.539C143.362 204.193 148.054 204.971 152.5 205.87"
          "C160.915 201.545 164.185 198.815 165.5 193Z", "GRASS_DARK"),
    Shape("M154.5 164C139.347 164.886 135.366 177.615 129.05 202.443C131.566 202.69 134.053 202.969 136.5 203.278"
          "C150.851 184.46 157.504 174.571 154.5 164Z", "GRASS_MID"),
    Shape("M125 202.075C126.357 202.189 127.708 202.312 129.05 202.443L129.098 202.182C131.832 187.242 133.381 "
          "178.785 125.5 173C119.386 179.272 121.341 187.214 124.634 200.587C124.754 201.076 124.876 201.572 125 "
          "202.075Z", "GRASS_DARK"),
]

GROUND = Shape(
    "M68.4999 202.606C63.0678 203.212 57.8645 203.991 52.9999 204.949C46.2028 206.287 40.0669 207.972 34.8916 "
    "210.015C33.9849 210.373 34.1171 211.629 35.0787 211.789C70.7428 217.726 148.224 217.01 169.381 211.984C170.292 "
    "211.768 170.28 210.611 169.394 210.31C164.373 208.601 158.674 207.119 152.5 205.87C148.054 204.971 143.362 "
    "204.193 138.5 203.539C137.836 203.45 137.17 203.363 136.5 203.278C134.053 202.969 131.566 202.69 129.05 "
    "202.443C127.708 202.312 126.357 202.189 125 202.075C110.73 200.878 95.6735 200.669 81.4999 201.508C80.1582 "
    "201.587 78.8244 201.676 77.4999 201.774C76.8308 201.824 76.1641 201.876 75.4999 201.93C73.6453 202.083 71.8106 "
    "202.253 69.9999 202.443C69.4981 202.496 68.998 202.55 68.4999 202.606Z",
    "GROUND",
)

GRASS_LEFT = [
    Shape("M69.9999 202.443C71.8106 202.253 73.6453 202.083 75.4999 201.93C71.9999 167.5 59.2988 164.032 49.4999 "
          "164.5C48.2271 174.483 55.0647 183.247 64.8324 195.765C66.4798 197.876 68.2106 200.094 69.9999 202.443Z",
          "GRASS_MID"),
    Shape("M40.9999 192.5C42.9999 198.5 45.475 201.512 52.9999 204.949C57.8645 203.991 63.0678 203.212 68.4999 "
          "202.606C59.1157 191.55 52.9999 187.5 40.9999 192.5Z", "GRASS_DARK"),
    Shape("M79.9999 170C73.0328 174.395 72.69 181.625 77.4999 201.774C78.8244 201.676 80.1582 201.587 81.4999 "
          "201.508C85.908 184.751 87.2979 176.32 79.9999 170Z", "GRASS_MID"),
]

BASE_X, BASE_Y = 104.0, 207.0     # foot of the trunk, anchor point of the growth


def grass(scale: float):
    """Grass tufts (right one behind the ground, left one in front), smaller for the first stages."""
    right = tf(GRASS_RIGHT, scale_about(scale, 140, 205))
    left = tf(GRASS_LEFT, scale_about(scale, 62, 204))
    return right, left


# --------------------------------------------------------------------------------------------
# Small parts
# --------------------------------------------------------------------------------------------

LEAF_D = "M0 0C5 -9 18 -13 30 -7C22 3 9 6 0 0Z"          # leaf pointing to the right
SMALL_LEAF_D = "M0 0C2 -4 7 -5 11 -2C8 1.5 3 2 0 0Z"        # fallen leaf


def leaf(x, y, deg, s, role, d=LEAF_D):
    m = Matrix(f"translate({x},{y}) rotate({deg}) scale({s})")
    p = Path(d) * m
    p.reify()
    return Shape(clean_d(p.d()), role)


def flower(x, y, s=1.0, petal="PETAL", center="PETAL_CENTER"):
    out = []
    for i in range(5):
        a = math.radians(-90 + i * 72)
        out.append(Circle(x + math.cos(a) * 4.4 * s, y + math.sin(a) * 4.4 * s, 4.0 * s, petal, petal))
    out.append(Circle(x, y, 2.5 * s, center, center))
    return out


FALLEN_SPOTS = [(48, 208, 18, "FALLEN"), (150, 209, -28, "FALLEN_DARK"), (122, 212, 64, "FALLEN"),
                (82, 212, -12, "FALLEN_DARK"), (166, 211, 40, "FALLEN")]


def fallen_leaves(count=5):
    return [leaf(x, y, deg, 0.9, role, SMALL_LEAF_D) for (x, y, deg, role) in FALLEN_SPOTS[:count]]


FLOWER_SPOTS = [(78, 28, 1.0), (116, 20, 0.95), (128, 58, 1.05), (92, 72, 0.9), (64, 50, 0.95),
                (32, 66, 0.9), (56, 98, 0.85), (150, 72, 1.0), (176, 100, 0.9), (140, 114, 0.85),
                (22, 122, 0.95), (58, 142, 0.85), (104, 42, 0.8)]


# --------------------------------------------------------------------------------------------
# Stages
# --------------------------------------------------------------------------------------------

def stage_tree():
    right, left = grass(1.0)
    return [C_LEFT_LOW, C_RIGHT, TRUNK, C_LEFT_HIGH, C_TOP, *right, GROUND, *left]


def stage_young_tree():
    m = scale_about(0.72, BASE_X, BASE_Y)
    right, left = grass(0.9)
    return [*tf([C_LEFT_LOW, C_RIGHT, TRUNK, C_LEFT_HIGH, C_TOP], m), *right, GROUND, *left]


SAPLING_TRUNK = Shape(
    "M101.5 207L102.4 150L92 140.5L94.6 137.6L102.5 144.2L103 128H107L107.2 146.6L116.6 136.8L119.4 139.6"
    "L107.4 152.6L108.5 207Z",
    "TRUNK",
)


def stage_sapling():
    right, left = grass(0.75)
    canopy = [
        Circle(88, 134, 17, "CANOPY_DARK", "CANOPY_DARK_END"),
        Circle(122, 130, 18, "CANOPY_DARK", "CANOPY_DARK_END"),
        Circle(93, 117, 16, "CANOPY_MID", "CANOPY_MID_END"),
        Circle(108, 108, 22, "CANOPY_LIGHT", "CANOPY_LIGHT_END"),
    ]
    return [canopy[0], canopy[1], SAPLING_TRUNK, canopy[2], canopy[3], *right, GROUND, *left]


STEM = Shape("M102.2 206C101 192 101.6 180 103 166L106.4 166.4C105.2 180 105 192 106.6 206Z", "STEM")


def sprout_leaves(droop=0.0):
    top_x, top_y = 104.6, 168
    left_leaf = leaf(top_x, top_y, 180 + 28 - droop, 0.95, "LEAF_MID")      # to the left, at the top
    right_leaf = leaf(top_x, top_y, -28 + droop, 1.0, "LEAF_LIGHT")
    bud = leaf(top_x, top_y + 1, -86 + droop * 0.6, 0.42, "LEAF_LIGHT")
    return [left_leaf, right_leaf, bud]


def stage_sprout(wilted=False):
    right, left = grass(0.6)
    stem = STEM if not wilted else tf_shape(STEM, Matrix(f"skewX(4)") * translate(-14, 0))
    leaves = sprout_leaves(droop=58 if wilted else 0)
    if wilted:
        leaves = tf(leaves, translate(-2.2, 0.5))
    plant = tf([stem, *leaves], scale_about(1.5, 104.5, 206))
    return [*right, GROUND, *left, *plant]


MOUND = Shape("M74 207C80 196 92 191 104 191C116 191 128 196 134 207Z", "SOIL")
MOUND_SHADE = Shape("M84 207C90 201 97 199 104 199C111 199 118 201 124 207Z", "SOIL_DARK")
SEED = [
    Shape("M104 181C110 181 113 186 113 191.5C113 196 109 198 104 198C99 198 95 196 95 191.5C95 186 98 181 104 181Z",
          "SEED"),
    Shape("M104 181C107 181 109.5 183 110.6 186C106 185 102 186.6 98.6 189.6C98.6 184.6 100.8 181 104 181Z",
          "SEED_LIGHT"),
]
SEED_TIP = [
    leaf(104, 182, -120, 0.42, "LEAF_LIGHT"),
    leaf(104, 182, -62, 0.36, "LEAF_MID"),
]
CRACKS = [
    Shape("M88 205L93 201.6L91.8 199.4L96.6 197.6L97.2 198.8L93.6 200.4L94.6 202.4L89 206Z", "SOIL_DARK"),
    Shape("M116 204.6L112.4 201.6L114.6 199.8L111 198.4L111.8 197.4L116.4 199.4L114.4 201.2L117.2 203.8Z", "SOIL_DARK"),
]


def stage_seed(wilted=False):
    right, left = grass(0.55)
    seed = [MOUND, MOUND_SHADE, *SEED] + (CRACKS if wilted else SEED_TIP)
    return [*right, GROUND, *left, *tf(seed, scale_about(1.35, 104, 207))]


def stage_blooming():
    flowers = []
    for (x, y, s) in FLOWER_SPOTS:
        flowers += flower(x, y, s)
    petals_on_ground = [
        Circle(58, 209, 2.6, "PETAL", "PETAL"), Circle(146, 210, 2.4, "PETAL", "PETAL"),
        Circle(120, 212.5, 2.2, "PETAL", "PETAL"),
    ]
    return [*stage_tree()[:5], *flowers, *stage_tree()[5:], *petals_on_ground]


STAGES = ["SEED", "SPROUT", "SAPLING", "YOUNG_TREE", "TREE", "BLOOMING"]


def build(stage: str, health: str):
    wilted = health == "WILTED"
    if stage == "SEED":
        return stage_seed(wilted)
    if stage == "SPROUT":
        return stage_sprout(wilted)
    if stage == "SAPLING":
        base = stage_sapling()
    elif stage == "YOUNG_TREE":
        base = stage_young_tree()
    elif stage == "TREE":
        base = stage_tree()
    else:
        base = stage_blooming() if not wilted else stage_tree()
    if wilted:
        # The tree bends a little and loses leaves
        canopy_count = 5
        sag = scale_about(1.0, BASE_X, BASE_Y, 0.97)
        base = tf(base[:canopy_count], sag) + base[canopy_count:]
        base = base + fallen_leaves(5 if stage in ("TREE", "BLOOMING") else 3)
    return base


# --------------------------------------------------------------------------------------------
# Palettes
# --------------------------------------------------------------------------------------------

COMMON = {
    "TRUNK": "#A26A4C",
    "GRASS_DARK": "#4E810F",
    "GRASS_MID": "#71A625",
    "GROUND": "#74AC2D",
    "SOIL": "#9A6747",
    "SOIL_DARK": "#7C4E34",
    "SEED": "#C98F5B",
    "SEED_LIGHT": "#E0AE7C",
    "STEM": "#6FA52A",
    "LEAF_LIGHT": "#92C548",
    "LEAF_MID": "#71A625",
    "PETAL": "#FFFFFF",
    "PETAL_CENTER": "#F6C94C",
    "FALLEN": "#C9A040",
    "FALLEN_DARK": "#A97B33",
}

SPECIES = {
    # Oak: exact colors of the Arbre_Solo.svg mockup
    "OAK": {
        "CANOPY_DARK": "#6B9F20", "CANOPY_DARK_END": "#659A18",
        "CANOPY_MID": "#86B541", "CANOPY_MID_END": "#81B643",
        "CANOPY_LIGHT": "#92C548", "CANOPY_LIGHT_END": "#8DC44C",
    },
    "CHERRY": {
        "CANOPY_DARK": "#E27FA6", "CANOPY_DARK_END": "#D9739B",
        "CANOPY_MID": "#EE9DBD", "CANOPY_MID_END": "#EA95B6",
        "CANOPY_LIGHT": "#F7B9D0", "CANOPY_LIGHT_END": "#F4AFC9",
        "TRUNK": "#8A5642", "PETAL": "#FFFFFF", "PETAL_CENTER": "#F48FB1",
    },
    "MAPLE": {
        "CANOPY_DARK": "#D8602B", "CANOPY_DARK_END": "#CC5622",
        "CANOPY_MID": "#EA8636", "CANOPY_MID_END": "#E57F2F",
        "CANOPY_LIGHT": "#F3A642", "CANOPY_LIGHT_END": "#F09E3A",
        "PETAL": "#FFE08A", "PETAL_CENTER": "#D8602B",
    },
    "JACARANDA": {
        "CANOPY_DARK": "#7C63C6", "CANOPY_DARK_END": "#735ABD",
        "CANOPY_MID": "#9881D9", "CANOPY_MID_END": "#927AD4",
        "CANOPY_LIGHT": "#B19DE7", "CANOPY_LIGHT_END": "#AA95E2",
        "PETAL": "#F2ECFF", "PETAL_CENTER": "#F6C94C",
    },
}

WILTED = {
    "CANOPY_DARK": "#A3943E", "CANOPY_DARK_END": "#978836",
    "CANOPY_MID": "#B6A64F", "CANOPY_MID_END": "#AE9E48",
    "CANOPY_LIGHT": "#C6B45C", "CANOPY_LIGHT_END": "#BEAC54",
    "TRUNK": "#8D6851",
    "GRASS_DARK": "#7E7B31",
    "GRASS_MID": "#A09A47",
    "GROUND": "#A8A658",
    "SOIL": "#94735A",
    "SOIL_DARK": "#735540",
    "SEED": "#B39274",
    "SEED_LIGHT": "#C8AB8E",
    "STEM": "#A09A47",
    "LEAF_LIGHT": "#C6B45C",
    "LEAF_MID": "#A89C48",
}

ROLES = ["CANOPY_DARK", "CANOPY_DARK_END", "CANOPY_MID", "CANOPY_MID_END", "CANOPY_LIGHT", "CANOPY_LIGHT_END",
         *COMMON.keys()]


def palette(species: str, health: str) -> dict:
    p = dict(COMMON)
    p.update(SPECIES[species])
    if health == "WILTED":
        p.update(WILTED)
    return p


# --------------------------------------------------------------------------------------------
# Outputs
# --------------------------------------------------------------------------------------------

def to_svg(shapes, pal) -> str:
    defs, body = [], []
    for i, s in enumerate(shapes):
        if isinstance(s, Circle):
            top, bottom = pal[s.top], pal[s.bottom]
            if top == bottom:
                body.append(f'<circle cx="{fmt(s.cx)}" cy="{fmt(s.cy)}" r="{fmt(s.r)}" fill="{top}"/>')
            else:
                gid = f"g{i}"
                defs.append(
                    f'<linearGradient id="{gid}" x1="{fmt(s.cx)}" y1="{fmt(s.cy - s.r)}" x2="{fmt(s.cx)}" '
                    f'y2="{fmt(s.cy + s.r)}" gradientUnits="userSpaceOnUse"><stop stop-color="{top}"/>'
                    f'<stop offset="1" stop-color="{bottom}"/></linearGradient>'
                )
                body.append(f'<circle cx="{fmt(s.cx)}" cy="{fmt(s.cy)}" r="{fmt(s.r)}" fill="url(#{gid})"/>')
        else:
            body.append(f'<path d="{s.d}" fill="{pal[s.role]}"/>')
    return (
        f'<svg width="{VIEW_W}" height="{VIEW_H}" viewBox="0 0 {VIEW_W} {VIEW_H}" fill="none" '
        f'xmlns="http://www.w3.org/2000/svg">\n' + "\n".join(body) +
        ("\n<defs>\n" + "\n".join(defs) + "\n</defs>" if defs else "") + "\n</svg>\n"
    )


def kt_color(hex_color: str) -> str:
    return f"Color(0xFF{hex_color.lstrip('#').upper()})"


def camel(name):
    parts = name.lower().split("_")
    return parts[0] + "".join(p.capitalize() for p in parts[1:])


def to_kotlin_geometry() -> str:
    lines = [
        "// Generated by tools/tree_generator.py, do not edit by hand",
        "package com.bloomit.android.ui.tree",
        "",
        "import com.bloomit.android.data.model.TreeHealth",
        "import com.bloomit.android.data.model.TreeStage",
        "",
        f"/** Shapes of each tree state in a {VIEW_W} by {VIEW_H} frame */",
        "",
        "internal object TreeGeometry {",
        f"    const val VIEWPORT_WIDTH = {VIEW_W}f",
        f"    const val VIEWPORT_HEIGHT = {VIEW_H}f",
        "",
        "    fun shapes(stage: TreeStage, health: TreeHealth): List<TreeShape> = when (health) {",
        "        TreeHealth.HEALTHY -> when (stage) {",
    ]
    for st in STAGES:
        lines.append(f"            TreeStage.{st} -> {camel(st)}Healthy")
    lines += ["        }", "        TreeHealth.WILTED -> when (stage) {"]
    for st in STAGES:
        lines.append(f"            TreeStage.{st} -> {camel(st)}Wilted")
    lines += ["        }", "    }", ""]

    for st in STAGES:
        for health in ("HEALTHY", "WILTED"):
            var = camel(st) + ("Healthy" if health == "HEALTHY" else "Wilted")
            lines.append(f"    private val {var} by lazy {{")
            lines.append("        listOf(")
            for s in build(st, health):
                if isinstance(s, Circle):
                    lines.append(
                        f"            TreeShape.Circle({fmt(s.cx)}f, {fmt(s.cy)}f, {fmt(s.r)}f, "
                        f"TreeRole.{s.top}, TreeRole.{s.bottom}),"
                    )
                else:
                    lines.append(f'            TreeShape.Fill("{s.d}", TreeRole.{s.role}),')
            lines.append("        )")
            lines.append("    }")
            lines.append("")
    lines.append("}")
    return "\n".join(lines) + "\n"


def to_kotlin_palettes() -> str:
    lines = [
        "// Generated by tools/tree_generator.py, do not edit by hand",
        "package com.bloomit.android.ui.tree",
        "",
        "import androidx.compose.ui.graphics.Color",
        "import com.bloomit.android.data.model.TreeHealth",
        "import com.bloomit.android.data.model.TreeSpecies",
        "",
        "/** Colors of each tree species, healthy and wilted */",
        "",
        "internal enum class TreeRole {",
    ]
    lines += [f"    {r}," for r in ROLES]
    lines += ["}", "", "internal object TreePalettes {", ""]
    lines.append("    fun palette(species: TreeSpecies, health: TreeHealth): Map<TreeRole, Color> =")
    lines.append("        if (health == TreeHealth.WILTED) wilted.getValue(species) else healthy.getValue(species)")
    lines.append("")
    for kind in ("healthy", "wilted"):
        lines.append(f"    private val {kind}: Map<TreeSpecies, Map<TreeRole, Color>> by lazy {{")
        lines.append("        mapOf(")
        for sp in SPECIES:
            pal = palette(sp, "WILTED" if kind == "wilted" else "HEALTHY")
            lines.append(f"            TreeSpecies.{sp} to mapOf(")
            for r in ROLES:
                lines.append(f"                TreeRole.{r} to {kt_color(pal[r])},")
            lines.append("            ),")
        lines.append("        )")
        lines.append("    }")
        lines.append("")
    lines.append("}")
    return "\n".join(lines) + "\n"


SPECIES_FILE = {"OAK": "oak", "CHERRY": "cherry", "MAPLE": "maple", "JACARANDA": "jacaranda"}
STAGE_FILE = {"SEED": "1_seed", "SPROUT": "2_sprout", "SAPLING": "3_sapling", "YOUNG_TREE": "4_young_tree",
              "TREE": "5_tree", "BLOOMING": "6_blooming"}


def main():
    os.makedirs(SVG_OUT, exist_ok=True)
    os.makedirs(KT_OUT, exist_ok=True)
    for sp in SPECIES:
        for st in STAGES:
            for health in ("HEALTHY", "WILTED"):
                if sp != "OAK" and health == "WILTED":
                    continue  # wilting looks the same for every species
                name = f"tree_{SPECIES_FILE[sp]}_{STAGE_FILE[st]}{'_wilted' if health == 'WILTED' else ''}.svg"
                with open(os.path.join(SVG_OUT, name), "w") as f:
                    f.write(to_svg(build(st, health), palette(sp, health)))
    with open(os.path.join(KT_OUT, "TreeGeometry.kt"), "w") as f:
        f.write(to_kotlin_geometry())
    with open(os.path.join(KT_OUT, "TreePalettes.kt"), "w") as f:
        f.write(to_kotlin_palettes())
    print("OK:", len([n for n in os.listdir(SVG_OUT) if n.endswith(".svg")]), "SVG")


if __name__ == "__main__":
    main()
