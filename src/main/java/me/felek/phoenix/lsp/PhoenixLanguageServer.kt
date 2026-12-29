package me.felek.phoenix.lsp

import org.eclipse.lsp4j.CompletionOptions
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.InitializeResult
import org.eclipse.lsp4j.ServerCapabilities
import org.eclipse.lsp4j.TextDocumentSyncKind
import org.eclipse.lsp4j.services.LanguageClient
import org.eclipse.lsp4j.services.LanguageClientAware
import org.eclipse.lsp4j.services.LanguageServer
import org.eclipse.lsp4j.services.TextDocumentService
import org.eclipse.lsp4j.services.WorkspaceService
import java.util.concurrent.CompletableFuture
import kotlin.system.exitProcess

/**
 * @className: PhoenixLanguageServer
 * @author: Felek
 * @date: 12/25/26 6:45 PM
 */

class PhoenixLanguageServer : LanguageServer, LanguageClientAware {
    private val documentService = PhoenixDocumentService()
    private val wsService = PhoenixWorkspaceService()

    override fun initialize(params: InitializeParams?): CompletableFuture<InitializeResult?>? {
        val cap = ServerCapabilities()
        cap.setTextDocumentSync(TextDocumentSyncKind.Full)
        val completion = CompletionOptions()
        completion.triggerCharacters = listOf(".")
        cap.completionProvider = completion
        return CompletableFuture.completedFuture(InitializeResult(cap))
    }

    override fun shutdown(): CompletableFuture<in Any>? {
        return CompletableFuture.completedFuture(null)
    }

    override fun exit() {
        exitProcess(0)
    }

    override fun getTextDocumentService(): TextDocumentService {
        return documentService
    }

    override fun getWorkspaceService(): WorkspaceService {
        return wsService
    }

    override fun connect(client: LanguageClient?) {
        documentService.client = client
    }
}