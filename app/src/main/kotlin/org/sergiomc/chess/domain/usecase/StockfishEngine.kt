package org.sergiomc.chess.domain.usecase

import android.content.Context
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockfishEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val TAG = "StockfishEngine"
    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: OutputStreamWriter? = null
    private val mutex = Mutex()

    private fun getAssetsBinaryName(): String {
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        return when {
            abi.startsWith("arm64") -> "stockfish-arm64-v8a"
            abi.startsWith("armeabi") -> "stockfish-arm64-v8a" // fallback to arm64
            else -> "stockfish-arm64-v8a"
        }
    }

    private suspend fun ensureBinaryExists(): String = withContext(Dispatchers.IO) {
        val nativeDir = context.applicationInfo.nativeLibraryDir
        // Prioritize the 16KB aligned binary
        val stockfishFile = File(nativeDir, "libstockfish_bin.so")
        
        if (stockfishFile.exists() && stockfishFile.length() > 0) {
            Log.d(TAG, "Motor encontrado en nativeLibraryDir: ${stockfishFile.absolutePath} (${stockfishFile.length()} bytes)")
            return@withContext stockfishFile.absolutePath
        }

        // Fallback to original name if bin not found
        val originalFile = File(nativeDir, "libstockfish.so")
        if (originalFile.exists() && originalFile.length() > 0) {
            Log.d(TAG, "Motor original encontrado en nativeLibraryDir: ${originalFile.absolutePath}")
            return@withContext originalFile.absolutePath
        }

        Log.w(TAG, "Motor NO encontrado o vacío en $nativeDir. Intentando fallback desde assets.")

        // On Android 10+ (API 29+), apps cannot execute from writable dirs.
        // We must use nativeLibraryDir. If not found there, log a clear error.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Log.e(TAG, "Android 10+: solo se puede ejecutar desde nativeLibraryDir. " +
                    "Asegúrate de que libstockfish.so está en jniLibs/arm64-v8a/")
            return@withContext stockfishFile.absolutePath // will fail, but with a clear error
        }

        // Android 9 and below: copy to filesDir and execute from there
        val fallback = File(context.filesDir, "bin/stockfish")
        if (!fallback.exists() || fallback.length() == 0L) {
            fallback.parentFile?.mkdirs()
            try {
                val assetName = getAssetsBinaryName()
                Log.d(TAG, "Copiando $assetName desde assets a ${fallback.absolutePath}")
                context.assets.open("bin/$assetName").use { input ->
                    FileOutputStream(fallback).use { output -> input.copyTo(output) }
                }
                fallback.setExecutable(true, false)
                Log.d(TAG, "Copia completada: ${fallback.length()} bytes")
            } catch (e: Exception) {
                Log.e(TAG, "Error en fallback de copia: ${e.message}")
            }
        }
        fallback.absolutePath
    }

    private suspend fun startEngine(): Boolean = withContext(Dispatchers.IO) {
        if (process != null && isProcessAlive(process)) return@withContext true
        
        val binaryPath = ensureBinaryExists()
        
        // Intento 1: Ejecución directa
        if (attemptStart(binaryPath, useShell = false)) return@withContext true
        
        Log.w(TAG, "Intento directo fallido, probando vía 'sh -c'...")
        
        // Intento 2: Vía shell (a veces necesario en Android para ejecutar .so)
        if (attemptStart(binaryPath, useShell = true)) return@withContext true

        Log.e(TAG, "No se pudo iniciar el motor de ninguna forma.")
        false
    }

    private suspend fun attemptStart(binaryPath: String, useShell: Boolean): Boolean {
        stopEngine()
        return try {
            val pb = if (useShell) {
                ProcessBuilder("sh", "-c", binaryPath)
            } else {
                ProcessBuilder(binaryPath)
            }
            
            pb.redirectErrorStream(true)
            pb.directory(context.filesDir) 
            
            process = pb.start()
            reader = BufferedReader(InputStreamReader(process!!.inputStream))
            writer = OutputStreamWriter(process!!.outputStream)

            delay(200) // Tiempo para que el SO asigne pipes

            if (!isProcessAlive(process)) {
                val exitCode = try { process?.exitValue() } catch (e: Exception) { "?" }
                val out = readAvailableOutput()
                Log.e(TAG, "Proceso muerto tras iniciar (shell=$useShell). ExitCode=$exitCode. Salida: $out")
                Log.e(TAG, "  Binary: $binaryPath, exists=${File(binaryPath).exists()}, size=${File(binaryPath).length()}")
                Log.e(TAG, "  ABI soportados: ${Build.SUPPORTED_ABIS.joinToString()}")
                return false
            }

            sendCommand("uci")
            val response = waitForResponse("uciok", 3000)

            if (response != null) {
                Log.d(TAG, "Stockfish iniciado correctamente (shell=$useShell)")
                return true
            }
            
            val out = readAvailableOutput()
            Log.w(TAG, "Sin respuesta uciok (shell=$useShell). Salida: $out")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error en attemptStart (shell=$useShell): ${e.message}")
            false
        }
    }

    private fun readAvailableOutput(): String {
        val sb = StringBuilder()
        try {
            while (reader?.ready() == true) {
                val line = reader?.readLine() ?: break
                sb.append(line).append("\n")
            }
        } catch (e: Exception) {
            sb.append("Error leyendo salida: ${e.message}")
        }
        return sb.toString()
    }

    private fun isProcessAlive(p: Process?): Boolean {
        return try {
            p?.exitValue()
            false
        } catch (e: IllegalThreadStateException) {
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun sendCommand(cmd: String) {
        val w = writer
        if (w == null) return
        try {
            w.write("$cmd\n")
            w.flush()
            Log.d(TAG, ">> $cmd")
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando '$cmd': ${e.message}")
        }
    }

    private suspend fun waitForResponse(target: String, timeoutMs: Long): String? = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        try {
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                val r = reader ?: break
                if (r.ready()) {
                    val line = r.readLine() ?: break
                    // Log.d(TAG, "<< $line") // Habilitar solo para debug profundo
                    val trimmed = line.trim()
                    // Detectamos el target al inicio o como palabra completa
                    if (trimmed.contains(target)) {
                        return@withContext line
                    }
                } else {
                    delay(50) // No saturamos el hilo mientras esperamos
                }
                
                if (!isProcessAlive(process)) {
                    Log.w(TAG, "El proceso murió mientras esperábamos '$target'")
                    return@withContext null
                }
            }
        } catch (e: CancellationException) {
            throw e  // Must propagate so the mutex is released promptly
        } catch (e: Exception) {
            Log.e(TAG, "Error en lectura: ${e.message}")
        }
        null
    }

    private fun stopEngine() {
        val p = process
        val r = reader
        val w = writer
        
        process = null
        reader = null
        writer = null

        // Limpieza en segundo plano sin comprobaciones de versión innecesarias
        // ya que minSdk es 28 (Android 9) y destroyForcibly es de la 26.
        Thread {
            try {
                r?.close()
                w?.close()
                p?.destroyForcibly()
            } catch (e: Exception) {
                // Silencioso en hilos de limpieza
            }
        }.start()
    }

    data class StockfishEval(
        val centipawns: Int?,  // null if mate
        val mateIn: Int?       // null if no forced mate; negative = opponent mates
    )

    suspend fun getEvaluation(fen: String, searchTimeMs: Int = 500): StockfishEval? = mutex.withLock {
        withContext(Dispatchers.Default) {
            stopEngine()
            delay(100)
            if (!startEngine()) return@withContext null
            try {
                sendCommand("ucinewgame")
                sendCommand("isready")
                waitForResponse("readyok", 1500)
                sendCommand("position fen $fen")
                sendCommand("isready")
                waitForResponse("readyok", 1000)
                sendCommand("go movetime $searchTimeMs")

                var lastEval: StockfishEval? = null
                val deadline = System.currentTimeMillis() + searchTimeMs + 5000L
                while (System.currentTimeMillis() < deadline) {
                    val r = reader ?: break
                    val line = if (r.ready()) r.readLine() ?: break else { delay(20); continue }
                    if (line.startsWith("info") && line.contains("score")) {
                        val cpMatch = Regex("score cp (-?\\d+)").find(line)
                        val mateMatch = Regex("score mate (-?\\d+)").find(line)
                        lastEval = when {
                            mateMatch != null -> StockfishEval(null, mateMatch.groupValues[1].toInt())
                            cpMatch != null   -> StockfishEval(cpMatch.groupValues[1].toInt(), null)
                            else -> lastEval
                        }
                    }
                    if (line.startsWith("bestmove")) break
                }
                stopEngine()
                lastEval
            } catch (e: CancellationException) {
                stopEngine()
                throw e  // Must propagate so the mutex is released promptly
            } catch (e: Exception) {
                Log.e(TAG, "ERROR en getEvaluation: ${e.message}")
                stopEngine()
                null
            }

        }
    }

    suspend fun getBestMove(fen: String, level: Int, searchTimeMs: Int, isChess960: Boolean = false): String? = mutex.withLock {
        withContext(Dispatchers.Default) {
            Log.d(TAG, "[1/5] FEN RECIBIDO: $fen")
            
            // 1. Limpieza asíncrona (no bloquea este flujo)
            stopEngine()
            
            // Pequeña espera para que el SO procese el cierre
            delay(100)
            
            if (!startEngine()) {
                Log.e(TAG, "FALLO: No se pudo iniciar Stockfish")
                return@withContext null
            }
            
            try {
                Log.d(TAG, "[2/5] UCI Handshake / Reset...")
                sendCommand("ucinewgame")
                sendCommand("setoption name UCI_Chess960 value ${if (isChess960) "true" else "false"}")
                sendCommand("isready")
                waitForResponse("readyok", 1500)

                Log.d(TAG, "[3/5] Configurando posición...")
                sendCommand("setoption name Skill Level value $level")
                sendCommand("position fen $fen")
                sendCommand("isready")
                waitForResponse("readyok", 1000)

                Log.d(TAG, "[4/5] Lanzando búsqueda ($searchTimeMs ms)...")
                sendCommand("go movetime $searchTimeMs")

                val bestMoveLine = waitForResponse("bestmove", searchTimeMs + 5000L)
                val bestMove = bestMoveLine?.split(" ")?.getOrNull(1)
                
                Log.d(TAG, "[5/5] RESULTADO: $bestMove")
                
                // Limpieza final asíncrona
                stopEngine()
                
                bestMove
            } catch (e: CancellationException) {
                stopEngine()
                throw e  // Must propagate so the mutex is released promptly
            } catch (e: Exception) {
                Log.e(TAG, "ERROR en getBestMove: ${e.message}")
                stopEngine()
                null
            }
        }
    }
}
