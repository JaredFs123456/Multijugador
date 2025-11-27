package com.example.multijugador

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.graphics.Color
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.abs
import kotlin.math.sqrt
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import kotlin.math.sqrt




class MainActivity : AppCompatActivity() {

    private lateinit var arrowAnimator: ObjectAnimator
    private lateinit var powerAnimator: ObjectAnimator

    private var powerTravel: Float = 0f   // recorrido de la barra de potencia

    // Estado del tiro actual
    private var isDirectionChosen = false
    private var isPowerChosen = false
    private var isShotLaunched = false
    private var chosenAngle = 0f          // ángulo de la flecha
    private var chosenPower = 0f          // 0.0f a 1.0f

    // Jugadores y puntuación acumulada
    private var currentPlayer = 1
    private var scorePlayer1 = 0
    private var scorePlayer2 = 0

    //anillos
    private lateinit var targetContainer: View
    private lateinit var targetRed: View
    private lateinit var targetYellow: View

    // Rondas
    private val maxRounds = 5          // número de rondas por jugador (puedes cambiarlo)
    private var currentRound = 1       // empieza en la ronda 1
    private var isGameOver = false


    // Vistas
    private lateinit var txtJugador1: TextView
    private lateinit var txtJugador2: TextView


    private lateinit var arrowView: View
    private lateinit var ballView: View
    private lateinit var powerIndicator: View


    private lateinit var txtRonda: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rootLayout: View = findViewById(R.id.rootLayout)
        arrowView = findViewById(R.id.viewArrow)
        val powerBar: View = findViewById(R.id.powerBar)
        powerIndicator = findViewById(R.id.powerIndicator)
        ballView = findViewById(R.id.viewBall)


        txtJugador1 = findViewById(R.id.txtJugador1)
        txtJugador2 = findViewById(R.id.txtJugador2)
        txtRonda = findViewById(R.id.txtRonda)

        targetContainer = findViewById(R.id.targetContainer)
        targetRed = findViewById(R.id.targetRed)
        targetYellow = findViewById(R.id.targetYellow)

        updateScoreUI()

        // Flecha (dirección)
        startArrowAnimation(arrowView)

        // Barra de potencia
        powerBar.post {
            powerTravel = (powerBar.height - powerIndicator.height).toFloat()
        }

