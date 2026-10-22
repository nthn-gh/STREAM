// Generates app/src/main/java/com/tech/stream/ui/icons/StreamIcons.kt from Lucide's icon data.
//
//   node tools/gen-stream-icons.mjs <path to node_modules/lucide-vue-next/dist/esm/icons>
//
// The icon data is read from the lucide-vue-next package (ISC licence, the same version the
// therapist portal uses, so web and Android draw the identical glyphs). Only the icons listed
// below are emitted. The mapping (semantic name -> Lucide icon) is the one in the portal repo's
// docs/icon-set.md; add a row there before adding one here.
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'

const iconsDir = process.argv[2]
if (!iconsDir) {
  console.error('usage: node tools/gen-stream-icons.mjs <lucide-vue-next dist/esm/icons dir>')
  process.exit(1)
}

// [Kotlin name, lucide file name, mirrors in right-to-left layouts]
const ICONS = [
  ['Dashboard', 'layout-dashboard'], ['Home', 'house'], ['Patients', 'users'], ['Person', 'user'],
  ['PersonAdd', 'user-plus'], ['Add', 'plus'], ['Exercise', 'dumbbell'], ['AssignPlan', 'clipboard-check'],
  ['Activity', 'activity'], ['Play', 'play'], ['Pause', 'pause'], ['Stop', 'square'], ['Repeat', 'repeat'],
  ['Refresh', 'refresh-cw'], ['Notifications', 'bell'], ['NotificationImportant', 'bell-ring'],
  ['Message', 'message-square'], ['Email', 'mail'], ['EmailRead', 'mail-check'], ['Send', 'send', true],
  ['Search', 'search'], ['Settings', 'settings'], ['LogOut', 'log-out', true],
  ['ArrowBack', 'arrow-left', true], ['ArrowForward', 'arrow-right', true], ['ChevronRight', 'chevron-right', true],
  ['Close', 'x'], ['Check', 'check'], ['CheckCircle', 'circle-check'], ['Warning', 'triangle-alert'],
  ['Error', 'circle-alert'], ['Info', 'info'], ['Help', 'circle-question-mark'], ['Visibility', 'eye'],
  ['VisibilityOff', 'eye-off'], ['Lock', 'lock'], ['Key', 'key-round'], ['ExpandMore', 'chevron-down'],
  ['ExpandLess', 'chevron-up'], ['Report', 'file-text'], ['ProgressChart', 'chart-column'],
  ['TrendingUp', 'trending-up'], ['TrendingDown', 'trending-down'], ['Calendar', 'calendar'],
  ['CalendarOff', 'calendar-x'], ['Clock', 'clock'], ['Alarm', 'alarm-clock'], ['Timer', 'timer'],
  ['Admin', 'shield-check'], ['Shield', 'shield'], ['Camera', 'camera'], ['VideoPlay', 'circle-play'],
  ['Hospital', 'hospital'], ['Clinician', 'stethoscope'], ['MedicalInfo', 'file-heart'],
  ['Accessibility', 'accessibility'], ['Seating', 'armchair'], ['Birthday', 'cake'], ['IdCard', 'id-card'],
  ['Favorite', 'heart'], ['Streak', 'flame'], ['Achievement', 'trophy'], ['Tip', 'lightbulb'],
  ['Goal', 'target'], ['Brain', 'brain'], ['Phone', 'phone'], ['AddNote', 'file-plus'], ['Dot', 'circle'],
  ['SpaceBar', 'space'],
]

const num = (n) => String(Math.round(Number(n) * 1000) / 1000)

