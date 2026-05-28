package com.example.lab4
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    private val backgroundBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.galaxy_background)
    private var backgroundScaledBitmap: Bitmap? = null
    private val thread: GameThread
    private val firingObjects = mutableListOf<FiringObject>()
    private val opponents = mutableListOf<Opponent>()
    private var boss: Opponent? = null
    private var bossSpawnCounter = 0
    private val bossBitmap: Bitmap = Bitmap.createScaledBitmap(BitmapFactory.decodeResource(resources,R.drawable.alian),250,250,false)
    private val spaceshipBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.rocket_2)
    private var spaceshipX = 300f
    private var spaceshipY = 0f
    private var score: Int = 0
    private var highScore: Int = 0
    private var lives: Int = 3
    private var levels: Int = 1

    private var bulletLevel: Int = 1
    private var gameOver: Boolean = false

    // Reduce the initial speed of opponents
    private var opponentBaseSpeed = 5f
    private var firingObjectBaseSpeed = 20f

    private val scorePaint: Paint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
    }

    private val gameOverPaint: Paint = Paint().apply {
        color = Color.RED
        textSize = 100f
    }

    // List of opponent bitmaps
    private val opponentBitmaps: List<Bitmap> = listOf(
        BitmapFactory.decodeResource(resources, R.drawable.rocket),
        BitmapFactory.decodeResource(resources, R.drawable.rocket_2),
        BitmapFactory.decodeResource(resources, R.drawable.alian)
        // Add more images as needed
    ).filterNotNull() // Ensure no null bitmaps are added

    init {
        holder.addCallback(this)
        thread = GameThread(holder, this)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        backgroundScaledBitmap = Bitmap.createScaledBitmap(backgroundBitmap, width, height, true)
        spaceshipY = height - 180f
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        var retry = true
        thread.running = false
        while (retry) {
            try {
                thread.join()
                retry = false
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread.running = true
        thread.start()
    }

    @Synchronized
    fun update() {
        if (gameOver) return

        // Further reduce the rate of speed increase
        opponentBaseSpeed += score * 0.0001f
        firingObjectBaseSpeed += score * 0.0005f

        bulletLevel = when {
            score >=240 -> 3
            score >=120 -> 2
            else -> 1
        }

        // Cap the maximum speed (optional)
        val maxSpeed = 15f
        if (opponentBaseSpeed > maxSpeed) {
            opponentBaseSpeed = maxSpeed
        }
        if (firingObjectBaseSpeed > maxSpeed) {
            firingObjectBaseSpeed = maxSpeed
        }

        firingObjects.forEach { it.update() }
        firingObjects.removeAll { it.isOffScreen(height) }

        opponents.forEach { it.update(width) }
        opponents.removeAll { it.isOffScreen(height) }

        if (score >= 150 && boss == null) {
            boss = Opponent(
                x = width / 2f - 125f,
                y = 80f,
                speedY = 0f,
                bitmap = bossBitmap,
                speedX = 5f,
                isBoss = true
            )
        }
        boss?.update(width)
        boss?.let {
            bossSpawnCounter++

            if (bossSpawnCounter >= 90) { // ~1.5 giây (60fps)
                val smallEnemy = Opponent(
                    x = it.x + it.width / 2f - 50f,
                    y = it.y + it.height,
                    speedY = opponentBaseSpeed,
                    bitmap = opponentBitmaps.random(),
                    speedX = listOf(-2f, 0f, 2f).random())
                opponents.add(smallEnemy)
                bossSpawnCounter = 0
            }
        }

        val firingObjectsCopy = ArrayList(firingObjects)
        val opponentsCopy = ArrayList(opponents)

        for (firingObject in firingObjectsCopy) {
            for (opponent in opponentsCopy) {
                if (firingObject.rect.intersect(opponent.getRect())) {
                    firingObjects.remove(firingObject)

                    opponent.health--

                    if (opponent.health<=0){
                        opponents.remove(opponent)
                        score +=10
                    }

                    break
                }
            }
        }

        for (opponent in opponentsCopy) {
            if (opponent.y + opponent.height >= height - 100) {
                opponents.remove(opponent)
                lives--

                if (lives<=0){
                    if (score > highScore){
                        highScore = score
                    }
                    gameOver = true
                }

                break
            }
        }

        if (Random.nextFloat() < 0.02) {
            val randomBitmap = opponentBitmaps.randomOrNull()
            if (randomBitmap != null) {
                // Resize the bitmap if needed
                val speedX = listOf(-3f, 0f, 3f).random()
                val resizedBitmap = Bitmap.createScaledBitmap(randomBitmap, 100, 100, false)
                val opponent = Opponent(Random.nextFloat() * (width - 80), -80f, opponentBaseSpeed, resizedBitmap,speedX)
                opponents.add(opponent)
            }
        }
    }

    @Synchronized
    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        drawBackground(canvas)
        boss?.draw(canvas)
        canvas.drawBitmap(spaceshipBitmap, spaceshipX, spaceshipY, null)

        // Draw custom images for opponents
        opponents.forEach { it.draw(canvas) }

        // Draw other elements like firing objects and score
        firingObjects.forEach { it.draw(canvas) }
        canvas.drawText("Score: $score", 50f, 160f, scorePaint)
        canvas.drawText("High score: $highScore",50f,100f, scorePaint)
        canvas.drawText(
            "Lives: $lives",
            width - scorePaint.measureText("Lives: $lives") - 50f,
            160f,
            scorePaint
        )


        if (gameOver) {
            canvas.drawText("Game Over", width / 2f - 200f, height / 2f, gameOverPaint)
        }
    }

    private fun drawBackground(canvas: Canvas) {
        backgroundScaledBitmap?.let {
            canvas.drawBitmap(it, 0f, 0f, null)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                resetGame()
                return true
            }
            return super.onTouchEvent(event)
        }

        if (event.action == MotionEvent.ACTION_DOWN) {
            performClick()
            spaceshipX = event.x - spaceshipBitmap.width / 2f
            val centerX = spaceshipX + spaceshipBitmap.width / 2f
            val gap = 15f
            val leftX = centerX - gap
            val rightX = centerX + gap
            val bulletY = spaceshipY

            synchronized(this) {
                when (bulletLevel) {
                    1 -> {
                        firingObjects.add(
                            FiringObject(centerX, bulletY, firingObjectBaseSpeed, 0f)
                        )
                    }

                    2 -> {
                        firingObjects.add(
                            FiringObject(leftX, bulletY, firingObjectBaseSpeed, 0f)
                        )
                        firingObjects.add(
                            FiringObject(rightX, bulletY, firingObjectBaseSpeed, 0f)
                        )
                    }

                    else -> {
                        firingObjects.add(
                            FiringObject(leftX, bulletY, firingObjectBaseSpeed, -2f)
                        )
                        firingObjects.add(
                            FiringObject(centerX, bulletY, firingObjectBaseSpeed, 0f)
                        )
                        firingObjects.add(
                            FiringObject(rightX, bulletY, firingObjectBaseSpeed, 2f)
                        )
                    }
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun resetGame() {
        if (score > highScore) {
            highScore = score
        }
        score = 0
        lives = 3
        levels = 1
        opponentBaseSpeed = 5f
        firingObjectBaseSpeed = 20f
        synchronized(this) {
            firingObjects.clear()
            opponents.clear()
        }
        gameOver = false
    }
}
