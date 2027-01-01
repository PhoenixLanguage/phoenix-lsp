package me.felek.phoenix.lsp

import jdk.jshell.Diag
import me.felek.bright.parser.PhoenixLexer
import me.felek.fenix.compiler.Diagnostic
import me.felek.fenix.compiler.PhoenixCompiler
import org.antlr.runtime.CharStream
import org.antlr.v4.runtime.CharStreams
import org.eclipse.lsp4j.CompletionItem
import org.eclipse.lsp4j.CompletionItemKind
import org.eclipse.lsp4j.CompletionList
import org.eclipse.lsp4j.CompletionParams
import org.eclipse.lsp4j.DiagnosticSeverity
import org.eclipse.lsp4j.DidChangeTextDocumentParams
import org.eclipse.lsp4j.DidCloseTextDocumentParams
import org.eclipse.lsp4j.DidOpenTextDocumentParams
import org.eclipse.lsp4j.DidSaveTextDocumentParams
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.PublishDiagnosticsParams
import org.eclipse.lsp4j.Range
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.LanguageClient
import org.eclipse.lsp4j.services.LanguageClientAware
import org.eclipse.lsp4j.services.TextDocumentService
import java.net.URI
import java.nio.file.Paths
import java.util.concurrent.CompletableFuture

/**
 * @className: PhoenixDocumentService
 * @author: Felek
 * @date: 12/25/26 6:46 PM
 */

class PhoenixDocumentService : TextDocumentService {
    var client: LanguageClient? = null
    val documents: MutableMap<String, String> = mutableMapOf()

    override fun didOpen(params: DidOpenTextDocumentParams?) {
        documents[params!!.textDocument.uri] = params.textDocument.text
        checkFile(params!!.textDocument.uri, params.textDocument.text)
    }

    override fun didChange(params: DidChangeTextDocumentParams?) {
        if (params!!.contentChanges.isEmpty()) {
            return
        }

        documents[params.textDocument.uri] = params.contentChanges.last().text
        checkFile(params.textDocument.uri, params.contentChanges.last().text)
    }

    override fun didClose(params: DidCloseTextDocumentParams?) {
        if (client != null) {
            documents.remove(params!!.textDocument.uri)
            client!!.publishDiagnostics(PublishDiagnosticsParams(params!!.textDocument.uri, ArrayList()))
        }
    }

    override fun didSave(params: DidSaveTextDocumentParams?) {
    }

    fun checkFile(utl: String, code: String) {
        val diagnostics: MutableList<org.eclipse.lsp4j.Diagnostic> = mutableListOf()

        for (err in PhoenixCompiler.analyze(code, Paths.get(URI.create(utl)).fileName.toString().substringBeforeLast("."))) {
            val line = maxOf(0, err.line - 1)
            val col = maxOf(0, err.column)
            diagnostics.add(org.eclipse.lsp4j.Diagnostic(Range(Position(line, col), Position(line, col + 1)), err.message, DiagnosticSeverity.Error, "phoenix"))
        }
        client?.publishDiagnostics(PublishDiagnosticsParams(utl, diagnostics))
    }

    override fun completion(position: CompletionParams?): CompletableFuture<Either<List<CompletionItem?>?, CompletionList?>?>? {
        val code = documents[position!!.textDocument.uri]
        if (code != null) {
            val path = Paths.get(URI.create(position.textDocument.uri))
            val otherFiles: MutableList<String> = mutableListOf()
            for (file in path.parent?.toFile()?.listFiles() ?: emptyArray()){
                if (file.toPath() != path && (file.name.endsWith(".fnx"))) {
                    otherFiles.add(file.absolutePath)
                }
            }

            val dots = PhoenixCompiler.afterDot(code, path.fileName.toString().substringAfterLast('.'), position.position.line, position.position.character, otherFiles)
            if (dots != null) {
                val dotItems = mutableListOf<CompletionItem>()
                for (m in dots) {
                    val item = CompletionItem(m[0])
                    item.detail = m[1]
                    item.kind = if (m[1].startsWith("(")) CompletionItemKind.Method else CompletionItemKind.Field
                    dotItems.add(item)
                }

                return CompletableFuture.completedFuture(Either.forLeft(dotItems))
            }
        }

        val items: MutableList<CompletionItem> =mutableListOf()
        val added = HashSet<String>()

        for (kewyword in listOf("module", "using", "pub", "loc", "class", "true", "false", "null", "func", "init", "var", "const", "if", "else", "while", "for", "break", "continue", "do", "return", "is", "as", "this")) {
            if (added.add(kewyword)) {
                val item = CompletionItem(kewyword)
                item.kind = CompletionItemKind.Keyword
                items.add(item)
            }
        }

        for (type in listOf("Int", "Float", "Bool", "Str", "Void", "Null")) {
            if (added.add(type)) {
                val item = CompletionItem(type)
                item.kind = CompletionItemKind.Class
                items.add(item)
            }
        }


        if (code != null) {
            val cursorLine = position.position.line + 1
            val lexer = PhoenixLexer(CharStreams.fromString(code))
            val tokens = lexer.allTokens

            for (i in 0 until tokens.size - 1) {
                val cur = tokens[i]
                val next = tokens[i+1]

                if (cur.text == "func" && next.type == PhoenixLexer.ID) {
                    if (added.add(next.text)) {
                        val item = CompletionItem(next.text)
                        item.kind = CompletionItemKind.Function
                        items.add(item)
                    }
                } else if (cur.text == "class" && next.type == PhoenixLexer.ID) {
                    if (added.add(next.text)) {
                        val item = CompletionItem(next.text)
                        item.kind = CompletionItemKind.Class
                        items.add(item)
                    }
                } else if (cur.line <= cursorLine && (cur.type == PhoenixLexer.VAR || cur.type == PhoenixLexer.CONST) && next.type == PhoenixLexer.ID) {
                    if (added.add(next.text)) {
                        val item = CompletionItem(next.text)
                        item.kind = if (cur.type == PhoenixLexer.CONST) CompletionItemKind.Constant else CompletionItemKind.Variable
                        items.add(item)
                    }
                } else if (cur.line <= cursorLine && cur.type == PhoenixLexer.ID && next.text == ":") {
                    if (added.add(cur.text)) {
                        val item = CompletionItem(cur.text)
                        item.kind = CompletionItemKind.Variable
                        items.add(item)
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(Either.forLeft(items))
    }
}