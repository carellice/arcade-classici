package com.giochiclassici.arcade.games.flipper

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class FPhase { READY, PLAYING, PAUSED, DRAINED, OVER }

/** Cosa succede sul tavolo: la schermata ci aggancia suoni, vibrazione e particelle. */
enum class FEvent { FLIPPER, WALL, BUMPER, SLING, TARGET, TARGETS_DONE, ROLLOVER, ROLLOVERS_DONE, LAUNCH, DRAIN, OVER, LEVEL_UP, EXTRA_BALL, MULTIBALL }

class Seg(val ax: Float, val ay: Float, val bx: Float, val by: Float)

class Bumper(val x: Float, val y: Float, val r: Float) { var flash = 0f }

class Sling(val a: Seg, val others: List<Seg>) { var flash = 0f }

class DropTarget(val seg: Seg) { var down = false; var flash = 0f }

class Rollover(val x: Float, val y: Float) { var lit = false; var inside = false }

/** Una pallina sul tavolo: con la multiball ce n'è più d'una. */
class Ball(var x: Float, var y: Float, var vx: Float = 0f, var vy: Float = 0f) {
    val trail = ArrayDeque<Pair<Float, Float>>()
    var stuck = 0f
}

class Flipper(val px: Float, val py: Float, val left: Boolean) {
    var angle = REST
    var omega = 0f
    var pressed = false
    /** Direzione dal perno alla punta. */
    fun dirX(a: Float = angle) = if (left) cos(a) else -cos(a)
    fun dirY(a: Float = angle) = sin(a)
    val tipX get() = px + dirX() * LENGTH
    val tipY get() = py + dirY() * LENGTH

    companion object {
        const val LENGTH = 150f
        const val RADIUS = 16f
        const val REST = 0.5f
        const val UP = -0.45f
    }
}

/**
 * Tavolo da flipper in unità "mondo" 1000×1700, y verso il basso.
 * Il campo va da x=40 a x=885; a destra c'è il corridoio di lancio.
 */
class FlipperGame(private val onEvent: (FEvent, Float, Float) -> Unit = { _, _, _ -> }) {
    var score = 0; private set
    /** Palline rimaste, compresa quella in gioco: se ne perde una solo quando sul tavolo non ne resta nessuna. */
    var lives = BALLS; private set
    var level = 1; private set
    var multiplier = 1; private set
    var phase = FPhase.READY; private set

    val balls = arrayListOf(Ball(LANE_X, REST_Y))
    val multiball get() = balls.size > 1
    /** La pallina in calcolo: le collisioni lavorano qui. Fuori da update() è la prima pallina. */
    var bx = LANE_X; private set
    var by = REST_Y; private set
    var vx = 0f; private set
    var vy = 0f; private set

    /** Scritta grande a centro tavolo (livello, multiball, pallina extra) e quanto resta da mostrarla. */
    var banner = ""; private set
    var bannerTime = 0f; private set
    // Il livello si completa abbattendo tutti i bersagli e accendendo tutte le luci, in qualsiasi ordine.
    private var targetsDone = false
    private var rolloversDone = false
    private var nextExtra = EXTRA_EVERY
    private var pendingBalls = 0
    private var launchTimer = 0f

    /** Carica della molla, da 0 a 1, mentre si tiene premuto prima del lancio. */
    var charge = 0f; private set
    private var charging = false
    var clock = 0f; private set
    private var drainTimer = 0f
    private var targetsResetAt = -1f

    val leftFlipper = Flipper(290f, 1445f, left = true)
    val rightFlipper = Flipper(634f, 1445f, left = false)
    val flippers = listOf(leftFlipper, rightFlipper)

    val walls: List<Seg>
    /** I bumper cambiano disposizione a ogni livello. */
    var bumpers = layout(1); private set
    val slings: List<Sling>
    /**
     * Paletto in alto a sinistra: devia la pallina che scorre sull'arco verso i bumper.
     * Attaccato all'arco: con uno spazio poco più stretto della pallina, lei ci restava incastrata.
     */
    val posts = listOf(Bumper(77f, 385f, 20f))
    val targets = listOf(330f, 445f, 560f).map { DropTarget(Seg(it - 38f, 880f, it + 38f, 880f)) }
    val rollovers = listOf(250f, 380f, 510f, 640f).map { Rollover(it, 235f) }

