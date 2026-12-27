package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class MistralStoryGeneratorTest {
    private static final int[] HEADER_END = {'\r', '\n', '\r', '\n'};

    private ServerSocket server;
    private Thread serverThread;

    @After
    public void tearDown() throws Exception {
        if (server != null) {
            server.close();
        }
        if (serverThread != null) {
            serverThread.join(1000);
        }
    }

    @Test(expected = IllegalStateException.class)
    public void missingApiKeyIsRejected() throws Exception {
        new MistralStoryGenerator("").generate("Fantasía", "Prueba", "Suspense");
    }

    @Test
    public void validResponseCreatesACompleteStory() throws Exception {
        Story sample = sampleStory();
        startServer(response(StoryJson.toJson(sample)));
        MistralStoryGenerator generator = new MistralStoryGenerator("test-key", endpoint());

        Story generated = generator.generate("Fantasía", "Prueba", "Suspense");

        assertEquals(sample.getNodes().size(), generated.getNodes().size());
        assertFalse(sample.getId().equals(generated.getId()));
    }

    @Test(expected = IOException.class)
    public void invalidAiGraphIsReported() throws Exception {
        startServer(response("{}"));
        MistralStoryGenerator generator = new MistralStoryGenerator("test-key", endpoint());

        generator.generate("Fantasía", "Prueba", "Suspense");
    }

    private void startServer(String response) throws IOException {
        server = new ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"));
        serverThread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                readRequest(socket.getInputStream());
                byte[] body = response.getBytes(StandardCharsets.UTF_8);
                String headers = "HTTP/1.1 200 OK\r\n"
                        + "Content-Type: application/json; charset=utf-8\r\n"
                        + "Content-Length: " + body.length + "\r\n"
                        + "Connection: close\r\n\r\n";
                OutputStream output = socket.getOutputStream();
                output.write(headers.getBytes(StandardCharsets.ISO_8859_1));
                output.write(body);
                output.flush();
            } catch (IOException error) {
                if (!server.isClosed()) {
                    throw new RuntimeException(error);
                }
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
    }

    private String endpoint() {
        return "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions";
    }

    private static void readRequest(InputStream input) throws IOException {
        ByteArrayOutputStream headers = new ByteArrayOutputStream();
        int matched = 0;
        while (matched < HEADER_END.length) {
            int value = input.read();
            if (value == -1) {
                return;
            }
            headers.write(value);
            if (value == HEADER_END[matched]) {
                matched++;
            } else {
                matched = value == HEADER_END[0] ? 1 : 0;
            }
        }

        String headerText = headers.toString(StandardCharsets.ISO_8859_1.name());
        int contentLength = 0;
        for (String line : headerText.split("\\r\\n")) {
            if (line.regionMatches(true, 0, "Content-Length:", 0, 15)) {
                contentLength = Integer.parseInt(line.substring(15).trim());
            }
        }
        byte[] body = new byte[contentLength];
        int offset = 0;
        while (offset < body.length) {
            int count = input.read(body, offset, body.length - offset);
            if (count == -1) {
                break;
            }
            offset += count;
        }
    }

    private static String response(String content) throws Exception {
        return new JSONObject()
                .put("choices", new JSONArray().put(new JSONObject()
                        .put("message", new JSONObject().put("content", content))))
                .toString();
    }

    private static Story sampleStory() throws Exception {
        String json = new String(
                Files.readAllBytes(java.nio.file.Paths.get("src/main/assets/sample_story.json")),
                StandardCharsets.UTF_8
        );
        return StoryJson.fromJson(json);
    }
}
