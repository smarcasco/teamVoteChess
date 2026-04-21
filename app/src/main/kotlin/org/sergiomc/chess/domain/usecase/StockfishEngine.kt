package org.sergiomc.chess.domain.usecase

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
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

    private suspend fun ensureBinaryExists(): String = withContext(Dispatchers.IO) {
        val nativeDir = context.applicationInfo.nativeLibraryDir
        val stockfishFile = File(nativeDir, "libstockfish.so")
        
        if (stockfishFile.exists()) {
            Log.d(TAG, "Motor encontrado en nativeLibraryDir: ${stockfishFile.absolutePath}")
            if (!stockfishFile.canExecute()) {
                Log.w(TAG, "El motor no tiene permisos de ejecución, intentando fijarlos...")
                try {
                    stockfishFile.setExecutable(true)
                } catch (e: Exception) {
                    Log.e(TAG, "No se pudo dar permisos de ejecución: ${e.message}")
                }
            }
            return@withContext stockfishFile.absolutePath
        }

        // Si no está en nativeLibraryDir, puede que Android no lo haya extraído.
        // Como último recurso, intentamos copiarlo de assets a una carpeta donde PODAMOS intentar ejecutarlo,
        // aunque en Android 10+ esto suele fallar. La mejor solución es que jniLibs funcione.
        Log.e(TAG, "Motor NO encontrado en $nativeDir. Contenido de la carpeta:")
        File(nativeDir).listFiles()?.forEach { Log.d(TAG, " - ${it.name}") }
        
        val fallback = File(context.filesDir, "bin/stockfish")
        if (!fallback.exists()) {
            fallback.parentFile?.mkdirs()
            try {
                context.assets.open("bin/stockfish-arm64-v8a").use { input ->
                    FileOutputStream(fallback).use { output -> input.copyTo(output) }
                }
                fallback.setExecutable(true)
                Runtime.getRuntime().exec(arrayOf("chmod", "755", fallback.absolutePath)).waitFor()
            } catch (e: Exception) {
                Log.e(TAG, "Error en fallback de copia: ${e.message}")
            }
        }
        fallback.absolutePath
    }

    private suspend fun startEngine(): Boolean = withContext(Dispatchers.IO) {
        if (process != null && isProcessAlive(process)) return@withContext true
        try {
            stopEngine()
            val binaryPath = ensureBinaryExists()
            Log.d(TAG, "Iniciando proceso Stockfish en $binaryPath")
            
            // Intentamos ejecución directa, si falla probamos con sh -c
            process = try {
                ProcessBuilder(binaryPath).redirectErrorStream(true).start()
            } catch (e: Exception) {
                Log.w(TAG, "Fallo inicio directo, intentando vía sh: ${e.message}")
                ProcessBuilder("sh", "-c", binaryPath).redirectErrorStream(true).start()
            }
            
            reader = BufferedReader(InputStreamReader(process!!.inputStream))
            writer = OutputStreamWriter(process!!.outputStream)
            
            if (!isProcessAlive(process)) {
                val output = readAvailableOutput()
                Log.e(TAG, "El proceso murió. Salida: $output")
                return@withContext false
            }

            sendCommand("uci")
            val response = waitForResponse("uciok", 3000)
            if (response == null) {
                val exitValue = try { process?.exitValue() } catch (e: Exception) { "ejecutándose" }
                val output = readAvailableOutput()
                Log.e(TAG, "El motor no respondió uciok. Estado: $exitValue. Salida: $output")
                stopEngine()
                return@withContext false
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo iniciar el motor: ${e.message}")
            stopEngine()
            false
        }
    }

    private fun readAvailableOutput(): String {
        val sb = StringBuilder()
        try {
            while (reader?.ready() == true) {
                sb.append(reader?.readLine()).append("\n")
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
        if (w == null) {
            Log.e(TAG, "No se puede enviar '$cmd': writer es null")
            return
        }
        try {
            w.write("$cmd\n")
            w.flush()
            Log.d(TAG, ">> $cmd")
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando comando '$cmd': ${e.message}")
        }
    }

    private fun waitForResponse(target: String, timeoutMs: Long): String? {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val line = reader?.readLine() ?: break
            Log.d(TAG, "<< $line")
            if (line.contains(target)) return line
        }
        return null
    }

    private fun stopEngine() {
        Log.d(TAG, "Deteniendo motor...")
        process?.destroy()
        process = null
        reader = null
        writer = null
    }

    suspend fun getBestMove(fen: String, level: Int, searchTimeMs: Int): String? = withContext(Dispatchers.Default) {
        if (!startEngine()) return@withContext null
        
        try {
            sendCommand("setoption name Skill Level value $level")
            sendCommand("isready")
            waitForResponse("readyok", 2000)

            sendCommand("position fen $fen")
            sendCommand("go movetime $searchTimeMs")

            val bestMoveLine = waitForResponse("bestmove", searchTimeMs + 2000L)
            val bestMove = bestMoveLine?.split(" ")?.getOrNull(1)
            
            Log.d(TAG, "Mejor movimiento encontrado: $bestMove")
            
            stopEngine()
            bestMove
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo movimiento: ${e.message}")
            stopEngine()
            null
        }
    }
}
