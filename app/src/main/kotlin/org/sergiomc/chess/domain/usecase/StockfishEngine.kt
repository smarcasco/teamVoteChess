package org.sergiomc.chess.domain.usecase

import android.content.Context
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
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
        val stockfishFile = File(nativeDir, "libstockfish.so")
        
        if (stockfishFile.exists() && stockfishFile.length() > 0) {
            Log.d(TAG, "Motor encontrado en nativeLibraryDir: ${stockfishFile.absolutePath} (${stockfishFile.length()} bytes)")
            return@withContext stockfishFile.absolutePath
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
        
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            if (reader?.ready() == true) {
                val line = reader?.readLine()
                if (line == null) {
                    Log.d(TAG, "<< EOF (Stream cerrado)")
                    return@withContext null
                }
                Log.d(TAG, "<< $line")
                if (line.contains(target)) return@withContext line
            } else {
                delay(50) 
            }
            
            if (!isProcessAlive(process)) {
                Log.w(TAG, "El proceso murió mientras esperábamos '$target'")
                return@withContext null
            }
        }
        null
    }

    private fun stopEngine() {
        if (process != null) {
            Log.d(TAG, "Deteniendo motor...")
            process?.destroy()
            process = null
        }
        reader = null
        writer = null
    }

    suspend fun getBestMove(fen: String, level: Int, searchTimeMs: Int): String? = mutex.withLock {
        withContext(Dispatchers.Default) {
            Log.d(TAG, "Iniciando getBestMove para FEN: $fen")
            if (!startEngine()) {
                Log.e(TAG, "No se pudo iniciar el motor Stockfish")
                return@withContext null
            }
            
            try {
                // 1. Asegurar que el motor responde. Si no, reiniciar.
                if (waitForResponse("readyok", 500) == null) {
                    sendCommand("isready")
                    if (waitForResponse("readyok", 2000) == null) {
                        Log.w(TAG, "El motor no responde a isready. Reiniciando...")
                        stopEngine()
                        if (!startEngine()) return@withContext null
                    }
                }

                // 2. Limpiar y preparar
                readAvailableOutput()
                sendCommand("ucinewgame")
                sendCommand("isready")
                if (waitForResponse("readyok", 2000) == null) {
                    Log.e(TAG, "Fallo tras ucinewgame")
                    return@withContext null
                }

                // 3. Configurar y buscar
                sendCommand("setoption name Skill Level value $level")
                sendCommand("position fen $fen")
                sendCommand("go movetime $searchTimeMs")

                Log.d(TAG, "Esperando bestmove por ${searchTimeMs + 5000}ms...")
                val bestMoveLine = waitForResponse("bestmove", searchTimeMs + 5000L)
                val bestMove = bestMoveLine?.split(" ")?.getOrNull(1)
                
                if (bestMove == null) {
                    Log.w(TAG, "Stockfish no devolvió bestmove a tiempo o devolvió null")
                } else {
                    Log.d(TAG, "Resultado Stockfish: $bestMove")
                }
                
                bestMove
            } catch (e: Exception) {
                Log.e(TAG, "Error crítico en getBestMove: ${e.message}")
                stopEngine()
                null
            }
        }
    }
}
