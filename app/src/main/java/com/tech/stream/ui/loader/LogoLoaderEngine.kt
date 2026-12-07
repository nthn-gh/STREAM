package com.tech.stream.ui.loader

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * The STREAM logo loader's motion, with no drawing in it. It is a port of the web portal's
 * `logo-loader.ts` and follows `MOTION_SPEC.md` (stream-frontend/src/components/loader): the same
 * constants, ranges and easing, so both apps play the same animation.
 *
 * Feed it real progress with [setProgress]; call [advance] once per frame with a clock in milliseconds;
 * read the `*Visual` fields to draw. It owns no threads and no Android types, so it is unit-tested with a
 * fake clock.
 *
 * Two numbers drive everything: [target], the real progress last reported (it only ever rises until
 * [resetLoader]), and [visual], what is on screen. [visual] glides toward [target], never backwards and
 * never past it. The completion animation plays once, only when both reach 100.
 */
internal class LogoLoaderEngine(
    /** Multiplier on how fast [visual] catches up with [target] (1 = approved timing). */
    private val speedScale: Float = 1f,
    private val random: Random = Random.Default,
    reducedMotion: Boolean = false,
) {
    enum class Status { Loading, Complete, Error }

    /** `Completing` is reported by [state] between the start of the completion and its end. */
    enum class Phase { Loading, Error, Completing, Complete }

    class State(
        val target: Float,
        val visual: Float,
        val phase: Phase,
        val reducedMotion: Boolean,
        val idle: Boolean,
    )

    /** Called once, on the frame the completion animation finishes. */
    var onComplete: (() -> Unit)? = null

    var reducedMotion: Boolean = reducedMotion
        private set

    // ---------- drawing state: read by LogoLoaderCanvas ----------

    class NodeVisual(val cx: Float, val cy: Float, val r: Float) {
        var opacity = 0f
        var scale = 1f
        /** 0..1 toward the highlight blue. */
        var bright = 0f
        var haloOpacity = 0f
        var haloScale = 1f
        var baseHidden = false
    }

    class LineVisual(val x0: Float, val y0: Float, val x1: Float, val y1: Float) {
        var activeVisible = false
        /** Drawn part of the line, as fractions of its path direction. */
        var drawFrom = 0f
        var drawTo = 0f
        var activeOpacity = 1f
        var baseHidden = false
        var headOpacity = 0f
        var headX = 0f
        var headY = 0f
        var trailOpacity = 0f
        var trailFrom = 0f
        var trailTo = 0f
    }

    val nodes: Array<NodeVisual> = Array(NODE_COUNT) { LogoPaths.NODES[it].let { n -> NodeVisual(n[0], n[1], n[2]) } }
    val lines: Array<LineVisual> = Array(LINE_COUNT) { LogoPaths.LINES[it].let { l -> LineVisual(l[0], l[1], l[2], l[3]) } }

    var networkBaseOpacity = 0f; private set
    var brainBaseOpacity = 0f; private set
    var heartbeatBaseOpacity = 0f; private set
    var outlineOpacity = 0f; private set

    var heartbeatBaseHidden = false; private set
    var heartbeatDrawn = 0f; private set          // 0..1 of the polyline, revealed left to right
    var heartbeatLayerOpacity = 1f; private set
    var heartbeatStroke = TEAL; private set
    var pulseOpacity = 0f; private set
    var pulseX = 0f; private set
    var pulseY = 0f; private set
    var pulseTrailFrom = 0f; private set          // in polyline length units
    var pulseTrailTo = 0f; private set

    var brainActiveOpacity = 0f; private set
    var brainSweepX = -SWEEP_OFF; private set
    var brainBaseHidden = false; private set
    var brainSpotOpacity = 0f; private set

    var centerGlowOpacity = 0f; private set
    var centerGlowRadius = 0f; private set
    var centerGlowColor = BLUE; private set
    var energyOpacity = 0f; private set
    var energyX = TRANSFER_X0; private set
    var energyColor = BLUE; private set
    var warningOpacity = 0f; private set
    var warningX = 0f; private set
    var warningY = 0f; private set
    var warningRadius = 0f; private set

    var logoScale = 1f; private set
    var logoBrightness = 1f; private set
    var haloOpacity = 0f; private set
    var haloScale = 1f; private set
    var completionGlowRadius = 0f; private set
    var completionGlowOpacity = 0f; private set

    // ---------- internals ----------

    private class NodeState(val index: Int) {
        var actP = Float.POSITIVE_INFINITY
        var active = false
        var silent = false
        var actAt = 0.0
        var popAt = -1.0
        var pop: Pop = POPS.normal
    }

    private class Echo(val at: Double, val reverse: Boolean)

    private class LineState(val index: Int, val a: Int, val b: Int) {
        var echo: Echo? = null
    }

    private class Signal(val line: LineState, val from: Int, val to: Int, val s: Float, val e: Float, val reverse: Boolean) {
        var arrived = false
    }

    private val nodeStates = Array(NODE_COUNT) { NodeState(it + 1) }
    private val lineStates: Array<LineState> = Array(LINE_COUNT) { i ->
        val l = LogoPaths.LINES[i]
        LineState(i + 1, nearestNode(l[0], l[1]), nearestNode(l[2], l[3]))
    }
    private val signals: List<Signal> = ROUTE.map { (line, from, to, s, e) ->
        val ls = lineStates[line - 1]
        nodeStates[to - 1].actP = min(nodeStates[to - 1].actP, e)
        Signal(ls, from, to, s, e, reverse = ls.a != from)
    }

    private val heartLength: Float

    /** Distance along the heartbeat polyline at each of its points. */
    val heartbeatCumulative: FloatArray

    init {
        nodeStates[SEED_NODE - 1].actP = SEED_AT
        val pts = LogoPaths.HEARTBEAT
        val n = pts.size / 2
        heartbeatCumulative = FloatArray(n)
        var len = 0f
        for (i in 1 until n) {
            len += hypot(pts[2 * i] - pts[2 * i - 2], pts[2 * i + 1] - pts[2 * i - 1])
            heartbeatCumulative[i] = len
        }
        heartLength = len
    }

    private var target = 0f
    private var visual = 0f
    private var status = Status.Loading
    private var clock = 0.0
    private var lastT = Double.NaN
    private var lastChange = 0.0
    private var errorMix = 0f
    private var flickerLine: LineState? = null
    private var completeAt = -1.0
    private var completed = false
    private var sweepX = -SWEEP_OFF
    private var beatAt = -1e9
    private var nextBeat = 0.0
    private var nextIdle = 0.0

    /** Total length of the heartbeat polyline, for drawing partial segments. */
    val heartbeatLength: Float get() = heartLength

    fun setReducedMotion(reduced: Boolean) {
        reducedMotion = reduced
    }

    /**
     * Real progress, 0..100. The visible animation glides there and never moves backwards; use
     * [resetLoader] to start over. With [immediate] the stages up to the value snap into place without
     * their animations (used by previews and tests); asking for less than is showing resets first.
     */
    fun setProgress(value: Float, immediate: Boolean = false) {
        val v = if (value.isNaN()) 0f else value.coerceIn(0f, 100f)
        if (immediate) {
            if (v < visual) resetLoader()
            visual = max(visual, v)
            target = visual
            syncDiscrete(clock, silent = true)
            if (visual >= 100f) target = 100f
        } else if (v > target) {
            target = v
        }
        lastChange = clock
    }

    fun setStatus(next: Status) {
        when (next) {
            Status.Error -> {
                if (completed || completeAt > 0) return
                status = Status.Error
                flickerLine = signals.lastOrNull { it.arrived }?.line
            }
            Status.Loading -> {
                if (completed) return
                status = Status.Loading
            }
            Status.Complete -> {
                if (status == Status.Error) status = Status.Loading
                setProgress(100f)
            }
        }
    }

    fun recover() = setStatus(Status.Loading)

    /** Start a fresh loading cycle at 0. */
    fun resetLoader() {
        target = 0f
        visual = 0f
        status = Status.Loading
        completed = false
        completeAt = -1.0
        errorMix = 0f
        sweepX = -SWEEP_OFF
        flickerLine = null
        lastChange = clock
        for (nd in nodeStates) {
            nd.active = false
            nd.silent = false
            nd.popAt = -1.0
        }
        for (s in signals) s.arrived = false
        for (l in lineStates) l.echo = null
    }

    fun state(): State = State(
        target = target,
        visual = visual,
        phase = when {
            completed -> Phase.Complete
            completeAt > 0 -> Phase.Completing
            status == Status.Error -> Phase.Error
            else -> Phase.Loading
        },
        reducedMotion = reducedMotion,
        idle = !completed && clock - lastChange > IDLE_AFTER_MS && target - visual < 0.05f,
    )

    // ---------- frame ----------

    /** Advance to [nowMs] (a monotonic clock in milliseconds) and recompute everything to draw. */
    fun advance(nowMs: Double) {
        val now = nowMs
        clock = now
        if (lastT.isNaN()) {
            lastT = now
            lastChange = now
        }
        val dt = min(0.05, (now - lastT) / 1000.0).toFloat()
        lastT = now
        val isError = status == Status.Error
        val reduced = reducedMotion

        // Glide the visible progress toward the real target; never backwards, never ahead of it.
        if (visual < target) {
            val d = target - visual
            val speed = (d * 2.2f).coerceIn(5f, 42f) * speedScale * (if (isError) 0.12f else 1f)
            visual = min(target, visual + speed * dt)
        }
        errorMix += ((if (isError) 1f else 0f) - errorMix) * min(1f, dt * 3f)
        syncDiscrete(now, silent = false)

        if (!completed && completeAt < 0 && target >= 100f && visual >= 100f && !isError) {
            completeAt = now + COMPLETE_ANTICIPATION_MS
        }

        val breath = 1f + 0.1f * sin(((now / 5200.0) * PI * 2).toFloat())
        networkBaseOpacity = LEVEL_NETWORK * breath
        brainBaseOpacity = LEVEL_BRAIN * breath
        heartbeatBaseOpacity = LEVEL_HEARTBEAT * breath
        outlineOpacity = lerp(LEVEL_OUTLINE * breath, 1f, easeInOutSine(ramp(visual, 66f, 96f)))

        // Idle activity: never touches progress.
        val idle = !completed && completeAt < 0 && now - lastChange > IDLE_AFTER_MS && target - visual < 0.05f
        if (idle && !reduced && now >= nextIdle) {
            nextIdle = now + (1700 + random.nextDouble() * 1500) * (if (isError) 1.8 else 1.0)
            val drawn = signals.filter { it.arrived && nodeStates[it.from - 1].active && nodeStates[it.to - 1].active }
            val actives = nodeStates.filter { it.active }
            if (drawn.isNotEmpty() && random.nextDouble() < 0.55) {
                val l = drawn[random.nextInt(drawn.size)].line
                val rev = random.nextDouble() < 0.5
                l.echo = Echo(now, rev)
                pulse(nodeStates[(if (rev) l.a else l.b) - 1], POPS.idle, now, 820.0)
            } else if (actives.isNotEmpty()) {
                pulse(actives[random.nextInt(actives.size)], POPS.idle, now)
            }
        }

        updateNodes(now, reduced)
        updateLines(now, reduced)
        updateEnergy(now, reduced)
        updateHeartbeatAndBrain(now, reduced, isError)
        updateCompletion(now, reduced)
    }

    private fun pulse(nd: NodeState, kind: Pop, now: Double, delay: Double = 0.0) {
        nd.popAt = now + delay
        nd.pop = kind
    }

    private fun activate(nd: NodeState, now: Double, silent: Boolean) {
        nd.active = true
        nd.silent = silent
        nd.actAt = now
        if (silent) return
        pulse(nd, if (nd.index == CONVERGE_NODE) POPS.big else POPS.normal, now)
        if (nd.index == CONVERGE_NODE) {
            CONVERGE_NEIGHBOURS.forEachIndexed { i, k -> pulse(nodeStates[k - 1], POPS.soft, now, 140.0 + i * 70.0) }
        }
    }

    private fun syncDiscrete(now: Double, silent: Boolean) {
        for (nd in nodeStates) if (!nd.active && visual >= nd.actP) activate(nd, now, silent)
        for (s in signals) {
            if (!s.arrived && visual >= s.e) {
                s.arrived = true
                if (!silent && nodeStates[s.to - 1].actP < s.e - 1e-3f) pulse(nodeStates[s.to - 1], POPS.soft, now)
            }
        }
    }

    private fun updateNodes(now: Double, reduced: Boolean) {
        val pre = FloatArray(NODE_COUNT + 1)
        if (visual < SEED_AT) pre[SEED_NODE] = 0.3f * ramp(visual, 6f, SEED_AT)
        for (s in signals) {
            val t = ramp(visual, s.s, s.e)
            if (t > 0.7f && t < 1f) pre[s.to] = max(pre[s.to], 0.3f * ramp(t, 0.7f, 1f))
        }
        var frontier: NodeState? = null
        for (nd in nodeStates) {
            var s = 1f
            var bright = 0f
            var hs = 1f
            var ho = 0f
            val op = if (nd.active) {
                if (nd.silent || reduced) clamp(((now - nd.actAt) / (if (reduced) 450.0 else 1.0)).toFloat())
                else clamp(((now - nd.actAt) / 140.0).toFloat())
            } else 0f
            val age = now - nd.popAt
            if (nd.popAt > 0 && age >= 0 && age < nd.pop.dur * 1.4) {
                val env = popEnv((age / nd.pop.dur).toFloat())
                s = 1f + (nd.pop.peak - 1f) * env
                bright = env * 0.42f
                val hu = clamp((age / (nd.pop.dur * 1.4)).toFloat())
                hs = 1f + (nd.pop.halo - 1f) * easeOutCubic(hu)
                ho = nd.pop.hop * (1f - hu).pow(1.6f)
            }
            val anticipation = pre[nd.index]
            if (!nd.active && anticipation > 0f) {
                ho = max(ho, anticipation)
                hs = max(hs, 1.35f)
            }
            if (reduced) {
                s = 1f
                ho = 0f
                bright *= 0.5f
            }
            val v = nodes[nd.index - 1]
            v.opacity = op
            v.scale = s
            v.bright = bright
            v.haloOpacity = ho
            v.haloScale = hs
            v.baseHidden = op >= 1f
            val f = frontier
            if (nd.active && (f == null || nd.actP > f.actP)) frontier = nd
        }
        val front = frontier
        if (front != null && errorMix > 0.01f) {
            val nv = nodes[front.index - 1]
            warningX = nv.cx
            warningY = nv.cy
            warningRadius = nv.r + 17f
            warningOpacity = errorMix * (0.45f + 0.2f * sin((now / 650.0).toFloat()))
        } else {
            warningOpacity = 0f
        }
    }

    private fun updateLines(now: Double, reduced: Boolean) {
        for (lv in lines) {
            lv.headOpacity = 0f
            lv.trailOpacity = 0f
        }
        for (s in signals) {
            val ls = s.line
            val lv = lines[ls.index - 1]
            val te = signalEase(ramp(visual, s.s, s.e))
            lv.activeVisible = te > 0f
            if (reduced) {
                lv.drawFrom = 0f
                lv.drawTo = 1f
                lv.activeOpacity = te
            } else {
                // dashoffset 1 - te (forward) / -(1 - te) (reverse) on a path of length 1
                if (s.reverse) {
                    lv.drawFrom = 1f - te
                    lv.drawTo = 1f
                } else {
                    lv.drawFrom = 0f
                    lv.drawTo = te
                }
                lv.activeOpacity = 1f
            }
            if (ls === flickerLine && errorMix > 0.01f) {
                val f = 0.5f + 0.5f * sin((now / 190.0).toFloat()) * sin((now / 530.0).toFloat())
                lv.activeOpacity = 1f - errorMix * 0.62f * clamp((f - 0.35f) / 0.4f)
            }
            lv.baseHidden = te >= 1f

            var ht = -1f
            var rev = s.reverse
            var gain = 1f
            val echo = ls.echo
            if (!reduced && te > 0f && te < 1f) {
                ht = te
            } else if (!reduced && echo != null && now - echo.at < 820) {
                ht = easeInOutSine(((now - echo.at) / 820.0).toFloat())
                rev = echo.reverse
                gain = 0.5f
            }
            if (ht >= 0f) {
                val f = if (rev) 1f - ht else ht
                val fade = gain * clamp(min(ht / 0.08f, (1f - ht) / 0.07f))
                lv.headX = lerp(lv.x0, lv.x1, f)
                lv.headY = lerp(lv.y0, lv.y1, f)
                lv.headOpacity = fade
                // dash 0.22 long: forward covers [ht - 0.22, ht]; reverse covers [1 - ht, 1 - ht + 0.22]
                if (rev) {
                    lv.trailFrom = 1f - ht
                    lv.trailTo = min(1f, 1f - ht + TRAIL_LENGTH)
                } else {
                    lv.trailFrom = max(0f, ht - TRAIL_LENGTH)
                    lv.trailTo = ht
                }
                lv.trailOpacity = fade * 0.85f
            }
        }
    }

    private fun updateEnergy(now: Double, reduced: Boolean) {
        val ct = ramp(visual, TRANSFER_START, TRANSFER_END)
        val charge = ramp(visual, 56f, 62f)
        centerGlowColor = energyColorAt(ct * 0.6f)
        centerGlowOpacity = 0.85f * easeOutCubic(ramp(visual, 56f, 59.5f)) * (1f - 0.82f * ramp(visual, 65f, 72f))
        val c7 = nodes[CONVERGE_NODE - 1]
        val wobble = if (reduced) 0f else (0.08f + 0.1f * charge) * sin((now / (520.0 - 200.0 * charge)).toFloat())
        centerGlowRadius = c7.r * (1.85f + wobble)
        if (!reduced && visual > TRANSFER_START && visual < TRANSFER_END + 0.6f) {
            energyColor = energyColorAt(ct)
            energyX = lerp(TRANSFER_X0, TRANSFER_X1, easeInOutSine(ct))
            energyOpacity = ramp(visual, TRANSFER_START, TRANSFER_START + 1.2f) * (1f - ramp(visual, TRANSFER_END, TRANSFER_END + 0.6f))
        } else {
            energyOpacity = 0f
        }
    }

    /** The point [distance] units along the heartbeat polyline. */
    fun pointAt(distance: Float): Pair<Float, Float> {
        val pts = LogoPaths.HEARTBEAT
        val d = distance.coerceIn(0f, heartLength)
        for (i in 1 until heartbeatCumulative.size) {
            if (d <= heartbeatCumulative[i] || i == heartbeatCumulative.size - 1) {
                val seg = heartbeatCumulative[i] - heartbeatCumulative[i - 1]
                val t = if (seg == 0f) 0f else (d - heartbeatCumulative[i - 1]) / seg
                return lerp(pts[2 * i - 2], pts[2 * i], t) to lerp(pts[2 * i - 1], pts[2 * i + 1], t)
            }
        }
        return pts[0] to pts[1]
    }

    private fun updateHeartbeatAndBrain(now: Double, reduced: Boolean, isError: Boolean) {
        val hp = ramp(visual, HEART_START, HEART_END)
        heartbeatDrawn = hp
        heartbeatBaseHidden = hp >= 1f
        heartbeatLayerOpacity = 1f - 0.5f * errorMix

        var headT = -1f
        var headOp = 0f
        if (!reduced && hp > 0f && hp < 1f) {
            headT = hp
            headOp = clamp(min(hp / 0.03f, (1f - hp) / 0.05f))
        } else if (!reduced && hp >= 1f && !completed && completeAt < 0) {
            if (now >= nextBeat) {
                beatAt = now
                nextBeat = now + (if (isError) 4800 else 2800)
            }
            val dur = if (isError) 1500.0 else 1050.0
            val a = now - beatAt
            if (a < dur) {
                headT = (a / dur).toFloat()
                headOp = (if (isError) 0.35f else 0.75f) * clamp(min(headT / 0.1f, (1f - headT) / 0.1f))
            }
        }
        var cu = -1f
        if (completeAt > 0 && now >= completeAt) cu = clamp(((now - completeAt) / COMPLETE_MS).toFloat())
        if (cu >= 0f && !reduced && cu < 0.55f) {
            headT = cu / 0.55f
            headOp = clamp(min(headT / 0.06f, (1f - headT) / 0.12f))
        }
        completionPhase = cu

        var hx = 0f
        var hy = 0f
        if (headT >= 0f) {
            val (px, py) = pointAt(headT * heartLength)
            hx = px
            hy = py
            pulseX = hx
            pulseY = hy
            pulseTrailFrom = max(0f, headT * heartLength - HEART_TRAIL)
            pulseTrailTo = headT * heartLength
        }
        pulseOpacity = headOp

        // Brain illumination follows the pulse.
        if (hp > 0f && hp < 1f) sweepX = max(sweepX, pointAt(hp * heartLength).first)
        if (hp >= 1f) sweepX = SWEEP_OFF
        val brainLevel = if (visual < HEART_START) 0f else lerp(0.62f, 1f, ramp(visual, HEART_END, BRAIN_FULL))
        brainActiveOpacity = brainLevel
        brainSweepX = sweepX
        brainBaseHidden = brainLevel >= 1f && sweepX > 2000f
        brainSpotOpacity = headOp * 0.5f * (1f - 0.4f * errorMix)
        spotX = hx
        spotY = hy
    }

    var spotX = 0f; private set
    var spotY = 0f; private set
    private var completionPhase = -1f

    private fun updateCompletion(now: Double, reduced: Boolean) {
        val cu = completionPhase
        if (cu < 0f) {
            logoScale = 1f
            logoBrightness = 1f
            heartbeatStroke = TEAL
            haloOpacity = 0f
            haloScale = 1f
            completionGlowOpacity = 0f
            return
        }
        // One strong heartbeat, brighten, scale up ~7% and settle, glow expands.
        val env = if (cu < 0.3f) easeOutCubic(cu / 0.3f) else 1f - 0.75f * easeInOutSine((cu - 0.3f) / 0.7f)
        logoScale = when {
            reduced -> 1f
            cu < 0.36f -> 1f + 0.07f * easeOutCubic(cu / 0.36f)
            else -> 1f + 0.07f * (1f - easeInOutSine((cu - 0.36f) / 0.64f))
        }
        logoBrightness = 1f + 0.24f * env
        heartbeatStroke = mix(TEAL, TEAL_HI, if (reduced) 0f else env * 0.55f)
        haloOpacity = 0.75f * env
        haloScale = 0.85f + 0.25f * easeOutCubic(cu)
        completionGlowRadius = if (reduced) 560f else 60f + 500f * easeOutCubic(cu)
        completionGlowOpacity = 0.6f * env
        if (cu >= 1f && !completed) {
            completed = true
            status = Status.Complete
            onComplete?.invoke()
        }
    }

    companion object {
        const val NODE_COUNT = 12
        const val LINE_COUNT = 26

        // ARGB colours of the approved artwork and the effect palette.
        const val BLUE = 0xFF24A3DF.toInt()
        const val BLUE_HI = 0xFFA9DEF8.toInt()
        const val CYAN = 0xFF3ACDE4.toInt()
        const val TEAL = 0xFF19A99D.toInt()
        const val TEAL_HI = 0xFFA2F0E5.toInt()
        const val AMBER = 0xFFE6A54A.toInt()

        /** Resting brightness of the dormant logo, per layer. */
        const val LEVEL_NETWORK = 0.26f
        const val LEVEL_BRAIN = 0.25f
        const val LEVEL_HEARTBEAT = 0.2f
        const val LEVEL_OUTLINE = 0.24f

        private const val SEED_NODE = 2
        private const val SEED_AT = 10f
        private const val CONVERGE_NODE = 7
        private val CONVERGE_NEIGHBOURS = intArrayOf(1, 3, 5, 9, 10)
        private const val TRANSFER_START = 62f
        private const val TRANSFER_END = 70f
        private const val TRANSFER_X0 = 567.743f
        private const val TRANSFER_X1 = 647.783f
        const val TRANSFER_Y = 582.8f
        private const val HEART_START = 70f
        private const val HEART_END = 90f
        private const val HEART_TRAIL = 230f
        private const val BRAIN_FULL = 98f
        private const val TRAIL_LENGTH = 0.22f
        private const val SWEEP_OFF = 1e4f
        const val COMPLETE_MS = 760.0
        const val COMPLETE_ANTICIPATION_MS = 140.0
        const val IDLE_AFTER_MS = 2600.0

        /** [line, fromNode, toNode, startProgress, endProgress] over the real topology. */
        private val ROUTE: List<Route> = listOf(
            Route(4, 2, 3, 11f, 15f), Route(5, 2, 4, 12f, 16.5f),
            Route(7, 3, 5, 15.5f, 20.5f), Route(9, 4, 5, 17.5f, 22f), Route(2, 3, 1, 18f, 22.5f), Route(10, 4, 6, 19f, 24f),
            Route(6, 3, 4, 21f, 25f), Route(11, 5, 6, 23f, 27f), Route(1, 1, 2, 23.5f, 27.5f),
            Route(13, 5, 8, 25f, 30.5f), Route(14, 5, 9, 26f, 31.5f), Route(15, 6, 8, 27f, 32f), Route(16, 6, 9, 28f, 33.5f),
            Route(19, 8, 9, 33f, 37f), Route(20, 8, 11, 34f, 39.5f), Route(22, 9, 11, 35f, 40f), Route(23, 9, 12, 36f, 43f),
            Route(21, 9, 10, 37f, 42.5f),
            Route(26, 11, 12, 42f, 46f), Route(24, 10, 11, 43.5f, 47.5f), Route(25, 10, 12, 45f, 49f),
            Route(3, 1, 7, 47f, 56f), Route(18, 10, 7, 49f, 56f), Route(8, 3, 7, 49.5f, 56f), Route(12, 5, 7, 51f, 56f),
            Route(17, 9, 7, 51.5f, 56f),
        )

        private data class Route(val line: Int, val from: Int, val to: Int, val start: Float, val end: Float)

        class Pop(val dur: Double, val peak: Float, val halo: Float, val hop: Float)

        private object POPS {
            val big = Pop(820.0, 1.3f, 2.5f, 0.75f)
            val normal = Pop(650.0, 1.25f, 1.95f, 0.6f)
            val soft = Pop(620.0, 1.08f, 1.5f, 0.32f)
            val idle = Pop(900.0, 1.05f, 1.45f, 0.2f)
        }

        private fun nearestNode(x: Float, y: Float): Int {
            var best = 0
            var bestD = Float.MAX_VALUE
            for (i in LogoPaths.NODES.indices) {
                val n = LogoPaths.NODES[i]
                val d = hypot(n[0] - x, n[1] - y)
                if (d < bestD) {
                    bestD = d
                    best = i
                }
            }
            return best + 1
        }

        // ---------- helpers ----------
        private fun clamp(v: Float) = v.coerceIn(0f, 1f)
        private fun ramp(v: Float, a: Float, b: Float) = clamp((v - a) / (b - a))
        private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
        private fun easeOutCubic(t: Float) = 1f - (1f - t).pow(3)
        private fun easeInOutSine(t: Float) = -(cos(PI.toFloat() * t) - 1f) / 2f
        private fun signalEase(t: Float) = 0.5f * t + 0.5f * t * t * (3f - 2f * t)

        /** Pop envelope: quick rise, long ease-out. */
        private fun popEnv(u: Float): Float {
            if (u <= 0f || u >= 1f) return 0f
            return if (u < 0.28f) easeOutCubic(u / 0.28f) else 1f - easeInOutSine((u - 0.28f) / 0.72f)
        }

        /** Linear blend of two ARGB ints (alpha ignored), rounded per channel like the web version. */
        fun mix(a: Int, b: Int, t: Float): Int {
            val k = clamp(t)
            fun ch(shift: Int) = ((a shr shift and 0xFF) + ((b shr shift and 0xFF) - (a shr shift and 0xFF)) * k).roundToInt()
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }

        /** Blue to cyan to teal as t goes 0 to 1. */
        fun energyColorAt(t: Float): Int = if (t < 0.5f) mix(BLUE, CYAN, t * 2f) else mix(CYAN, TEAL, (t - 0.5f) * 2f)
    }
}
