package com.barbara.chess

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var fenInput: EditText
    private lateinit var result: TextView
    private lateinit var analyzeButton: Button
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 22, 29)
        window.navigationBarColor = Color.rgb(18, 22, 29)
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(Color.rgb(18, 22, 29))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "ANALISADOR DE XADREZ"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "Análise local com Stockfish · sem conexão com partidas online"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        })
        content.addView(TextView(this).apply {
            text = "Posição FEN"
            textSize = 16f
            setTextColor(Color.WHITE)
        })
        fenInput = EditText(this).apply {
            setText("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setHint("Cole aqui a posição FEN")
            textSize = 14f
            setSingleLine(false)
            minLines = 3
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(38, 45, 56))
        }
        content.addView(fenInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8); bottomMargin = dp(14) })

        analyzeButton = Button(this).apply {
            text = "ANALISAR POSIÇÃO"
            setOnClickListener { analyze() }
        }
        content.addView(analyzeButton)
        progress = ProgressBar(this).apply { visibility = android.view.View.GONE }
        content.addView(progress, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER; topMargin = dp(12) })

        content.addView(TextView(this).apply {
            text = "RESULTADO"
            textSize = 15f
            setTextColor(Color.rgb(143, 190, 255))
            setPadding(0, dp(24), 0, dp(8))
        })
        result = TextView(this).apply {
            text = "Digite uma FEN e toque em Analisar.\n\nA posição inicial já está preenchida como exemplo."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(31, 38, 48))
        }
        content.addView(result)
        content.addView(TextView(this).apply {
            text = "Dica: FEN descreve uma posição específica do tabuleiro. Esta primeira versão analisa posições FEN; importação PGN e tabuleiro interativo ficam para a próxima etapa."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(16), 0, dp(12))
        })
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun analyze() {
        val fen = fenInput.text.toString().trim()
        if (fen.isBlank()) {
            result.text = "Informe uma posição FEN antes de analisar."
            return
        }
        analyzeButton.isEnabled = false
        progress.visibility = android.view.View.VISIBLE
        result.text = "Stockfish está analisando…"
        worker.execute {
            val output = try {
                StockfishEngine.analyze(applicationInfo.nativeLibraryDir, fen, 14)
            } catch (e: Exception) {
                "Falha na análise: ${e.message ?: e.javaClass.simpleName}\n\nConfira se o mecanismo Stockfish ARM64 foi incluído no APK."
            }
            runOnUiThread {
                result.text = output
                analyzeButton.isEnabled = true
                progress.visibility = android.view.View.GONE
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}

private object StockfishEngine {
    fun analyze(nativeLibraryDir: String, fen: String, depth: Int): String {
        val engine = File(nativeLibraryDir, "libstockfish.so")
        require(engine.exists()) { "Mecanismo Stockfish não encontrado." }
        val process = ProcessBuilder(engine.absolutePath).redirectErrorStream(true).start()
        val input = BufferedWriter(OutputStreamWriter(process.outputStream))
        val output = BufferedReader(InputStreamReader(process.inputStream))
        try {
            input.write("uci\n"); input.flush()
            readUntil(output, "uciok")
            input.write("isready\n"); input.flush()
            readUntil(output, "readyok")
            input.write("setoption name Threads value 2\n")
            input.write("setoption name Hash value 64\n")
            input.write("position fen $fen\n")
            input.write("go depth $depth\n")
            input.flush()

            var lastInfo = ""
            var bestMove = "não encontrado"
            while (true) {
                val line = output.readLine() ?: break
                if (line.startsWith("info ") && line.contains(" pv ")) lastInfo = line
                if (line.startsWith("bestmove ")) {
                    bestMove = line.substringAfter("bestmove ").substringBefore(' ')
                    break
                }
                if (line.contains("CRITICAL ERROR")) throw IllegalArgumentException(line)
            }
            val depthText = Regex("\\bdepth (\\d+)").find(lastInfo)?.groupValues?.get(1) ?: "?"
            val score = Regex("\\bscore (cp -?\\d+|mate -?\\d+)").find(lastInfo)?.groupValues?.get(1) ?: "indisponível"
            val pv = Regex("\\bpv (.+)$").find(lastInfo)?.groupValues?.get(1) ?: "indisponível"
            return "Melhor lance: $bestMove\nAvaliação: $score\nProfundidade: $depthText\nVariação principal: $pv\n\nAnálise feita localmente pelo Stockfish."
        } finally {
            try { input.write("quit\n"); input.flush() } catch (_: Exception) {}
            process.destroy()
        }
    }

    private fun readUntil(reader: BufferedReader, marker: String) {
        while (true) {
            val line = reader.readLine() ?: throw IllegalStateException("Stockfish encerrou antes de responder ($marker).")
            if (line.contains(marker)) return
            if (line.contains("CRITICAL ERROR")) throw IllegalArgumentException(line)
        }
    }
}