    init {
        val w = ArrayList<Seg>()
        // Arco superiore: semicerchio da (40,500) a (960,500)
        val n = 28
        for (i in 0 until n) {
            val a0 = Math.PI + Math.PI * i / n
            val a1 = Math.PI + Math.PI * (i + 1) / n
            w += Seg(
                (500 + 460 * cos(a0)).toFloat(), (500 + 460 * sin(a0)).toFloat(),
                (500 + 460 * cos(a1)).toFloat(), (500 + 460 * sin(a1)).toFloat(),
            )
        }
        w += Seg(40f, 500f, 40f, 1200f)          // parete sinistra
        w += Seg(40f, 1200f, 290f, 1440f)        // scivolo sinistro
        w += Seg(960f, 500f, 960f, 1700f)        // parete destra (esterno corridoio)
        w += Seg(885f, 560f, 885f, 1200f)        // parete interna corridoio
        w += Seg(885f, 1200f, 885f, 1700f)
        w += Seg(885f, 1200f, 634f, 1440f)       // scivolo destro
        // Sotto i perni: la pallina persa scende dritta, invece di passare sotto scivoli e fionde.
        w += Seg(290f, 1440f, 290f, 1780f)
        w += Seg(634f, 1440f, 634f, 1780f)
        w += Seg(885f, PLUNGER_Y, 960f, PLUNGER_Y) // molla
        walls = w

        fun sling(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) =
            Sling(Seg(ax, ay, cx, cy), listOf(Seg(ax, ay, bx, by), Seg(bx, by, cx, cy)))
        slings = listOf(
            // Tra fionda e scivolo resta un corridoio largo più della pallina: niente tasche dove incastrarsi.
            sling(150f, 1080f, 150f, 1210f, 245f, 1290f),
            sling(774f, 1080f, 774f, 1210f, 679f, 1290f),
        )
    }

    val inLane get() = bx > 885f

    fun restart() {
        score = 0; lives = BALLS; level = 1; multiplier = 1
        bumpers = layout(1)
        targetsDone = false; rolloversDone = false
        nextExtra = EXTRA_EVERY; pendingBalls = 0; bannerTime = 0f; targetsResetAt = -1f
        targets.forEach { it.down = false }
        rollovers.forEach { it.lit = false }
        newBall()
    }

    private fun newBall() {
        balls.clear()
        balls += Ball(LANE_X, REST_Y)
        load(balls[0])
        charge = 0f; charging = false
        phase = FPhase.READY
    }

    private fun load(b: Ball) { bx = b.x; by = b.y; vx = b.vx; vy = b.vy }
    private fun store(b: Ball) { b.x = bx; b.y = by; b.vx = vx; b.vy = vy }

    fun pause() { if (phase == FPhase.PLAYING || phase == FPhase.READY) { prevPhase = phase; phase = FPhase.PAUSED; charging = false; charge = 0f } }
    private var prevPhase = FPhase.PLAYING
    fun resume() { if (phase == FPhase.PAUSED) phase = prevPhase }

    fun press(left: Boolean, down: Boolean) {
        if (phase == FPhase.READY) {
            // Con la pallina sulla molla qualsiasi tocco carica; al rilascio parte.
            if (down) charging = true else if (charging) launch()
            return
        }
        if (phase != FPhase.PLAYING) return
        val f = if (left) leftFlipper else rightFlipper
        if (down && !f.pressed) onEvent(FEvent.FLIPPER, f.px, f.py)
        f.pressed = down
    }

    private fun launch() {
        charging = false
        balls[0].vy = -(1800f + 800f * charge)
        balls[0].vx = 0f
        load(balls[0])
        charge = 0f
        phase = FPhase.PLAYING
        onEvent(FEvent.LAUNCH, bx, by)
    }

