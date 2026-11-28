package com.airesearch.service.impl;

import com.airesearch.dto.Passage;
import com.airesearch.entity.AgentStep;
import com.airesearch.entity.Citation;
import com.airesearch.repository.AgentStepRepository;
import com.airesearch.service.DocumentService;
import com.airesearch.service.RetrievalService;
import com.airesearch.service.VectorIndexService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DocumentTools {

    private final RetrievalService retrieval;
    private final DocumentService documents;
    private final VectorIndexService vectorIndex;
    private final AgentStepRepository steps;

    @Tool(name = "search_passages", description = "Search the user's documents. Returns numbered sources to cite.")
    String searchPassages(
            @ToolParam(description = "What to look for") String query, ToolContext toolContext) {
        AgentSession session = session(toolContext);
        int call = session.nextToolCall();

        List<Passage> found = retrieval.retrieve(
                session.userId(), session.workspaceId(), session.documentIds(), query);
        List<Citation> numbered = session.remember(found);

        record(session, call, "search_passages", query, numbered.size() + " passages");
        return render(numbered);
    }

    @Tool(name = "list_documents", description = "List the documents that can be searched, with their ids.")
    String listDocuments(ToolContext toolContext) {
        AgentSession session = session(toolContext);
        int call = session.nextToolCall();

        List<UUID> allowed = allowedDocuments(session);
        String listing = allowed.stream()
                .map(id -> documents.get(session.userId(), session.workspaceId(), id))
                .map(document -> "%s %s (%s pages)"
                        .formatted(document.id(), PromptText.data(document.fileName()), document.pageCount()))
                .collect(Collectors.joining("\n"));

        record(session, call, "list_documents", "", allowed.size() + " documents");
        return listing.isEmpty() ? "No documents are available." : listing;
    }

    @Tool(name = "read_page", description = "Read one page of a document. Returns numbered sources to cite.")
    String readPage(
            @ToolParam(description = "Document id from list_documents") String documentId,
            @ToolParam(description = "Page number starting at 1") int page,
            ToolContext toolContext) {
        AgentSession session = session(toolContext);
        int call = session.nextToolCall();
        String arguments = documentId + " page " + page;

        boolean allowed = allowedDocuments(session).stream()
                .anyMatch(id -> id.toString().equals(documentId));
        if (!allowed) {
            record(session, call, "read_page", arguments, "refused: unknown document");
            return "That document is not available.";
        }

        List<Citation> numbered = session.remember(
                vectorIndex.page(session.workspaceId(), UUID.fromString(documentId), page));
        record(session, call, "read_page", arguments, numbered.size() + " passages");
        return render(numbered);
    }

    private List<UUID> allowedDocuments(AgentSession session) {
        return documents.readyDocumentIds(session.userId(), session.workspaceId(), session.documentIds());
    }

    private String render(List<Citation> sources) {
        return sources.isEmpty() ? "No passages were found." : PromptText.sources(sources);
    }

    private void record(AgentSession session, int number, String tool, String arguments, String outcome) {
        steps.save(AgentStep.record(session.runId(), number, tool, arguments, outcome));
    }

    private AgentSession session(ToolContext toolContext) {
        return (AgentSession) toolContext.getContext().get(AgentSession.CONTEXT_KEY);
    }
}
