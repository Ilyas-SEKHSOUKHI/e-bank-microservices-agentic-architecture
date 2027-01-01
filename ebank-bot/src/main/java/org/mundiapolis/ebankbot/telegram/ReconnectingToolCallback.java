package org.mundiapolis.ebankbot.telegram;

import io.modelcontextprotocol.spec.McpTransportSessionNotFoundException;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * Apres le redemarrage d'un microservice, le premier appel MCP est rejete car la session n'existe plus ;
 * le SDK en ouvre ensuite une nouvelle. L'appel est alors rejoue une fois, sauf pour les creations sans
 * cle d'idempotence (save, saveCustomer), qui pourraient creer un doublon.
 */
public record ReconnectingToolCallback(ToolCallback delegate) implements ToolCallback {

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        try {
            return delegate.call(toolInput, toolContext);
        } catch (RuntimeException e) {
            if (!sessionLost(e) || delegate.getToolDefinition().name().contains("save")) {
                throw e;
            }
            return delegate.call(toolInput, toolContext);
        }
    }

    private static boolean sessionLost(Throwable error) {
        for (Throwable e = error; e != null; e = e.getCause()) {
            // Le SDK signale la perte de session par l'un ou l'autre, selon l'etat du transport
            if (e instanceof McpTransportSessionNotFoundException
                    || "MCP session with server terminated".equals(e.getMessage())) {
                return true;
            }
        }
        return false;
    }
}