    fun update(dt: Float) {
        clock += dt
        for (b in bumpers) b.flash = max(0f, b.flash - dt * 5f)
        for (s in slings) s.flash = max(0f, s.flash - dt * 5f)
        for (p in posts) p.flash = max(0f, p.flash - dt * 5f)
        for (t in targets) t.flash = max(0f, t.flash - dt * 4f)
        bannerTime = max(0f, bannerTime - dt)
        when (phase) {
            FPhase.READY -> {
                if (charging) charge = min(1f, charge + dt * 1.2f)
                moveFlippers(dt)
                return
            }
            FPhase.DRAINED -> {
                drainTimer -= dt
                moveFlippers(dt)
                if (drainTimer <= 0f) {
                    if (lives <= 0) { phase = FPhase.OVER; onEvent(FEvent.OVER, bx, by) } else newBall()
                }
                return
            }
            FPhase.PAUSED, FPhase.OVER -> return
            FPhase.PLAYING -> {}
        }
        if (targetsResetAt in 0f..clock) { targets.forEach { it.down = false }; targetsResetAt = -1f }

        // Le palline della multiball partono dal corridoio una alla volta, quando è libero.
        if (pendingBalls > 0) {
            launchTimer -= dt
            if (launchTimer <= 0f && balls.none { it.x > 885f && it.y > 1200f }) {
                balls += Ball(LANE_X, REST_Y, 0f, -2400f)
                pendingBalls--; launchTimer = 0.6f
                onEvent(FEvent.LAUNCH, LANE_X, REST_Y)
            }
        }

        // Passi piccoli come se tutto andasse alla velocità massima: un colpo di flipper o di bumper a metà fotogramma
        // non deve far attraversare pareti e bersagli alla pallina, che prima passava anche sotto lo scivolo.
        val steps = max(1, ceil((MAX_SPEED + FLIP_SPEED * Flipper.LENGTH) * dt / 8f).toInt())
        val h = dt / steps
        val g = GRAVITY * min(1.4f, 1f + 0.06f * (level - 1))
        repeat(steps) {
            moveFlippers(h)
            for (b in balls) {
                load(b)
                vy += g * h
                bx += vx * h; by += vy * h
                collide()
                store(b)
            }
        }
        sensors()
        val lost = ArrayList<Ball>()
        for (b in balls) {
            load(b)
            b.trail.addFirst(bx to by)
            while (b.trail.size > 8) b.trail.removeLast()
            // Pallina ferma fuori dai flipper alzati: una piccola spinta la libera.
            b.stuck = if (vx * vx + vy * vy < 40f * 40f && flippers.none { it.pressed }) b.stuck + dt else 0f
            if (b.stuck > 1.5f && !inLane) {
                vy = -600f; vx = if (bx < 462f) 250f else -250f
                b.stuck = 0f
            }
            // Ricaduta nel corridoio: da sola torna sulla molla e si rilancia a mano; in multiball riparte da sé.
            if (inLane && by > REST_Y - 4f && abs(vy) < 80f && abs(vx) < 80f) {
                bx = LANE_X; by = REST_Y; vx = 0f
                if (balls.size == 1) {
                    vy = 0f
                    phase = FPhase.READY
                    flippers.forEach { it.pressed = false }
                } else vy = -2400f
            }
            if (by > 1760f) lost += b
            store(b)
        }
        balls.removeAll(lost)
        if (balls.isEmpty()) {
            lives--
            pendingBalls = 0
            phase = FPhase.DRAINED
            drainTimer = 1.4f
            flippers.forEach { it.pressed = false }
            onEvent(FEvent.DRAIN, bx, 1700f)
        } else load(balls[0])
    }

    private fun moveFlippers(h: Float) {
        for (f in flippers) {
            val target = if (f.pressed) Flipper.UP else Flipper.REST
            val sp = if (f.pressed) FLIP_SPEED else 12f
            val old = f.angle
            f.angle = if (f.angle > target) max(target, f.angle - sp * h) else min(target, f.angle + sp * h)
            f.omega = if (h > 0f) (f.angle - old) / h else 0f
        }
    }

