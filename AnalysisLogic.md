# [Bài tập] Hệ thống Quản lý "Giỏ hàng tạm" và Đồng bộ Kho

# Phần 1: Phân tích & Đề xuất

## 1. Phân tích I/O

### Input

- `customerId`: ID khách hàng
- `productId`: ID sản phẩm
- `quantity`: Số lượng sản phẩm
- `checkoutTime`: Thời điểm checkout

Ví dụ:

```text
customerId = 10
productId = 1
quantity = 2
```

---

### Output

#### Thành công

- Sản phẩm được giữ tạm thời
- Tạo Order với trạng thái `PENDING`
- Giảm số lượng tồn kho tạm thời

Thông báo:

```text
Giữ hàng thành công trong 15 phút
```

---

#### Thanh toán thành công

- Đơn hàng chuyển sang `PAID`
- Giữ nguyên số lượng kho đã trừ

Thông báo:

```text
Thanh toán thành công
```

---

#### Hết thời gian giữ hàng

- Order chuyển sang `EXPIRED`
- Hệ thống hoàn kho

Thông báo:

```text
Đơn hàng hết hạn và đã hoàn kho
```

---

# 2. Đề xuất giải pháp

# Giải pháp 1: Transaction + Trạng thái PENDING

## Ý tưởng

Khi khách hàng checkout:

1. Bắt đầu Transaction
2. Kiểm tra tồn kho
3. Trừ kho ngay lập tức
4. Tạo Order trạng thái `PENDING`
5. Lưu thời gian hết hạn sau 15 phút
6. Commit Transaction

Nếu khách hàng thanh toán:

- Chuyển trạng thái sang `PAID`

Nếu hết hạn:

- Chuyển trạng thái sang `EXPIRED`
- Hoàn kho

---

## Ưu điểm

- Dữ liệu an toàn
- Dễ kiểm soát nghiệp vụ
- Không giữ Transaction quá lâu

---

## Nhược điểm

- Cần thêm cơ chế quét đơn hết hạn

---

# Giải pháp 2: Scheduled Task hoàn kho tự động

## Ý tưởng

Sử dụng Scheduler chạy mỗi 1 phút:

1. Tìm tất cả Order có trạng thái:
    ```text
    PENDING
    ```
2. Kiểm tra thời gian hết hạn
3. Nếu quá 15 phút:
    - Hoàn kho
    - Chuyển trạng thái `EXPIRED`

---

## Ưu điểm

- Không cần Long-running Transaction
- Hệ thống ổn định hơn
- Phù hợp hệ thống lớn

---

## Nhược điểm

- Cần thêm Scheduler
- Code phức tạp hơn

---

# 3. So sánh hai giải pháp

| Tiêu chí            | Giải pháp 1 | Giải pháp 2 |
| ------------------- | ----------- | ----------- |
| Tốc độ xử lý        | Nhanh       | Trung bình  |
| Độ an toàn dữ liệu  | Cao         | Rất cao     |
| Tài nguyên bộ nhớ   | Thấp        | Trung bình  |
| Khả năng mở rộng    | Trung bình  | Cao         |
| Độ phức tạp bảo trì | Thấp        | Cao         |
| Phù hợp traffic lớn | Khá         | Tốt         |

---

# 4. Chốt lựa chọn

Chọn:

```text
Giải pháp 2 - Scheduled Task
```

Lý do:

- Không sử dụng Long-running Transaction
- Giảm nguy cơ Deadlock
- Phù hợp hệ thống thương mại điện tử lượng truy cập cao
- Dễ mở rộng khi số lượng người dùng tăng lớn

---

# Phần 3: Thiết kế luồng xử lý

# Flow xử lý

## Bước 1

Khách hàng checkout sản phẩm

---

## Bước 2

Bắt đầu Transaction

---

## Bước 3

Kiểm tra tồn kho

```text
stock >= quantity ?
```

Nếu không đủ:

- Rollback
- Báo hết hàng

---

## Bước 4

Trừ kho tạm thời

---

## Bước 5

Tạo Order trạng thái:

```text
PENDING
```

Lưu:

```text
expiredAt = now + 15 phút
```

---

## Bước 6

Commit Transaction

---

## Bước 7

Scheduler chạy định kỳ

- Tìm Order hết hạn
- Hoàn kho
- Chuyển trạng thái `EXPIRED`

---

## Bước 8

Nếu khách thanh toán trước 15 phút

- Chuyển Order sang `PAID`

---

# Kết luận

Sử dụng:

- Transaction ngắn
- Scheduler hoàn kho tự động
- Trạng thái `PENDING`

sẽ giúp:

- Tránh thất thoát kho
- Tránh Deadlock
- Đảm bảo dữ liệu nhất quán
- Phù hợp hệ thống E-commerce lớn
