package com.example.wbkctdkjtdkj.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 果子成熟度识别
 * 调用兼容 OpenAI 协议的多模态接口（默认 DeepSeek deepseek-flash），
 * 将小程序上传的果子照片交给模型判断成熟度。
 */
@Service
public class AiRipenessService {

    /** 识别提示词：要求模型只输出 JSON，便于后端解析 */
    private static final String PROMPT = """
            你是一位猕猴桃成熟度识别专家。请只根据图片判断果实成熟度。
            必须只返回严格 JSON（不要 Markdown 代码块、不要多余文字），格式：
            {"ripeness":"未成熟|接近成熟|适熟|过熟|无法识别","score":0到100的整数,"summary":"一句话说明判断依据","advice":"给用户的食用或存放建议"}
            如果图片中没有水果、画面模糊或无法判断，请把 ripeness 设为“无法识别”，并在 summary 中说明原因。
            """;

    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;

    @Value("${ai.api-key:}")
    private String apiKey;

    @Value("${ai.base-url:https://api.deepseek.com/v1}")
    private String baseUrl;

    @Value("${ai.model:deepseek-flash}")
    private String model;

    public AiRipenessService(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * 识别图片中果子的成熟度
     * @param imageBytes 图片二进制
     * @param contentType 图片类型，如 image/jpeg
     * @return 成熟度、评分、判断说明与建议
     */
    public Map<String, Object> recognize(byte[] imageBytes, String contentType) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("AI 接口密钥未配置");
        }

        String mime = StringUtils.hasText(contentType) ? contentType : "image/jpeg";
        String dataUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(imageBytes);

        // 组装 OpenAI 兼容的多模态消息：文本提示 + 图片
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.2);
        body.put("messages", List.of(Map.of(
                "role", "user",
                "content", List.of(
                        Map.of("type", "text", "text", PROMPT),
                        Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                )
        )));

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(45))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            jsonMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                throw new IllegalStateException("AI 服务返回异常（" + response.statusCode() + "）");
            }

            String content = extractContent(response.body());
            return parseResult(content);
        } catch (IllegalStateException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("识别被中断，请稍后重试");
        } catch (Exception e) {
            throw new IllegalStateException("识别失败，请稍后重试");
        }
    }

    /** 从接口响应中取出模型文本内容，兼容字符串与数组两种返回 */
    private String extractContent(String responseBody) throws Exception {
        JsonNode root = jsonMapper.readTree(responseBody);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isArray() && content.size() > 0) {
            return content.get(0).path("text").asText("");
        }
        return content.asText("");
    }

    /** 解析模型返回的 JSON，解析失败时退化为纯文本说明 */
    private Map<String, Object> parseResult(String content) {
        String text = content == null ? "" : content.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');

        Map<String, Object> data = new LinkedHashMap<>();
        if (start >= 0 && end > start) {
            try {
                JsonNode json = jsonMapper.readTree(text.substring(start, end + 1));
                data.put("ripeness", json.path("ripeness").asText("无法识别"));
                data.put("score", json.path("score").asInt(0));
                data.put("summary", json.path("summary").asText(""));
                data.put("advice", json.path("advice").asText(""));
                return data;
            } catch (Exception ignored) {
                // 模型偶尔会带说明文字，解析失败时走纯文本兜底
            }
        }

        data.put("ripeness", "无法识别");
        data.put("score", 0);
        data.put("summary", text.isEmpty() ? "暂时无法判断，请换一张更清晰的照片" : text);
        data.put("advice", "");
        return data;
    }
}