    private fun collide() {
        for (w in walls) hitSeg(w, 0f, 0.45f)?.let { if (it > 220f) onEvent(FEvent.WALL, bx, by) }
        for (s in slings) {
            if (hitSeg(s.a, 0f, 0.5f, kick = 900f) != null) {
                s.flash = 1f; add(10); onEvent(FEvent.SLING, bx, by)
            }
            for (o in s.others) hitSeg(o, 0f, 0.4f)
        }
        for (t in targets) {
            if (t.down) continue
            if (hitSeg(t.seg, 6f, 0.5f) != null) {
                t.down = true; t.flash = 1f; add(250); onEvent(FEvent.TARGET, bx, by)
                if (targets.all { it.down }) {
                    add(1500); onEvent(FEvent.TARGETS_DONE, 445f, 880f)
                    targetsResetAt = clock + 1.2f
                    targetsDone = true
                    startMultiball()
                    checkLevel()
                }
            }
        }
        for (b in bumpers) {
            val dx = bx - b.x; val dy = by - b.y
            val d = sqrt(dx * dx + dy * dy)
            if (d >= b.r + R || d == 0f) continue
            val nx = dx / d; val ny = dy / d
            bx = b.x + nx * (b.r + R); by = b.y + ny * (b.r + R)
            val vn = vx * nx + vy * ny
            if (vn < 0f) { vx -= 2 * vn * nx; vy -= 2 * vn * ny }
            // Il bumper spinge sempre via con forza.
            val out = vx * nx + vy * ny
            if (out < 950f) { vx += (950f - out) * nx; vy += (950f - out) * ny }
            b.flash = 1f; add(100); onEvent(FEvent.BUMPER, b.x + nx * b.r, b.y + ny * b.r)
        }
        for (p in posts) {
            val dx = bx - p.x; val dy = by - p.y
            val d = sqrt(dx * dx + dy * dy)
            if (d >= p.r + R || d == 0f) continue
            val nx = dx / d; val ny = dy / d
            bx = p.x + nx * (p.r + R); by = p.y + ny * (p.r + R)
            val vn = vx * nx + vy * ny
            if (vn < 0f) { vx -= 1.6f * vn * nx; vy -= 1.6f * vn * ny; p.flash = 1f; add(10); onEvent(FEvent.WALL, bx, by) }
        }
        for (f in flippers) hitFlipper(f)
        // Il flipper può spingere la pallina dentro una parete: la si rimette fuori.
        for (w in walls) hitSeg(w, 0f, 0.45f)
        val sp = sqrt(vx * vx + vy * vy)
        if (sp > MAX_SPEED) { vx *= MAX_SPEED / sp; vy *= MAX_SPEED / sp }
    }

    /** Urto con un segmento (spesso [thick]); restituisce la velocità d'impatto o null. */
    private fun hitSeg(s: Seg, thick: Float, e: Float, kick: Float = 0f): Float? {
        val ex = s.bx - s.ax; val ey = s.by - s.ay
        val len2 = ex * ex + ey * ey
        val t = (((bx - s.ax) * ex + (by - s.ay) * ey) / len2).coerceIn(0f, 1f)
        val cx = s.ax + ex * t; val cy = s.ay + ey * t
        val dx = bx - cx; val dy = by - cy
        val d2 = dx * dx + dy * dy
        val rr = R + thick
        if (d2 >= rr * rr || d2 == 0f) return null
        val d = sqrt(d2)
        val nx = dx / d; val ny = dy / d
        bx = cx + nx * rr; by = cy + ny * rr
        val vn = vx * nx + vy * ny
        if (vn >= 0f) return null
        vx -= (1 + e) * vn * nx; vy -= (1 + e) * vn * ny
        if (kick > 0f) { vx += kick * nx; vy += kick * ny }
        return -vn
    }

    private fun hitFlipper(f: Flipper) {
        val ex = f.dirX() * Flipper.LENGTH; val ey = f.dirY() * Flipper.LENGTH
        val t = (((bx - f.px) * ex + (by - f.py) * ey) / (Flipper.LENGTH * Flipper.LENGTH)).coerceIn(0f, 1f)
        val cx = f.px + ex * t; val cy = f.py + ey * t
        val dx = bx - cx; val dy = by - cy
        val d2 = dx * dx + dy * dy
        // Più spesso al perno, più sottile in punta
        val rr = R + Flipper.RADIUS * (1.15f - 0.4f * t)
        if (d2 >= rr * rr || d2 == 0f) return
        val d = sqrt(d2)
        val nx = dx / d; val ny = dy / d
        bx = cx + nx * rr; by = cy + ny * rr
        // Velocità della superficie nel punto di contatto: ω × distanza dal perno
        val s = t * Flipper.LENGTH
        val tx = if (f.left) -sin(f.angle) else sin(f.angle)
        val ty = cos(f.angle)
        val svx = f.omega * s * tx; val svy = f.omega * s * ty
        val rvx = vx - svx; val rvy = vy - svy
        val vn = rvx * nx + rvy * ny
        if (vn >= 0f) return
        vx = rvx - 1.3f * vn * nx + svx
        vy = rvy - 1.3f * vn * ny + svy
    }

