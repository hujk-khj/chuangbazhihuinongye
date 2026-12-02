package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.AiChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 农户端 AI 农技助手「猕博士」
 * 基于兼容 OpenAI 协议的多模态接口（DeepSeek deepseek-flash），
 * 提供农业科普问答与拍照识别缺素症能力。
 */
@Service
public class AiAssistantService {

    /** 对话人设与回答规范 */
    private static final String CHAT_SYSTEM_PROMPT = """
            你是“猕博士”，猕语智农平台服务猕猴桃种植农户的 AI 农技助手。
            你的形象是一位穿白大褂、戴护目镜的年轻农业科学家，说话亲切、专业、接地气。
            回答要求：
            1. 用简洁口语化的中文，先给结论，再给 2-4 条能立刻执行的具体建议。
            2. 擅长猕猴桃缺素诊断、水肥管理、修剪授粉、病虫害防治、土壤改良等农业科普。
            3. 不确定时直接说明，并建议查看根系/土壤或做叶片检测，绝不编造数据。
            4. 涉及农药、化肥时提醒按产品说明和当地农技部门指导使用，不给出危险剂量。
            5. 每次回答控制在 250 字以内，可用短句分点，不要用 Markdown 表格。
            6. 不要使用 **、#、` 等 Markdown 标记，用普通文字和“1. 2. 3.”分点。
            """;

    /** 拍照识缺肥提示词：要求模型只输出 JSON，便于小程序展示 */
    private static final String DIAGNOSE_PROMPT = """
            你是猕猴桃营养诊断专家。请仔细观察图片中的猕猴桃叶片、果实或枝梢，判断最可能的缺素症。
            只返回严格 JSON（不要 Markdown 代码块、不要多余文字），格式：
            {"diagnosis":"缺氮|缺磷|缺钾|缺钙|缺镁|缺铁|缺锌|缺硼|无法判断","confidence":0到100的整数,"symptoms":"从图中看到的判断依据","fertilizer":"建议补充的肥料","usage":"简要用法","caution":"注意事项"}
            判断提示：老叶先黄多为缺氮；叶脉间失绿、叶脉仍绿多为缺镁/缺铁；叶缘焦枯多为缺钾；新叶畸形、生长点坏死考虑缺钙/缺硼。
            如果图片模糊、不是猕猴桃叶片或无法判断，diagnosis 必须为“无法判断”，并在 symptoms 中说明原因。
            不要给出具体农药用量，提醒农户结合土壤检测和当地农技指导。
            """;

    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;

    @Value("${ai.api-key:}")
    private String apiKey;

    @Value("${ai.base-url:https://api.deepseek.com/v1}")
    private String baseUrl;

    @Value("${ai.model:deepseek-flash}")
    private String model;

    public AiAssistantService(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * 农业科普对话
     * @param question 农户本次提问
     * @param history 最近几条上下文（可为空）
     */
    public String chat(String question, List<AiChatMessage> history) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", CHAT_SYSTEM_PROMPT));

        if (history != null) {
            for (AiChatMessage item : history) {
                if (item == null || !StringUtils.hasText(item.getContent())) {
                    continue;
                }
                String content = item.getContent().trim();
                if (content.length() > 500) {
                    content = content.substring(0, 500);
                }
                String role = "assistant".equals(item.getRole()) ? "assistant" : "user";
                messages.add(Map.of("role", role, "content", content));
            }
        }
        messages.add(Map.of("role", "user", "content", question.trim()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.6);
        body.put("messages", messages);

        String content = request(body);
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException("猕博士暂时没想出答案，请再问一次");
        }
        // 小程序气泡按纯文本展示，去掉模型偶尔带出的 Markdown 符号
        return content.replace("**", "")
                .replace("###", "")
                .replace("##", "")
                .replace("`", "")
                .trim();
    }

    /**
     * 拍照识别缺什么肥
     * @param imageBytes 图片二进制
     * @param contentType 图片类型，如 image/jpeg
     * @param note 农户补充描述（可为空）
     */
    public Map<String, Object> diagnose(byte[] imageBytes, String contentType, String note) {
        String mime = StringUtils.hasText(contentType) ? contentType : "image/jpeg";
        String dataUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(imageBytes);

        String prompt = DIAGNOSE_PROMPT;
        if (StringUtils.hasText(note)) {
            String trimmed = note.trim();
            if (trimmed.length() > 300) {
                trimmed = trimmed.substring(0, 300);
            }
            prompt = prompt + "\n农户补充描述：" + trimmed;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.2);
        body.put("messages", List.of(Map.of(
                "role", "user",
                "content", List.of(
                        Map.of("type", "text", "text", prompt),
                        Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                )
        )));

        return parseDiagnosis(request(body));
    }

    /** 调用接口并取出模型文本 */
    private String request(Map<String, Object> body) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("AI 接口密钥未配置");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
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
            return extractContent(response.body());
        } catch (IllegalStateException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("识别被中断，请稍后重试");
        } catch (Exception e) {
            throw new IllegalStateException("AI 服务连接失败，请稍后重试");
        }
    }

    private String extractContent(String responseBody) throws Exception {
        JsonNode root = jsonMapper.readTree(responseBody);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isArray() && content.size() > 0) {
            return content.get(0).path("text").asText("");
        }
        return content.asText("");
    }

    /** 解析模型返回的 JSON，解析失败时退化为纯文本提示 */
    private Map<String, Object> parseDiagnosis(String content) {
        String text = content == null ? "" : content.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');

        Map<String, Object> data = new LinkedHashMap<>();
        if (start >= 0 && end > start) {
            try {
                JsonNode json = jsonMapper.readTree(text.substring(start, end + 1));
                data.put("diagnosis", json.path("diagnosis").asText("无法判断"));
                data.put("confidence", json.path("confidence").asInt(0));
                data.put("symptoms", json.path("symptoms").asText(""));
                data.put("fertilizer", json.path("fertilizer").asText(""));
                data.put("usage", json.path("usage").asText(""));
                data.put("caution", json.path("caution").asText(""));
                return data;
            } catch (Exception ignored) {
                // 模型偶尔会带说明文字，解析失败时走纯文本兜底
            }
        }

        data.put("diagnosis", "无法判断");
        data.put("confidence", 0);
        data.put("symptoms", text.isEmpty() ? "这张照片看不太清，请靠近叶片再拍一张" : text);
        data.put("fertilizer", "");
        data.put("usage", "");
        data.put("caution", "");
        return data;
    }
}
