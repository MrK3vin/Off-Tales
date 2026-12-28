package com.offtales.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class LocalApiServer {
    private static final int[] HEADER_END = {'\r', '\n', '\r', '\n'};

    private final ServerSocket server;
    private final List<Response> responses = Collections.synchronizedList(new ArrayList<>());
    private final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<>());
    private final Thread thread;
    private volatile Throwable failure;

    LocalApiServer() throws IOException {
        server = new ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"));
        thread = new Thread(this::run);
        thread.setDaemon(true);
        thread.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getLocalPort() + "/v1";
    }

    void enqueue(int status, String body) {
        responses.add(new Response(status, body));
    }

    List<RecordedRequest> requests() {
        synchronized (requests) {
            return new ArrayList<>(requests);
        }
    }

    void close() throws Exception {
        server.close();
        thread.join(1000);
        if (failure != null) {
            throw new AssertionError(failure);
        }
    }

    private void run() {
        int responseIndex = 0;
        while (!server.isClosed()) {
            try (Socket socket = server.accept()) {
                RecordedRequest request = readRequest(socket.getInputStream());
                if (request == null) {
                    continue;
                }
                requests.add(request);
                Response response;
                synchronized (responses) {
                    response = responseIndex < responses.size()
                            ? responses.get(responseIndex)
                            : new Response(500, "No hay respuesta simulada");
                    responseIndex++;
                }
                writeResponse(socket.getOutputStream(), response);
            } catch (IOException error) {
                if (!server.isClosed()) {
                    failure = error;
                }
            }
        }
    }

    private static void writeResponse(OutputStream output, Response response) throws IOException {
        byte[] body = response.body.getBytes(StandardCharsets.UTF_8);
        String reason = response.status == 200 ? "OK" : response.status == 429 ? "Too Many Requests" : "Error";
        String headers = "HTTP/1.1 " + response.status + " " + reason + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n\r\n";
        output.write(headers.getBytes(StandardCharsets.ISO_8859_1));
        output.write(body);
        output.flush();
    }

    private static RecordedRequest readRequest(InputStream input) throws IOException {
        ByteArrayOutputStream headers = new ByteArrayOutputStream();
        int matched = 0;
        while (matched < HEADER_END.length) {
            int value = input.read();
            if (value == -1) {
                return null;
            }
            headers.write(value);
            if (value == HEADER_END[matched]) {
                matched++;
            } else {
                matched = value == HEADER_END[0] ? 1 : 0;
            }
        }

        String headerText = headers.toString(StandardCharsets.ISO_8859_1.name());
        String[] lines = headerText.split("\\r\\n");
        String[] requestLine = lines[0].split(" ", 3);
        Map<String, String> headerMap = new HashMap<>();
        int contentLength = 0;
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon <= 0) {
                continue;
            }
            String name = lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = lines[i].substring(colon + 1).trim();
            headerMap.put(name, value);
            if ("content-length".equals(name)) {
                contentLength = Integer.parseInt(value);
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
        return new RecordedRequest(
                requestLine[0],
                requestLine[1],
                headerMap,
                new String(body, StandardCharsets.UTF_8)
        );
    }

    private static final class Response {
        private final int status;
        private final String body;

        private Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    static final class RecordedRequest {
        private final String method;
        private final String path;
        private final Map<String, String> headers;
        private final String body;

        private RecordedRequest(String method, String path, Map<String, String> headers, String body) {
            this.method = method;
            this.path = path;
            this.headers = headers;
            this.body = body;
        }

        String method() {
            return method;
        }

        String path() {
            return path;
        }

        String body() {
            return body;
        }

        String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }
    }
}
