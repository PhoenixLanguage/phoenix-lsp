package me.felek.phoenix.lsp

import org.eclipse.lsp4j.launch.LSPLauncher

/**
 * @className: Main
 * @author: Felek
 * @date: 12/25/26 6:43 PM
 */

fun main() {
    val server = PhoenixLanguageServer()
    val launcher = LSPLauncher.createServerLauncher(server, System.`in`, System.out)
    server.connect(launcher.remoteProxy)
    launcher.startListening()
}