    private fun sensors() {
        for (r in rollovers) {
            val hit = balls.any { abs(it.x - r.x) < 34f && abs(it.y - r.y) < 34f }
            if (hit && !r.inside && !r.lit) {
                r.lit = true; add(50); onEvent(FEvent.ROLLOVER, r.x, r.y)
                if (rollovers.all { it.lit }) {
                    rollovers.forEach { it.lit = false }
                    add(1000)
                    // Col moltiplicatore già al massimo, le luci regalano una pallina.
                    if (multiplier < 5) multiplier++ else extraBall()
                    onEvent(FEvent.ROLLOVERS_DONE, 445f, 235f)
                    rolloversDone = true
                    checkLevel()
                }
            }
            r.inside = hit
        }
    }

    /** Due palline in più (fino a tre sul tavolo), lanciate dal corridoio. */
    private fun startMultiball() {
        val more = MAX_BALLS - balls.size - pendingBalls
        if (more <= 0) return
        pendingBalls += more
        launchTimer = 0.5f
        show("MULTIBALL!")
        onEvent(FEvent.MULTIBALL, 445f, 880f)
    }

    /** Bersagli e luci completati: livello nuovo, con bonus, una pallina in più e i bumper in un'altra disposizione. */
    private fun checkLevel() {
        if (!targetsDone || !rolloversDone) return
        targetsDone = false; rolloversDone = false
        add(5000 * level)
        level++
        lives = min(MAX_LIVES, lives + 1)
        bumpers = layout(level)
        show("LIVELLO $level")
        onEvent(FEvent.LEVEL_UP, 445f, 600f)
    }

    private fun extraBall() {
        lives = min(MAX_LIVES, lives + 1)
        show("PALLA EXTRA")
        onEvent(FEvent.EXTRA_BALL, 445f, 1000f)
    }

    private fun show(text: String) { banner = text; bannerTime = 1.6f }

    /** In multiball ogni punto vale doppio. */
    private fun add(points: Int) {
        score += points * multiplier * if (multiball) 2 else 1
        while (score >= nextExtra) { nextExtra += EXTRA_EVERY; extraBall() }
    }

    /** Solo per i test: mette la pallina in un punto con una velocità. */
    internal fun place(x: Float, y: Float, vx: Float, vy: Float) {
        balls.clear()
        balls += Ball(x, y, vx, vy)
        load(balls[0])
        phase = FPhase.PLAYING
    }

    /** Solo per i test: aggiunge una pallina in gioco. */
    internal fun addBall(x: Float, y: Float, vx: Float, vy: Float) { balls += Ball(x, y, vx, vy) }

    companion object {
        const val W = 1000f
        const val H = 1700f
        const val R = 22f
        const val BALLS = 3
        const val MAX_BALLS = 3
        const val MAX_LIVES = 9
        const val EXTRA_EVERY = 25_000
        const val GRAVITY = 1500f
        const val MAX_SPEED = 2800f
        /** Velocità angolare del flipper che sale, in radianti al secondo. */
        const val FLIP_SPEED = 22f
        const val LANE_X = 922f
        const val PLUNGER_Y = 1640f
        const val REST_Y = PLUNGER_Y - R

        /** Disposizioni dei bumper, una per livello; dopo l'ultima si ricomincia, ma il tavolo resta più veloce. */
        private val LAYOUTS = listOf(
            listOf(Triple(290f, 430f, 50f), Triple(600f, 430f, 50f), Triple(445f, 620f, 50f)),
            listOf(Triple(230f, 470f, 44f), Triple(445f, 390f, 44f), Triple(660f, 470f, 44f), Triple(445f, 640f, 40f)),
            listOf(Triple(300f, 420f, 42f), Triple(590f, 420f, 42f), Triple(445f, 560f, 42f), Triple(320f, 720f, 34f), Triple(570f, 720f, 34f)),
        )

        fun layout(level: Int) = LAYOUTS[(level - 1) % LAYOUTS.size].map { (x, y, r) -> Bumper(x, y, r) }
    }
}