        // Tap global en la pantalla
        rootLayout.setOnClickListener {
            if (isGameOver) return@setOnClickListener
            when {

                // 1) Elegir dirección
                !isDirectionChosen && !isShotLaunched -> {
                    // Siempre detenemos la animación de la flecha si existe
                    if (::arrowAnimator.isInitialized) {
                        arrowAnimator.cancel()
                    }

                    // Tomamos el ángulo actual y pasamos a la barra de potencia
                    isDirectionChosen = true
                    chosenAngle = arrowView.rotation
                    startPowerAnimation(powerBar, powerIndicator)
                }


                // 2) Elegir potencia y disparar
// 2) Elegir potencia y disparar
                isDirectionChosen && !isPowerChosen && !isShotLaunched -> {
                    if (::powerAnimator.isInitialized && powerAnimator.isRunning) {
                        powerAnimator.cancel()
                        isPowerChosen = true

                        // Potencia [0,1] según posición de la barra
                        if (powerTravel > 0f) {
                            val positionFromBottom = -powerIndicator.translationY
                            val fraction = (positionFromBottom / powerTravel).coerceIn(0f, 1f)
                            chosenPower = fraction
                        } else {
                            chosenPower = 0f
                        }

                        // Lanzar la bola. Al terminar la animación calculamos la puntuación real
                        launchBall(ballView) {
                            val shotScore = calculateShotScoreFromPosition(ballView)
                            applyScore(shotScore)
                            Toast.makeText(
                                this,
                                "Jugador $currentPlayer obtuvo $shotScore puntos",
                                Toast.LENGTH_SHORT
                            ).show()

                            resetShotState(
                                arrowView = arrowView,
                                powerIndicator = powerIndicator
                            )
                            switchPlayer()
                        }

                    }
                }


                else -> {
                    // taps extra se ignoran por ahora
                }
            }
        }
    }




    // --------- LÓGICA DE PUNTUACIÓN TIPO TIRO CON ARCO ---------

    /**
     * Calcula los puntos del tiro (0,2,4,6,8,10) según:
     *  - Qué tan centrado está el ángulo (0° es perfecto)
     *  - Qué tan cerca estamos de una potencia ideal (por ejemplo 70%)
     */

    private fun updatePlayerColors() {
        // Colores distintos para cada jugador
        val arrowColor: Int
        val ballColor: Int

        if (currentPlayer == 1) {
            arrowColor = Color.parseColor("#FF5252")  // rojo para J1
            ballColor = Color.parseColor("#BA68C8")   // morado para J1
        } else {
            arrowColor = Color.parseColor("#40C4FF")  // azul para J2
            ballColor = Color.parseColor("#FFEB3B")   // amarillo para J2
        }

        // Cambiamos color de la flecha
        arrowView.setBackgroundColor(arrowColor)

        // Tint al círculo de la bola, manteniendo la forma redonda
        ballView.background?.setTint(ballColor)
    }

    private fun endGame() {
        isGameOver = true

        val message = when {
            scorePlayer1 > scorePlayer2 ->
                "Ganador: Jugador 1\n\nMarcador final: $scorePlayer1 vs $scorePlayer2"
            scorePlayer2 > scorePlayer1 ->
                "Ganador: Jugador 2\n\nMarcador final: $scorePlayer2 vs $scorePlayer1"
            else ->
                "Empate\n\nMarcador final: $scorePlayer1 vs $scorePlayer2"
        }

        AlertDialog.Builder(this)
            .setTitle("Fin de la partida")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Nueva partida") { _, _ ->
                resetGame()
            }
            .setNegativeButton("Salir") { _, _ ->
                finish()
            }
            .show()
    }


    private fun resetGame() {
        // Reiniciar puntuaciones y rondas
        scorePlayer1 = 0
        scorePlayer2 = 0
        currentRound = 1
        currentPlayer = 1
        isGameOver = false

        // Reiniciar flecha y barra
        val arrowView: View = findViewById(R.id.viewArrow)
        val powerIndicator: View = findViewById(R.id.powerIndicator)
        resetShotState(arrowView, powerIndicator)

        updateScoreUI()
    }

    private fun calculateShotScoreFromPosition(ballView: View): Int {
        // 1) Centro de la bola en pantalla
        val ballLocation = IntArray(2)
        ballView.getLocationOnScreen(ballLocation)
        val ballCenterX = ballLocation[0] + ballView.width / 2f
        val ballCenterY = ballLocation[1] + ballView.height / 2f

        // 2) Centro del blanco (targetContainer) en pantalla
        val targetLocation = IntArray(2)
        targetContainer.getLocationOnScreen(targetLocation)
        val targetCenterX = targetLocation[0] + targetContainer.width / 2f
        val targetCenterY = targetLocation[1] + targetContainer.height / 2f

        // 3) Distancia entre centros
        val dx = ballCenterX - targetCenterX
        val dy = ballCenterY - targetCenterY
        val distance = sqrt(dx * dx + dy * dy)

        // 4) Radios de los círculos (en píxeles)
        val outerRadius = targetContainer.width / 2f  // azul

        val redParams = targetRed.layoutParams as FrameLayout.LayoutParams
        val yellowParams = targetYellow.layoutParams as FrameLayout.LayoutParams

        val redRadius = (targetContainer.width - 2 * redParams.leftMargin) / 2f
        val yellowRadius = (targetContainer.width - 2 * yellowParams.leftMargin) / 2f

        // 5) Decidir en qué anillo cayó:
        // amarillo (centro) = 10
        // rojo (medio)      = 5
        // azul (exterior)   = 2
        // fuera             = 0
        return when {
            distance <= yellowRadius -> 10
            distance <= redRadius -> 5
            distance <= outerRadius -> 2
            else -> 0
        }
    }



    private fun applyScore(shotScore: Int) {
        if (currentPlayer == 1) {
            scorePlayer1 += shotScore
        } else {
            scorePlayer2 += shotScore
        }
        updateScoreUI()
    }

    private fun switchPlayer() {
        if (currentPlayer == 1) {
            // Pasamos de Jugador 1 a Jugador 2 en la misma ronda
            currentPlayer = 2
        } else {
            // Terminó el turno del Jugador 2 → termina la ronda actual
            if (currentRound >= maxRounds) {
                // Ya no hay más rondas → fin del juego
                endGame()
                return
            } else {
                currentRound++
                currentPlayer = 1
            }
        }

        updateScoreUI()
    }



    private fun updateScoreUI() {
        txtJugador1.text = "J1: $scorePlayer1"
        txtJugador2.text = "J2: $scorePlayer2"
        txtRonda.text = "Ronda $currentRound / $maxRounds"

        if (currentPlayer == 1) {
            txtJugador1.setTextColor(Color.YELLOW)
            txtJugador2.setTextColor(Color.WHITE)
        } else {
            txtJugador1.setTextColor(Color.WHITE)
            txtJugador2.setTextColor(Color.YELLOW)
        }

        updatePlayerColors()
    }


    // --------- ANIMACIONES ---------

    private fun startArrowAnimation(arrowView: View) {
        arrowView.post {
            arrowView.pivotX = arrowView.width / 2f
            arrowView.pivotY = arrowView.height.toFloat()

            arrowAnimator = ObjectAnimator.ofFloat(arrowView, "rotation", -45f, 45f).apply {
                duration = 800
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                start()
            }
        }
    }

    private fun startPowerAnimation(powerBar: View, indicator: View) {
        indicator.post {
            powerTravel = (powerBar.height - indicator.height).toFloat()

            powerAnimator = ObjectAnimator.ofFloat(
                indicator,
                "translationY",
                0f,
                -powerTravel
            ).apply {
                duration = 800
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                start()
            }

            isPowerChosen = false
            chosenPower = 0f
        }
    }

    private fun launchBall(ballView: View, onEnd: () -> Unit) {
        isShotLaunched = true

        val baseDistanceY = -800f
        val radians = Math.toRadians(chosenAngle.toDouble())
        val distanceY = baseDistanceY * chosenPower.coerceAtLeast(0.2f)
        val distanceX = (-Math.tan(radians) * distanceY).toFloat()

        val pvhX = PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0f, distanceX)
        val pvhY = PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0f, distanceY)

        val ballAnimator = ObjectAnimator.ofPropertyValuesHolder(ballView, pvhX, pvhY).apply {
            duration = 700
        }

        ballAnimator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                super.onAnimationEnd(animation)

                // 1️⃣ Primero calculamos y aplicamos el puntaje (tu lambda)
                onEnd()

                // 2️⃣ Luego regresamos la bola a su posición inicial
                ballView.translationX = 0f
                ballView.translationY = 0f
            }
        })

        ballAnimator.start()
    }


    private fun resetShotState(arrowView: View, powerIndicator: View) {
        // Cancelamos animaciones anteriores si existen
        if (::arrowAnimator.isInitialized) {
            arrowAnimator.cancel()
        }
        if (::powerAnimator.isInitialized) {
            powerAnimator.cancel()
        }

        // Reseteamos estado del tiro
        isDirectionChosen = false
        isPowerChosen = false
        isShotLaunched = false
        chosenAngle = 0f
        chosenPower = 0f

        // Flecha de nuevo al centro y empezamos metrónomo
        arrowView.rotation = 0f
        startArrowAnimation(arrowView)

        // Indicador de potencia abajo
        powerIndicator.translationY = 0f
    }


    override fun onDestroy() {
        super.onDestroy()
        if (::arrowAnimator.isInitialized) {
            arrowAnimator.cancel()
        }
        if (::powerAnimator.isInitialized) {
            powerAnimator.cancel()
        }
    }
}
