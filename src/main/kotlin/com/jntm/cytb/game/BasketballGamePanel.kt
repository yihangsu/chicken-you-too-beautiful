package com.jntm.cytb.game

import com.intellij.ui.JBColor
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Dimension
import java.awt.GradientPaint
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Point
import java.awt.RenderingHints
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.geom.AffineTransform
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.Rectangle2D
import java.util.concurrent.ThreadLocalRandom
import javax.swing.ImageIcon
import javax.swing.JPanel
import javax.swing.Timer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class BasketballGamePanel : JPanel() {
    private var ballX = 74.0
    private var ballY = 104.0
    private var velocityX = 0.0
    private var velocityY = 0.0
    private var score = 0
    private var attempts = 0
    private var streak = 0
    private var flying = false
    private var charging = false
    private var scoredThisShot = false
    private var charge = 0.42
    private var chargeDirection = 1
    private var animationTick = 0
    private var shotTicks = 0
    private var scoreFlashTicks = 0
    private var aimPoint: Point? = null
    private var status = "按住鼠标或 Space 蓄力，松手顶球。"
    private var dancerIcon: ImageIcon? = null
    private var netShake = 0.0
    private var netShakeVelocity = 0.0
    private var rimHitCooldown = 0

    private val timer = Timer(16) {
        tick()
    }

    init {
        preferredSize = Dimension(360, 280)
        minimumSize = Dimension(300, 240)
        isFocusable = true
        toolTipText = "按住蓄力，松手投篮。"

        val mouseAdapter = object : MouseAdapter() {
            override fun mousePressed(event: MouseEvent) {
                requestFocusInWindow()
                if (!flying && !charging) {
                    startCharge(event.point)
                }
            }

            override fun mouseReleased(event: MouseEvent) {
                if (charging) {
                    releaseShot(event.point)
                }
            }

            override fun mouseMoved(event: MouseEvent) {
                aimPoint = event.point
                repaint()
            }

            override fun mouseDragged(event: MouseEvent) {
                aimPoint = event.point
                repaint()
            }
        }
        addMouseListener(mouseAdapter)
        addMouseMotionListener(mouseAdapter)
        addKeyListener(
            object : KeyAdapter() {
                override fun keyPressed(event: KeyEvent) {
                    if (event.keyCode == KeyEvent.VK_SPACE && !flying && !charging) {
                        startCharge(currentAimTarget())
                    }
                }

                override fun keyReleased(event: KeyEvent) {
                    if (event.keyCode == KeyEvent.VK_SPACE && charging) {
                        releaseShot(currentAimTarget())
                    }
                }
            }
        )

        timer.start()
    }

    fun dispose() {
        timer.stop()
    }

    fun resetGame() {
        score = 0
        attempts = 0
        streak = 0
        scoreFlashTicks = 0
        resetCharge()
        status = "重新开场，找准节拍。"
        resetBallToHands()
        repaint()
    }

    fun autoShoot() {
        if (flying || charging) return

        val hoop = hoopBounds()
        charge = ThreadLocalRandom.current().nextDouble(0.56, 0.74)
        chargeDirection = 1
        releaseShot(
            Point(
                (hoop.centerX + ThreadLocalRandom.current().nextDouble(-8.0, 8.0)).toInt(),
                (hoop.centerY + ThreadLocalRandom.current().nextDouble(-5.0, 5.0)).toInt()
            )
        )
    }

    override fun paintComponent(graphics: Graphics) {
        super.paintComponent(graphics)
        val g = graphics.create() as Graphics2D
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            paintCourt(g)
            paintTrajectory(g)
            paintDancer(g)
            paintHoopBack(g)
            paintBall(g)
            paintHoopFront(g)
            paintPowerBar(g)
            paintScoreBoard(g)
        } finally {
            g.dispose()
        }
    }

    private fun tick() {
        animationTick++
        updateNetMotion()
        if (scoreFlashTicks > 0) {
            scoreFlashTicks--
        }

        if (charging) {
            charge += chargeDirection * 0.018
            if (charge >= 1.0) {
                charge = 1.0
                chargeDirection = -1
            } else if (charge <= 0.18) {
                charge = 0.18
                chargeDirection = 1
            }
        }

        if (flying) {
            moveBall()
        } else {
            resetBallToHands()
        }

        repaint()
    }

    private fun moveBall() {
        shotTicks++
        val previousX = ballX
        val previousY = ballY
        ballX += velocityX
        ballY += velocityY
        velocityY += GRAVITY
        velocityX *= 0.998

        val hoop = hoopBounds()
        if (isCleanScore(previousX, previousY, hoop) || isDroppingThroughHoop(hoop)) {
            handleCleanScore(hoop)
        }
        resolveHoopCollisions(hoop)
        settleScoredBallInNet(hoop)

        val panelWidth = max(1, width)
        val panelHeight = max(1, height)
        val floor = floorY()
        if (ballX < BALL_RADIUS) {
            ballX = BALL_RADIUS.toDouble()
            velocityX = -velocityX * WALL_BOUNCE
        } else if (ballX > panelWidth - BALL_RADIUS) {
            ballX = (panelWidth - BALL_RADIUS).toDouble()
            velocityX = -velocityX * WALL_BOUNCE
        }

        if (ballY > floor - BALL_RADIUS) {
            ballY = floor - BALL_RADIUS
            velocityY = -velocityY * FLOOR_BOUNCE
            velocityX *= 0.82
            if (abs(velocityY) < 1.9 || scoredThisShot) {
                if (!scoredThisShot) {
                    streak = 0
                    status = "差一点，力度和节拍再卡一下。"
                }
                finishShot()
            }
        }

        if (ballY < -100 || ballX > panelWidth + 100 || ballY > panelHeight + 120) {
            if (!scoredThisShot) {
                streak = 0
                status = "飞远了，力度收一点。"
            }
            finishShot()
        }

        if (shotTicks > MAX_SHOT_TICKS) {
            if (!scoredThisShot) {
                streak = 0
                status = "差一点，力度和节拍再卡一下。"
            }
            finishShot()
        }
    }

    private fun updateNetMotion() {
        if (rimHitCooldown > 0) {
            rimHitCooldown--
        }

        if (abs(netShake) < 0.02 && abs(netShakeVelocity) < 0.02) {
            netShake = 0.0
            netShakeVelocity = 0.0
            return
        }

        netShakeVelocity += -netShake * 0.18
        netShake += netShakeVelocity
        netShakeVelocity *= 0.72
        netShake = max(-12.0, min(12.0, netShake))
    }

    private fun isCleanScore(previousX: Double, previousY: Double, hoop: Rectangle2D): Boolean {
        if (scoredThisShot || velocityY <= 0.25 || previousY > hoop.centerY || ballY < hoop.centerY) {
            return false
        }

        val crossingX = scoreCrossingX(previousX, previousY, hoop.centerY)
        return crossingX > hoop.x + SCORE_OPENING_INSET &&
            crossingX < hoop.maxX - SCORE_OPENING_INSET
    }

    private fun scoreCrossingX(previousX: Double, previousY: Double, scoreY: Double): Double {
        val travelY = ballY - previousY
        if (abs(travelY) < 0.01) return ballX

        val t = ((scoreY - previousY) / travelY).coerceIn(0.0, 1.0)
        return previousX + (ballX - previousX) * t
    }

    private fun isDroppingThroughHoop(hoop: Rectangle2D): Boolean =
        !scoredThisShot &&
            ballX > hoop.x + SCORE_OPENING_INSET &&
            ballX < hoop.maxX - SCORE_OPENING_INSET &&
            ballY > hoop.centerY - 2.0 &&
            ballY < hoop.centerY + BALL_RADIUS * 1.35 &&
            velocityY > 0.15

    private fun handleCleanScore(hoop: Rectangle2D) {
        score++
        streak++
        scoredThisShot = true
        scoreFlashTicks = SCORE_FLASH_TICKS
        rimHitCooldown = 8
        ballX += (hoop.centerX - ballX) * 0.35
        ballY = max(ballY, hoop.centerY + 2.0)
        velocityX *= 0.28
        velocityY = max(velocityY, MIN_SCORE_FALL_SPEED)
        triggerNetShake(velocityX * 1.7)
        status = "进了！连中 $streak。"
    }

    private fun settleScoredBallInNet(hoop: Rectangle2D) {
        if (!scoredThisShot || ballY > hoop.centerY + NET_GUIDE_HEIGHT) return

        ballX += (hoop.centerX - ballX) * 0.09
        velocityX *= 0.72
        velocityY = max(velocityY * 0.94, MIN_NET_FALL_SPEED)
    }

    private fun resolveHoopCollisions(hoop: Rectangle2D) {
        if (scoredThisShot) return
        if (isInsideHoopOpening(hoop)) return

        collideRimPoint(hoop.x + 7.0, hoop.centerY + 1.0)
        collideRimPoint(hoop.maxX - 7.0, hoop.centerY + 1.0)
        collideRimPoint(hoop.x + 10.0, hoop.y + 3.0)
        collideRimPoint(hoop.maxX - 10.0, hoop.y + 3.0)
    }

    private fun isInsideHoopOpening(hoop: Rectangle2D): Boolean =
        ballX > hoop.x + HOOP_OPENING_INSET &&
            ballX < hoop.maxX - HOOP_OPENING_INSET &&
            ballY > hoop.y - BALL_RADIUS &&
            ballY < hoop.centerY + BALL_RADIUS * 1.5

    private fun collideRimPoint(cx: Double, cy: Double) {
        val dx = ballX - cx
        val dy = ballY - cy
        val minimumDistance = BALL_RADIUS + RIM_COLLISION_RADIUS
        val distance = max(0.01, kotlin.math.hypot(dx, dy))
        if (distance >= minimumDistance) return

        val normalX = dx / distance
        val normalY = dy / distance
        val approachSpeed = velocityX * normalX + velocityY * normalY
        ballX = cx + normalX * minimumDistance
        ballY = cy + normalY * minimumDistance

        if (approachSpeed >= 0.0 && rimHitCooldown > 0) {
            return
        }

        if (approachSpeed < 0.0) {
            velocityX -= (1.0 + RIM_BOUNCE) * approachSpeed * normalX
            velocityY -= (1.0 + RIM_BOUNCE) * approachSpeed * normalY
        } else {
            velocityX += normalX * 0.42
            velocityY += normalY * 0.42
        }

        velocityX *= 0.94
        velocityY *= 0.94
        rimHitCooldown = 5
        triggerNetShake(normalX * 5.0 + velocityX * 0.35)
        status = "碰框弹开。"
    }

    private fun triggerNetShake(horizontalImpulse: Double) {
        val direction = when {
            horizontalImpulse > 0.0 -> 1.0
            horizontalImpulse < 0.0 -> -1.0
            else -> 1.0
        }
        netShakeVelocity += max(-7.0, min(7.0, horizontalImpulse * 0.55)) + direction * 2.2
        netShakeVelocity = max(-9.0, min(9.0, netShakeVelocity))
    }

    private fun startCharge(target: Point?) {
        charging = true
        chargeDirection = 1
        aimPoint = target ?: currentAimTarget()
        status = "蓄力中：绿区更稳，红区容易飞。"
    }

    private fun releaseShot(target: Point?) {
        attempts++
        charging = false
        flying = true
        scoredThisShot = false
        shotTicks = 0
        rimHitCooldown = 0
        aimPoint = target ?: currentAimTarget()
        status = "出手力度：${(charge * 100).toInt()}%"

        val velocity = shotVelocity(currentAimTarget())
        velocityX = velocity.x
        velocityY = velocity.y
    }

    private fun currentAimTarget(): Point =
        aimPoint ?: shotTarget()

    private fun shotTarget(): Point {
        val hoop = hoopBounds()
        return Point(hoop.centerX.toInt(), (hoop.centerY - 3.0).toInt())
    }

    private fun shotVelocity(target: Point): ShotVelocity {
        val targetX = target.x.toDouble()
        val targetY = target.y.toDouble()
        val dx = targetX - ballX
        val dy = targetY - ballY
        val steps = 36.0
        val idealX = dx / steps
        val idealY = (dy - 0.5 * GRAVITY * steps * steps) / steps
        val powerScale = 0.55 + charge * 0.72
        val liftScale = 0.86 + charge * 0.42

        return ShotVelocity(idealX * powerScale, idealY * liftScale)
    }

    private fun resetBallToHands() {
        flying = false
        scoredThisShot = false
        shotTicks = 0
        velocityX = 0.0
        velocityY = 0.0
        val hands = heldBallCenter()
        ballX = hands.x
        ballY = hands.y
    }

    private fun finishShot() {
        resetBallToHands()
        resetCharge()
    }

    private fun resetCharge() {
        charge = DEFAULT_CHARGE
        chargeDirection = 1
    }

    private fun dancerCenterX(): Double =
        max(72.0, min(width * 0.24, 96.0))

    private fun floorY(): Double =
        max(170.0, height - 24.0)

    private fun heldBallCenter(): HeadPoint {
        val beat = sin(animationTick / 8.0) * 2.0
        val sideBeat = cos(animationTick / 7.5) * 1.4
        return HeadPoint(dancerCenterX() - 31.0 + sideBeat, floorY() - 23.0 + beat)
    }

    private fun hoopBounds(): Rectangle2D {
        val panelWidth = max(width, 300)
        val y = max(58, (height * 0.28).toInt())
        return Rectangle2D.Double((panelWidth - 66).toDouble(), y.toDouble(), 56.0, 14.0)
    }

    private fun paintCourt(g: Graphics2D) {
        g.color = JBColor(0xEEF2F6, 0x2B2D31)
        g.fillRect(0, 0, width, height)
    }

    private fun paintHoopBack(g: Graphics2D) {
        val hoop = hoopBounds()
        val rimShadow = Ellipse2D.Double(hoop.x + 1.0, hoop.y + 5.0, hoop.width, hoop.height + 3.0)
        g.color = JBColor(Color(80, 40, 14, 80), Color(0, 0, 0, 115))
        g.fill(rimShadow)

        val rimBack = Ellipse2D.Double(hoop.x + 2.0, hoop.y + 1.0, hoop.width - 4.0, hoop.height - 1.0)
        g.color = JBColor(0x8E3219, 0x8F421F)
        g.stroke = BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(rimBack)
        g.color = JBColor(0xFF8426, 0xFFB35A)
        g.stroke = BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(rimBack)
    }

    private fun paintHoopFront(g: Graphics2D) {
        val hoop = hoopBounds()
        paintNet(g, hoop)

        val rimUnderside = Path2D.Double()
        rimUnderside.moveTo(hoop.x + 4.0, hoop.centerY + 1.0)
        rimUnderside.curveTo(hoop.centerX - 19.0, hoop.centerY + 10.0, hoop.centerX + 19.0, hoop.centerY + 10.0, hoop.maxX - 4.0, hoop.centerY + 1.0)
        rimUnderside.lineTo(hoop.maxX - 6.0, hoop.centerY + 5.0)
        rimUnderside.curveTo(hoop.centerX + 16.0, hoop.centerY + 13.0, hoop.centerX - 16.0, hoop.centerY + 13.0, hoop.x + 6.0, hoop.centerY + 5.0)
        rimUnderside.closePath()
        g.paint = GradientPaint(
            hoop.x.toFloat(),
            hoop.centerY.toFloat(),
            JBColor(0xB9431B, 0xA84D21),
            hoop.maxX.toFloat(),
            (hoop.centerY + 13.0).toFloat(),
            JBColor(0x6B240F, 0x5B2B16)
        )
        g.fill(rimUnderside)

        val frontLip = Path2D.Double()
        frontLip.moveTo(hoop.x + 3.0, hoop.centerY + 1.0)
        frontLip.curveTo(hoop.centerX - 21.0, hoop.centerY + 8.5, hoop.centerX + 21.0, hoop.centerY + 8.5, hoop.maxX - 3.0, hoop.centerY + 1.0)
        g.color = JBColor(0x7D2B12, 0x733418)
        g.stroke = BasicStroke(7.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(frontLip)
        g.color = JBColor(0xFF7A21, 0xFFAA42)
        g.stroke = BasicStroke(4.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(frontLip)

        g.color = JBColor(Color(255, 232, 162, 170), Color(255, 238, 182, 145))
        g.stroke = BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Line2D.Double(hoop.x + 10.0, hoop.centerY - 2.8, hoop.maxX - 13.0, hoop.centerY - 3.2))

        g.color = JBColor(Color(70, 28, 8, 95), Color(0, 0, 0, 105))
        g.fill(Ellipse2D.Double(hoop.x + 5.0, hoop.centerY - 3.0, 8.0, 7.0))
        g.fill(Ellipse2D.Double(hoop.maxX - 13.0, hoop.centerY - 3.0, 8.0, 7.0))
    }

    private fun paintNet(g: Graphics2D, hoop: Rectangle2D) {
        val topY = hoop.centerY + 5.5
        val stretch = abs(netShake) * 0.38
        val bottomY = topY + 43.0 + stretch
        val topLeft = hoop.x + 8.0
        val topRight = hoop.maxX - 8.0
        val bottomLeft = hoop.x + 22.0
        val bottomRight = hoop.maxX - 22.0
        val swing = netShake + sin(animationTick / 3.4) * abs(netShake) * 0.2

        fun drawLayer(offsetX: Double, offsetY: Double, color: Color, strokeWidth: Float) {
            g.stroke = BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.color = color

            for (index in 0..8) {
                val t = index / 8.0
                val topX = topLeft + (topRight - topLeft) * t
                val bottomX = bottomLeft + (bottomRight - bottomLeft) * t + swing * (0.38 + t * 0.24)
                val weave = sin(animationTick / 4.5 + index) * abs(netShake) * 0.12

                val vertical = Path2D.Double()
                vertical.moveTo(topX + offsetX, topY + offsetY)
                vertical.curveTo(
                    topX - 4.0 + weave + offsetX,
                    topY + 14.0 + offsetY,
                    bottomX + 4.0 + offsetX,
                    bottomY - 17.0 + offsetY,
                    bottomX + offsetX,
                    bottomY + offsetY
                )
                g.draw(vertical)
            }

            for (index in 0..6) {
                val t = index / 6.0
                val topX = topLeft + (topRight - topLeft) * t
                val leftBottomX = bottomLeft + (bottomRight - bottomLeft) * min(1.0, t + 0.24) + swing * 0.52
                val rightBottomX = bottomLeft + (bottomRight - bottomLeft) * max(0.0, t - 0.24) + swing * 0.35

                val leftPath = Path2D.Double()
                leftPath.moveTo(topX + offsetX, topY + offsetY)
                leftPath.curveTo(
                    topX - 4.0 + offsetX,
                    topY + 13.0 + offsetY,
                    leftBottomX - 3.0 + offsetX,
                    bottomY - 14.0 + offsetY,
                    leftBottomX + offsetX,
                    bottomY + offsetY
                )
                g.draw(leftPath)

                val rightPath = Path2D.Double()
                rightPath.moveTo(topX + offsetX, topY + offsetY)
                rightPath.curveTo(
                    topX + 4.0 + offsetX,
                    topY + 13.0 + offsetY,
                    rightBottomX + 3.0 + offsetX,
                    bottomY - 14.0 + offsetY,
                    rightBottomX + offsetX,
                    bottomY + offsetY
                )
                g.draw(rightPath)
            }

            listOf(0.28, 0.55, 0.78).forEach { level ->
                val y = topY + (bottomY - topY) * level
                val inset = 6.0 + 12.0 * level
                val layerSwing = swing * (0.25 + level * 0.75)
                val path = Path2D.Double()
                path.moveTo(hoop.x + inset + offsetX, y + offsetY)
                path.curveTo(
                    hoop.centerX - 12.0 + layerSwing + offsetX,
                    y + 5.0 + stretch * 0.22 + offsetY,
                    hoop.centerX + 12.0 + layerSwing + offsetX,
                    y + 5.0 + stretch * 0.22 + offsetY,
                    hoop.maxX - inset + layerSwing + offsetX,
                    y + offsetY
                )
                g.draw(path)
            }
        }

        drawLayer(1.25, 1.45, JBColor(Color(42, 52, 68, 145), Color(0, 0, 0, 125)), 2.15f)
        drawLayer(0.0, 0.0, JBColor(Color(255, 255, 255, 235), Color(239, 244, 252, 200)), 1.35f)
    }

    private fun paintTrajectory(g: Graphics2D) {
        if (flying) return
        var simX = ballX
        var simY = ballY
        val velocity = shotVelocity(currentAimTarget())
        var simVX = velocity.x
        var simVY = velocity.y
        val phase = (animationTick / 2) % TRAJECTORY_DOT_SPACING

        repeat(TRAJECTORY_STEPS) { index ->
            simX += simVX
            simY += simVY
            simVY += GRAVITY
            simVX *= 0.998
            if ((index + phase) % TRAJECTORY_DOT_SPACING == 0) {
                val size = max(2, 5 - index / 10)
                val alpha = max(45, 155 - index * 3)
                g.color = JBColor(Color(82, 118, 178, alpha), Color(255, 205, 92, alpha))
                g.fill(Ellipse2D.Double(simX - size / 2.0, simY - size / 2.0, size.toDouble(), size.toDouble()))
            }
        }
    }

    private fun paintDancer(g: Graphics2D) {
        val centerX = dancerCenterX()
        val floor = floorY()
        val beat = sin(animationTick / 8.0)
        val sideBeat = cos(animationTick / 7.5)

        if (paintCustomDancer(g, centerX, floor, beat, sideBeat)) {
            return
        }
    }

    private fun paintCustomDancer(
        g: Graphics2D,
        centerX: Double,
        floor: Double,
        beat: Double,
        sideBeat: Double
    ): Boolean {
        val icon = currentDancerIcon() ?: return false
        if (icon.iconWidth <= 0 || icon.iconHeight <= 0) return false

        val maxWidth = 94.0
        val maxHeight = 86.0
        val scale = min(maxWidth / icon.iconWidth, maxHeight / icon.iconHeight)
        val drawWidth = max(1, (icon.iconWidth * scale).toInt())
        val drawHeight = max(1, (icon.iconHeight * scale).toInt())

        g.color = JBColor(Color(40, 30, 20, 55), Color(0, 0, 0, 80))
        g.fill(Ellipse2D.Double(centerX - 24, floor - 10, 48.0, 12.0))

        val oldTransform = g.transform
        g.translate(centerX, floor - 5 + beat * 4.0)
        g.rotate(sideBeat * 0.08)
        g.drawImage(icon.image, -drawWidth / 2, -drawHeight, drawWidth, drawHeight, this)
        g.transform = oldTransform
        return true
    }

    private fun currentDancerIcon(): ImageIcon? {
        if (dancerIcon == null) {
            dancerIcon = javaClass.getResource("/assets/game-character.png")?.let { ImageIcon(it) }
        }
        return dancerIcon
    }

    private fun paintBall(g: Graphics2D) {
        val ball = Ellipse2D.Double(
            ballX - BALL_RADIUS,
            ballY - BALL_RADIUS,
            (BALL_RADIUS * 2).toDouble(),
            (BALL_RADIUS * 2).toDouble()
        )
        g.color = Color(0xF7A531)
        g.fill(ball)
        g.color = Color(0x5A2E0C)
        g.stroke = BasicStroke(1.7f)
        g.draw(ball)

        val oldTransform: AffineTransform = g.transform
        val spin = if (flying) animationTick / 7.0 else animationTick / 18.0
        g.rotate(spin, ballX, ballY)
        g.draw(Line2D.Double(ballX - BALL_RADIUS, ballY, ballX + BALL_RADIUS, ballY))
        g.draw(Line2D.Double(ballX, ballY - BALL_RADIUS, ballX, ballY + BALL_RADIUS))
        val seamWidth = (BALL_RADIUS * 1.75).toInt()
        val seamHeight = BALL_RADIUS * 2
        g.drawArc((ballX - seamWidth / 2.0).toInt(), (ballY - BALL_RADIUS).toInt(), seamWidth, seamHeight, 70, 140)
        g.drawArc((ballX - seamWidth / 2.0).toInt(), (ballY - BALL_RADIUS).toInt(), seamWidth, seamHeight, 250, 140)
        g.transform = oldTransform
    }

    private fun paintPowerBar(g: Graphics2D) {
        val barX = 14
        val barY = height - 18
        val barWidth = min(150, max(100, width / 2))
        val barHeight = 8
        val fillWidth = (barWidth * charge).toInt()

        g.color = JBColor(Color(255, 255, 255, 175), Color(24, 27, 32, 210))
        g.fillRoundRect(barX, barY, barWidth, barHeight, 6, 6)
        g.color = powerColor()
        g.fillRoundRect(barX, barY, fillWidth, barHeight, 6, 6)
        g.color = JBColor(0xC9CDD3, 0x69707C)
        g.stroke = BasicStroke(1.0f)
        g.drawRoundRect(barX, barY, barWidth, barHeight, 6, 6)
    }

    private fun paintScoreBoard(g: Graphics2D) {
        val text = if (attempts == 0) {
            "命中 0"
        } else {
            "命中 $score/$attempts  连中 $streak"
        }
        val font = g.font.deriveFont(java.awt.Font.BOLD, 12.0f)
        val oldFont = g.font
        g.font = font

        val metrics = g.fontMetrics
        val paddingX = 10
        val paddingY = 6
        val boardX = 12
        val boardY = 12
        val boardWidth = metrics.stringWidth(text) + paddingX * 2
        val boardHeight = metrics.height + paddingY * 2
        val flashAlpha = if (scoreFlashTicks > 0) {
            (scoreFlashTicks * 4).coerceAtMost(80)
        } else {
            0
        }

        g.color = JBColor(Color(255, 255, 255, 175 + flashAlpha), Color(25, 28, 34, 205))
        g.fillRoundRect(boardX, boardY, boardWidth, boardHeight, 8, 8)
        g.color = if (scoreFlashTicks > 0) {
            JBColor(Color(0x2BA66A), Color(0x63D993))
        } else {
            JBColor(0x344054, 0xD8DEE9)
        }
        g.drawString(text, boardX + paddingX, boardY + paddingY + metrics.ascent)
        g.font = oldFont
    }

    private fun powerColor(): Color =
        when {
            charge < 0.45 -> Color(0xE4A63A)
            charge < 0.76 -> Color(0x2BA66A)
            else -> Color(0xE05A47)
        }

    private data class HeadPoint(val x: Double, val y: Double)
    private data class ShotVelocity(val x: Double, val y: Double)

    companion object {
        private const val BALL_RADIUS = 15
        private const val DEFAULT_CHARGE = 0.42
        private const val GRAVITY = 0.38
        private const val FLOOR_BOUNCE = 0.52
        private const val WALL_BOUNCE = 0.68
        private const val RIM_BOUNCE = 0.78
        private const val RIM_COLLISION_RADIUS = 5.0
        private const val HOOP_OPENING_INSET = 9.0
        private const val SCORE_OPENING_INSET = 8.0
        private const val MIN_SCORE_FALL_SPEED = 2.6
        private const val MIN_NET_FALL_SPEED = 1.7
        private const val NET_GUIDE_HEIGHT = 48.0
        private const val SCORE_FLASH_TICKS = 20
        private const val MAX_SHOT_TICKS = 240
        private const val TRAJECTORY_STEPS = 44
        private const val TRAJECTORY_DOT_SPACING = 3
    }
}
