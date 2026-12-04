package ch.admin.bit.jeap.jme.reactionobserver.test;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.restassured.path.json.JsonPath;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Calls the tools of the MCP server of the Reaction Observer Service the way an agent does: over Streamable HTTP and
 * without a token, because the tools are open to every caller.
 * <p>
 * Like {@link ReactionGraphs}, it names the interfaces of a result by their message type if they are messages, and by
 * their FQN otherwise, so that the reactions an MCP tool answers can be compared with those of the REST API.
 */
final class ReactionObserverMcp implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final McpSyncClient client;

    private ReactionObserverMcp(McpSyncClient client) {
        this.client = client;
    }

    /**
     * @param hostUrl  the URL of the host, without the context path
     * @param endpoint the path of the MCP endpoint, with the context path
     */
    static ReactionObserverMcp connect(String hostUrl, String endpoint) {
        var transport = HttpClientStreamableHttpTransport.builder(hostUrl).endpoint(endpoint).build();
        McpSyncClient client = McpClient.sync(transport)
                .requestTimeout(TIMEOUT)
                .initializationTimeout(TIMEOUT)
                .build();
        client.initialize();
        return new ReactionObserverMcp(client);
    }

    List<String> toolNames() {
        return client.listTools().tools().stream().map(tool -> tool.name()).toList();
    }

    /** Calls a tool that must answer, and returns its result. */
    JsonPath call(String tool, Map<String, Object> arguments) {
        CallToolResult result = callTool(tool, arguments);
        assertThat(result.isError()).as("%s %s answered an error: %s", tool, arguments, text(result)).isFalse();
        return JsonPath.from(text(result));
    }

    /** Calls a tool that must answer with an error, and returns the code of the error. */
    String errorCode(String tool, Map<String, Object> arguments) {
        CallToolResult result = callTool(tool, arguments);
        assertThat(result.isError()).as("%s %s answered no error: %s", tool, arguments, text(result)).isTrue();
        // a tool error carries its code in the structured content
        assertThat(result.structuredContent()).as("structured content of the error").isInstanceOf(Map.class);
        return (String) ((Map<?, ?>) result.structuredContent()).get("code");
    }

    @Override
    public void close() {
        client.closeGracefully();
    }

    /**
     * The reactions of a result, in the notation of {@link ReactionGraphs}.
     *
     * @param reactions the path of the reactions in the result, each with its trigger and actions as interface ids
     */
    static List<String> reactions(JsonPath result, String reactions) {
        Map<String, String> names = interfaceNames(result);
        List<Map<String, Object>> entries = result.getList(reactions);
        return entries.stream()
                .map(entry -> ReactionGraphs.notation(names.get((String) entry.get("trigger")),
                        names(names, (Collection<?>) entry.get("actions"))))
                .sorted()
                .toList();
    }

    /** The names of the interfaces of a result by their ids. */
    static Map<String, String> interfaceNames(JsonPath result) {
        List<Map<String, Object>> interfaces = result.getList("interfaces");
        return interfaces.stream().collect(Collectors.toMap(i -> (String) i.get("id"), ReactionObserverMcp::name));
    }

    private static List<String> names(Map<String, String> names, Collection<?> ids) {
        return ids.stream().map(id -> names.get((String) id)).toList();
    }

    private static String name(Map<String, Object> anInterface) {
        return "MESSAGE".equals(anInterface.get("kind"))
                ? (String) anInterface.get("messageType")
                : (String) anInterface.get("fqn");
    }

    private CallToolResult callTool(String tool, Map<String, Object> arguments) {
        return client.callTool(new CallToolRequest(tool, arguments));
    }

    private static String text(CallToolResult result) {
        return result.content().stream()
                .filter(TextContent.class::isInstance)
                .map(content -> ((TextContent) content).text())
                .collect(Collectors.joining());
    }
}
