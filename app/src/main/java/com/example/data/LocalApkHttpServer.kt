package com.example.data

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class LocalApkHttpServer(private val context: Context) {
  private val running = AtomicBoolean(false)
  private var serverSocket: ServerSocket? = null
  private val executor = Executors.newCachedThreadPool()

  var activePort: Int = 8765
    private set

  fun start(): String? {
    if (running.get()) {
      return buildDownloadUrl()
    }
    return try {
      val socket = try {
        ServerSocket(8765)
      } catch (_: Exception) {
        ServerSocket(0)
      }
      serverSocket = socket
      activePort = socket.localPort
      running.set(true)

      executor.execute {
        while (running.get()) {
          try {
            val client = socket.accept()
            executor.execute { handleClient(client) }
          } catch (_: Exception) {
            if (!running.get()) break
          }
        }
      }
      buildDownloadUrl()
    } catch (_: Exception) {
      running.set(false)
      null
    }
  }

  fun stop() {
    running.set(false)
    try {
      serverSocket?.close()
    } catch (_: Exception) {
    } finally {
      serverSocket = null
    }
  }

  fun buildDownloadUrl(): String? {
    val ip = findLocalIpv4Address() ?: return null
    return "http://$ip:$activePort/mytinhos.apk"
  }

  fun buildLandingUrl(): String? {
    val ip = findLocalIpv4Address() ?: return null
    return "http://$ip:$activePort/"
  }

  private fun handleClient(client: Socket) {
    client.use { sock ->
      try {
        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
        val requestLine = reader.readLine() ?: return
        val path = requestLine.split(" ").getOrNull(1).orEmpty()
        val out = sock.getOutputStream()

        if (path.startsWith("/mytinhos.apk") || path.startsWith("/ubertinho.apk")) {
          val apkFile = File(context.applicationInfo.sourceDir)
          if (!apkFile.exists()) {
            val err = "APK nao encontrado".toByteArray()
            out.write("HTTP/1.1 404 Not Found\r\nContent-Length: ${err.size}\r\nConnection: close\r\n\r\n".toByteArray())
            out.write(err)
            out.flush()
            return
          }
          val length = apkFile.length()
          val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: application/vnd.android.package-archive\r\n")
            append("Content-Disposition: attachment; filename=\"mytinhos-cliente.apk\"\r\n")
            append("Content-Length: $length\r\n")
            append("Connection: close\r\n\r\n")
          }
          out.write(headers.toByteArray())
          FileInputStream(apkFile).use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
              val read = fis.read(buf)
              if (read <= 0) break
              out.write(buf, 0, read)
            }
          }
          out.flush()
        } else {
          val html =
            """
            <!doctype html>
            <html lang="pt-BR">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Baixar Mytinhos</title>
              <style>
                body { font-family: sans-serif; margin: 0; padding: 28px; background: #fff; color: #000; text-align: center; }
                .card { max-width: 380px; margin: 40px auto; padding: 24px; border-radius: 16px; background: #f3f3f3; }
                .btn { display: inline-block; margin-top: 18px; padding: 14px 22px; background: #000; color: #fff; text-decoration: none; border-radius: 12px; font-weight: bold; }
              </style>
            </head>
            <body>
              <div class="card">
                <h2>Mytinhos</h2>
                <p>Toque no botão abaixo para baixar e instalar o aplicativo.</p>
                <a class="btn" href="/mytinhos.apk">Baixar Mytinhos (.apk)</a>
              </div>
            </body>
            </html>
            """.trimIndent().toByteArray(Charsets.UTF_8)
          val headers =
            "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.size}\r\nConnection: close\r\n\r\n"
          out.write(headers.toByteArray())
          out.write(html)
          out.flush()
        }
      } catch (_: Exception) {
      }
    }
  }

  companion object {
    fun findLocalIpv4Address(): String? {
      return try {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        val candidates = mutableListOf<String>()
        while (interfaces.hasMoreElements()) {
          val iface = interfaces.nextElement()
          if (!iface.isUp || iface.isLoopback) continue
          val addrs = iface.inetAddresses
          while (addrs.hasMoreElements()) {
            val addr = addrs.nextElement()
            if (addr is Inet4Address && !addr.isLoopbackAddress) {
              val host = addr.hostAddress ?: continue
              if (iface.name.startsWith("wlan") || iface.name.startsWith("ap") || iface.name.startsWith("swlan")) {
                return host
              }
              candidates.add(host)
            }
          }
        }
        candidates.firstOrNull()
      } catch (_: Exception) {
        null
      }
    }
  }
}