function shapeToPath(tag, a) {
  switch (tag) {
    case 'path':
      return a.d
    case 'circle': {
      const cx = +a.cx, cy = +a.cy, r = +a.r
      return `M${num(cx - r)} ${num(cy)}a${num(r)} ${num(r)} 0 1 0 ${num(2 * r)} 0a${num(r)} ${num(r)} 0 1 0 ${num(-2 * r)} 0`
    }
    case 'ellipse': {
      const cx = +a.cx, cy = +a.cy, rx = +a.rx, ry = +a.ry
      return `M${num(cx - rx)} ${num(cy)}a${num(rx)} ${num(ry)} 0 1 0 ${num(2 * rx)} 0a${num(rx)} ${num(ry)} 0 1 0 ${num(-2 * rx)} 0`
    }
    case 'line':
      return `M${a.x1} ${a.y1}L${a.x2} ${a.y2}`
    case 'polyline':
    case 'polygon': {
      const pts = a.points.trim().split(/[\s,]+/).map(Number)
      let d = `M${pts[0]} ${pts[1]}`
      for (let i = 2; i < pts.length; i += 2) d += `L${pts[i]} ${pts[i + 1]}`
      return tag === 'polygon' ? d + 'Z' : d
    }
    case 'rect': {
      const x = +(a.x ?? 0), y = +(a.y ?? 0), w = +a.width, h = +a.height
      const rx = Math.min(+(a.rx ?? a.ry ?? 0), w / 2), ry = Math.min(+(a.ry ?? a.rx ?? 0), h / 2)
      if (!rx && !ry) return `M${x} ${y}h${w}v${h}h${-w}Z`
      return `M${num(x + rx)} ${y}h${num(w - 2 * rx)}a${num(rx)} ${num(ry)} 0 0 1 ${num(rx)} ${num(ry)}v${num(h - 2 * ry)}a${num(rx)} ${num(ry)} 0 0 1 ${num(-rx)} ${num(ry)}h${num(-(w - 2 * rx))}a${num(rx)} ${num(ry)} 0 0 1 ${num(-rx)} ${num(-ry)}v${num(-(h - 2 * ry))}a${num(rx)} ${num(ry)} 0 0 1 ${num(rx)} ${num(-ry)}Z`
    }
    default:
      throw new Error(`unsupported shape <${tag}>`)
  }
}

function loadIcon(file) {
  const src = readFileSync(join(iconsDir, `${file}.js`), 'utf8')
  const m = src.match(/createLucideIcon\("[^"]+",\s*(\[[\s\S]*?\])\);/)
  if (!m) throw new Error(`cannot read ${file}`)
  const nodes = new Function(`return ${m[1]}`)()
  return nodes.map(([tag, attrs]) => shapeToPath(tag, attrs))
}

const pkg = JSON.parse(readFileSync(join(iconsDir, '..', '..', '..', 'package.json'), 'utf8'))

const entries = ICONS.map(([name, file, mirror]) => {
  const paths = loadIcon(file)
  const args = paths.map((d) => `        "${d}"`).join(',\n')
  return `    /** Lucide \`${file}\`. */\n    val ${name}: ImageVector by lazy {\n      lucide(\n        "${name}", ${mirror ? 'true' : 'false'},\n${args}\n      )\n    }`
})

const out = `package com.tech.stream.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// GENERATED by tools/gen-stream-icons.mjs from lucide-vue-next ${pkg.version} (ISC licence, see
// docs/third-party.md). Do not edit by hand: change the list in the generator and re-run it.

/** Icon sizes (same rule as the portal's docs/icon-set.md). */
object IconSize {
    /** Table cells and inline with small text. */
    val Small = 16.dp
    /** Navigation, and buttons that also have a text label. */
    val Medium = 20.dp
    /** Icon-only controls (the control itself is at least 48dp, see StreamButton). */
    val Large = 24.dp
}

/**
 * The single icon set for the app: Lucide, outline, 2px stroke on a 24 grid, drawn in the colour the
 * [androidx.compose.material3.Icon] tints it with (LocalContentColor by default).
 *
 * A decorative icon next to a visible label takes \`contentDescription = null\`; an icon-only control
 * names the action in its contentDescription. Directional icons mirror in right-to-left layouts.
 */
object StreamIcons {
${entries.join('\n\n')}
}

private fun lucide(name: String, autoMirror: Boolean, vararg paths: String): ImageVector =
    ImageVector.Builder(
        name = "Lucide.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply {
        for (d in paths) {
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()
`

writeFileSync('app/src/main/java/com/tech/stream/ui/icons/StreamIcons.kt', out)
console.log(`wrote ${ICONS.length} icons from lucide-vue-next ${pkg.version}`)
