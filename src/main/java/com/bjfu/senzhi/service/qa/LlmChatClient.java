package com.bjfu.senzhi.service.qa;

import com.bjfu.senzhi.entity.ApiConfig;
import com.bjfu.senzhi.mapper.ApiConfigMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能问答的真实大模型适配器（DeepSeek / OpenAI 兼容 /chat/completions）。
 *
 * <p>配置来自后台「接口配置」的 CHAT_LLM 行：base_url、model_name、secret_key、call_mode、status。
 * 未启用、未填 Key、超时或报错时返回 null，由调用方回退到本地模板回答——演示现场断网也不至于报错。</p>
 */
@Service
public class LlmChatClient {

    private static final Logger log = LoggerFactory.getLogger(LlmChatClient.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int TIMEOUT_MS = 20000;
    private static final String CODE = "CHAT_LLM";

    @Autowired(required = false)
    private ApiConfigMapper configMapper;

    /** 是否已正确配置并启用。 */
    public boolean enabled() {
        ApiConfig config = config();
        return config != null
                && "ACTIVE".equals(config.getStatus())
                && ("REMOTE_API".equals(config.getCallMode()) || "REMOTE".equals(config.getCallMode()))
                && config.getSecretKey() != null
                && !config.getSecretKey().trim().isEmpty();
    }

    public String modelName() {
        ApiConfig config = config();
        return config == null || config.getModelName() == null || config.getModelName().trim().isEmpty()
                ? "deepseek-chat" : config.getModelName().trim();
    }

    private ApiConfig config() {
        if (configMapper == null) return null;
        try {
            return configMapper.selectByCode(CODE);
        } catch (RuntimeException error) {
            log.warn("读取问答模型配置失败", error);
            return null;
        }
    }

    /**
     * 调用大模型回答。
     *
     * @param question 用户问题
     * @param knowledge 检索到的知识条目摘要（作为上下文，可为空）
     * @return 回答文本；失败返回 null（绝不抛异常给页面）
     */
    public String ask(String question, List<String> knowledge) {
        if (!enabled() || question == null || question.trim().isEmpty()) return null;
        ApiConfig config = config();
        HttpURLConnection connection = null;
        try {
            String system = "你是“森知”野生动植物知识服务平台的科普助手。只回答与野生动植物、自然观察、平台使用相关的问题；"
                    + "回答用简体中文，先给结论再给依据，控制在300字以内；不确定时明确说“无法确定”，不得编造物种名、文献或数据。";
            if (knowledge != null && !knowledge.isEmpty()) {
                StringBuilder context = new StringBuilder("可参考平台知识条目（仅作依据，不要逐条复述）：\n");
                int limit = 0;
                for (String item : knowledge) {
                    if (item == null || item.trim().isEmpty()) continue;
                    context.append("- ").append(item.trim()).append('\n');
                    if (++limit >= 5) break;
                }
                system = system + "\n\n" + context;
            }

            List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
            Map<String, String> sys = new LinkedHashMap<String, String>();
            sys.put("role", "system");
            sys.put("content", system);
            messages.add(sys);
            Map<String, String> user = new LinkedHashMap<String, String>();
            user.put("role", "user");
            user.put("content", question.trim());
            messages.add(user);

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("model", modelName());
            payload.put("messages", messages);
            payload.put("temperature", 0.3);
            payload.put("max_tokens", 800);
            payload.put("stream", false);

            URL url = new URL(config.getBaseUrl());
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + config.getSecretKey().trim());
            byte[] body = JSON.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder text = new StringBuilder();
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) text.append(line);
                }
            }
            if (status < 200 || status >= 300) {
                log.warn("大模型调用失败 status={} body={}", status,
                        text.length() > 300 ? text.substring(0, 300) : text.toString());
                return null;
            }
            JsonNode root = JSON.readTree(text.toString());
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            String answer = content.isMissingNode() ? null : content.asText();
            if (answer == null || answer.trim().isEmpty()) {
                log.warn("大模型返回空内容");
                return null;
            }
            return answer.trim();
        } catch (Exception error) {
            log.warn("大模型调用异常，回退模板回答：{}", error.toString());
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
