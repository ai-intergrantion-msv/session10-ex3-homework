package com.rikkeipay.service;

import io.langfuse.client.LangfuseClient;
import io.langfuse.client.model.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class ChatbotService {

    @Autowired
    private LangfuseClient langfuseClient;

    /**
     * Minh họa cách fetch và compile prompt từ Langfuse Registry
     * 
     * @param userInput Nội dung người dùng nhập (vd: "chuyển cho Nam 50k")
     * @param senderName Tên người thực hiện giao dịch
     * @param currentBalance Số dư tài khoản hiện tại
     * @return Chuỗi JSON kết quả từ LLM
     */
    public String handleTransactionIntent(String userInput, String senderName, double currentBalance) {
        try {
            // 1. Kéo (Fetch) Prompt Template từ Langfuse Registry theo tên (name)
            // "transfer_extraction_prompt" là tên Prompt chúng ta đã tạo trên giao diện Langfuse
            Prompt prompt = langfuseClient.getPrompt("transfer_extraction_prompt");
            
            // 2. Chuẩn bị dữ liệu biến động (Dynamic Variables) để Binding
            Map<String, Object> variables = new HashMap<>();
            variables.put("sender_name", senderName);
            variables.put("current_balance", currentBalance);
            variables.put("user_input", userInput);
            
            // 3. Thực hiện Binding tham số vào Template (Compile Prompt)
            String compiledSystemPrompt = prompt.compile(variables);
            
            // Tại bước này, compiledSystemPrompt đã là một chuỗi văn bản hoàn chỉnh chứa đầy đủ dữ liệu người dùng
            System.out.println("---- COMPILED PROMPT SENT TO LLM ----");
            System.out.println(compiledSystemPrompt);
            System.out.println("-------------------------------------");

            /*
            // 4. Gọi ChatClient (VD: Spring AI ChatClient, OpenAI, Anthropic...)
            // Mã minh họa:
            String jsonResult = chatClient.prompt()
                    .system(compiledSystemPrompt)
                    .call()
                    .content();
                    
            return jsonResult;
            */
            
            return compiledSystemPrompt; 

        } catch (Exception e) {
            System.err.println("Lỗi khi kết nối Prompt Registry: " + e.getMessage());
            // Trả về JSON lỗi định sẵn để ứng dụng không bị crash
            return "{\"status\": \"error\", \"reason\": \"SYSTEM_ERROR\"}";
        }
    }
}
