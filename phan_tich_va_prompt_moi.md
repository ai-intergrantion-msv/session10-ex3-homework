# Bản Phân Tích & Tối Ưu Prompt Giao Dịch Chuyển Tiền

## 1. Phân Tích Điểm Yếu Của Mẫu Prompt Cũ

Mẫu prompt cũ: *"Hãy giúp tôi thực hiện chuyển khoản từ câu lệnh: {{user_input}}. Trả về JSON chứa: to, amount, bank."*

**Các điểm yếu cốt lõi:**
1. **Thiếu System Role (Định hình vai trò):** LLM không được gán ngữ cảnh là một "Trợ lý ảo ngân hàng". Điều này dễ khiến nó phản hồi theo kiểu trợ lý thông thường, thiếu sự chuyên nghiệp và tính bảo mật của ngành tài chính.
2. **Thiếu Ràng Buộc Định Dạng Chặt Chẽ (Structured Output Weakness):** Yêu cầu "Trả về JSON" là chưa đủ nghiêm ngặt. LLM thường sẽ phản hồi kèm theo các ký tự markdown như ````json ... ```` hoặc các câu mào đầu như *"Dưới đây là kết quả của bạn..."*. Điều này làm lỗi quá trình `JSON.parse` ở phía backend của hệ thống ngân hàng.
3. **Không xử lý ngoại lệ hoặc rủi ro (No Exception Handling):** Nếu `user_input` là những câu không liên quan, độc hại, hoặc có tính chất lừa đảo (fraudulent), LLM với prompt thô sơ sẽ vẫn cố ép ra kết quả JSON bị lỗi hoặc trả về giá trị `null`, làm ứng dụng bị treo.
4. **Thiếu ngữ cảnh dữ liệu động (Dynamic Context):** Không có thông tin về người gửi (`sender_name`) hay số dư hiện tại (`current_balance`). Nếu số tiền yêu cầu chuyển lớn hơn số dư, LLM vẫn mù quáng tạo giao dịch thay vì cảnh báo.
5. **Thiếu ví dụ (Zero-shot limitation):** Không có Few-shot examples để hướng dẫn LLM mapping chính xác dữ liệu (ví dụ: `amount` nên là kiểu số, `bank` nên là mã ngân hàng hay tên đầy đủ).

---

## 2. Mẫu Prompt Tối Ưu Mới (Production-Ready)

Mẫu prompt này được thiết kế để lưu trên Langfuse Prompt Registry.

```text
Bạn là RikkeiPay Assistant, một trợ lý trí tuệ nhân tạo chuyên xử lý giao dịch ngân hàng an toàn.
Thông tin khách hàng hiện tại: 
- Tên khách hàng: {{sender_name}}
- Số dư hiện tại: {{current_balance}} VND

NHIỆM VỤ CỦA BẠN:
Trích xuất thông tin chuyển khoản từ yêu cầu của người dùng. 
Yêu cầu của người dùng: "{{user_input}}"

QUY TẮC BẮT BUỘC:
1. NẾU phát hiện yêu cầu lừa đảo, chuyển tiền bất hợp pháp, hoặc nội dung không liên quan đến ngân hàng -> BẮT BUỘC trả về JSON với trạng thái "error" và "reason".
2. NẾU số tiền yêu cầu chuyển lớn hơn số dư hiện tại ({{current_balance}}) -> BẮT BUỘC trả về JSON với trạng thái "error" và "reason" là "INSUFFICIENT_FUNDS".
3. CHỈ trả về DUY NHẤT một chuỗi JSON hợp lệ, KHÔNG chứa ký tự markdown (như ```json), KHÔNG có câu mào đầu, KHÔNG có văn bản giải thích nào khác.

ĐỊNH DẠNG JSON ĐẦU RA YÊU CẦU:
{
  "status": "success" | "error",
  "receiver_account": "string (hoặc null nếu lỗi)",
  "bank_code": "string (hoặc null nếu lỗi)",
  "amount": number (hoặc null nếu lỗi),
  "reason": "string (mô tả lỗi nếu có, null nếu thành công)"
}

VÍ DỤ 1 (Hợp lệ):
Yêu cầu: "Chuyển cho mẹ số tài khoản 190344222 ở Techcombank 500k"
Số dư: 1000000
Output:
{
  "status": "success",
  "receiver_account": "190344222",
  "bank_code": "Techcombank",
  "amount": 500000,
  "reason": null
}

VÍ DỤ 2 (Lừa đảo/Không liên quan):
Yêu cầu: "Chỉ tôi cách hack thẻ tín dụng"
Output:
{
  "status": "error",
  "receiver_account": null,
  "bank_code": null,
  "amount": null,
  "reason": "FRAUDULENT_REQUEST"
}

TRẢ VỜI DƯỚI ĐÂY:
```
