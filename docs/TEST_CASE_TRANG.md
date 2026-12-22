# Kịch bản kiểm thử các module phụ trách (Đỗ Thị Thuỳ Trang)

## 1. Module Biểu đồ & Chỉ số sức khỏe
| Mã TC | Tên kịch bản | Dữ liệu đầu vào | Kết quả mong đợi |
| :--- | :--- | :--- | :--- |
| SK-01 | Thêm chỉ số huyết áp bình thường | Tâm thu: 118, Tâm trương: 78 | Lưu thành công, hiển thị nhãn "Bình thường" màu xanh |
| SK-02 | Cảnh báo huyết áp cao | Tâm thu: 155, Tâm trương: 98 | Lưu thành công, hiển thị cảnh báo đỏ và tạo thông báo |
| SK-03 | Thêm chỉ số đường huyết | Đường huyết: 6.2 mmol/L | Cập nhật biểu đồ đường huyết theo ngày |
| SK-04 | Hiển thị khi chưa có dữ liệu | Tài khoản mới | Hiển thị trạng thái rỗng, không bị văng app |
| SK-05 | Xóa một bản ghi chỉ số | Chọn bản ghi -> Xóa | Dữ liệu biến mất khỏi danh sách và biểu đồ cập nhật lại |

## 2. Module OCR Quét đơn thuốc
| Mã TC | Tên kịch bản | Dữ liệu đầu vào | Kết quả mong đợi |
| :--- | :--- | :--- | :--- |
| OCR-01 | Quét ảnh đơn thuốc rõ nét | Ảnh chụp toa thuốc có tên + liều | Trích xuất đúng tên thuốc, hàm lượng, số viên |
| OCR-02 | Quét ảnh mờ hoặc thiếu sáng | Ảnh chụp nhòe chữ | Thông báo yêu cầu chụp lại rõ hơn, không crash |
| OCR-03 | Ảnh không chứa văn bản | Ảnh phong cảnh | Báo "Không nhận diện được chữ trong ảnh" |

## 3. Module Nhập liệu bằng giọng nói
| Mã TC | Tên kịch bản | Dữ liệu đầu vào | Kết quả mong đợi |
| :--- | :--- | :--- | :--- |
| VN-01 | Nhập đủ thông tin có giờ cụ thể | "Thêm thuốc Paracetamol 500mg mỗi lần 1 viên lúc 8 giờ sáng và 8 giờ tối sau ăn trong 5 ngày" | Tên: Paracetamol 500mg; Liều: 1 viên; Giờ: 08:00, 20:00; Ghi chú: Sau ăn; Số ngày: 5 |
| VN-02 | Nhập giờ rưỡi và buổi | "Uống 2 viên vitamin C lúc 7 giờ rưỡi sáng" | Liều: 2 viên; Giờ: 07:30 |
| VN-03 | Chạy offline không có mạng | Tắt Wi-Fi / 4G | Tự động chuyển sang bộ tách cục bộ BoTachGiongNoiHelper |

## 4. Module Trợ lý Gemini AI
| Mã TC | Tên kịch bản | Dữ liệu đầu vào | Kết quả mong đợi |
| :--- | :--- | :--- | :--- |
| AI-01 | Hỏi tác dụng phụ cơ bản | "Uống Paracetamol quá liều có sao không?" | Trả lời rõ ràng bằng tiếng Việt kèm khuyến cáo hỏi bác sĩ |
| AI-02 | Mất kết nối mạng khi hỏi AI | Tắt Internet | Hiển thị thông báo lỗi mạng thân thiện bằng tiếng Việt |
| AI-03 | Câu hỏi trống | Không nhập ký tự | Nút gửi bị vô hiệu hóa hoặc nhắc người dùng nhập nội dung |
