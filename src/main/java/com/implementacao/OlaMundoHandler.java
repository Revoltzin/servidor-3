package com.implementacao;

// imports das Etapas 1 e 2 (mantidos)
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.OutputStream;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;

// novos imports para leitura do corpo da requisição — adicionados nesta etapa
import java.io.InputStream;
import java.io.ByteArrayOutputStream;

public class OlaMundoHandler implements HttpHandler {

  private final ObjectMapper objectMapper = new ObjectMapper();
  private static final int MAX_BODY_BYTES = 1024; // 1 KB

  @Override
  public void handle(HttpExchange exchange) throws IOException {
    String metodo = exchange.getRequestMethod();

    if ("OPTIONS".equals(metodo)) {
      exchange.sendResponseHeaders(204, -1);
    }
    if ("GET".equals(metodo)) { handleGet(exchange); }
    if ("POST".equals(metodo)) { handlePost(exchange); }
  }

  private void handleGet(HttpExchange exchange) throws IOException {
    sendResponse(exchange, 200, "Olá Mundo");
  }

  private void handlePost(HttpExchange exchange) throws IOException {
    String body = readBody(exchange);

    if (body == null) {
      sendResponse(exchange, 400, "Corpo da requisição muito grande ou ausente");
      return;
    }

    JsonNode node = objectMapper.readTree(body);
    JsonNode campo = node.get("nome");

    if (campo == null || campo.isNull()) {
      sendResponse(exchange, 400, "Campo 'nome' é obrigatório");
      return;
    }

    String nome = campo.asText().trim();

    if (nome.isBlank()) {
      sendResponse(exchange, 400, "O nome não pode ser vazio");
      return;
    }
    if (nome.length() > 255) {
      sendResponse(exchange, 400, "O nome deve ter no máximo 255 caracteres");
      return;
    }

    try {
      String mensagem = "Olá Mundo, " + nome + "!";
      ObjectNode responseNode = objectMapper.createObjectNode();
      responseNode.put("mensagem", mensagem);

      byte[] response = objectMapper.writeValueAsBytes(responseNode);
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, response.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(response);
      }
    } catch (Exception e) {
      sendResponse(exchange, 500, "Erro interno ao processar a requisição");
    }
  }

  private String readBody(HttpExchange exchange) throws IOException {
    try (InputStream is = exchange.getRequestBody();
         ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
      byte[] chunk = new byte[512];
      int bytesRead, totalRead = 0;
      while ((bytesRead = is.read(chunk)) != -1) {
        totalRead += bytesRead;
        if (totalRead > MAX_BODY_BYTES) return null;
        buffer.write(chunk, 0, bytesRead);
      }
      return buffer.toString(StandardCharsets.UTF_8);
    }
  }

  private void sendResponse(HttpExchange exchange, int status, String message) throws IOException {
    ObjectNode node = objectMapper.createObjectNode();
    node.put("mensagem", message);

    byte[] response = objectMapper.writeValueAsBytes(node);

    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, response.length);

    try (OutputStream os = exchange.getResponseBody()) {
      os.write(response);
    }
  }
}
